package dev.bluevista.lunamod.entity;

import dev.bluevista.lunamod.LunaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LunaEntity extends PathfinderMob implements GeoEntity {

	public enum RestState { NONE, SIT, LIE, SLEEP }

	private static final EntityDataAccessor<Byte> DATA_REST_STATE = SynchedEntityData.defineId(LunaEntity.class, EntityDataSerializers.BYTE);

	public static final String ACTION_CONTROLLER = "action";

	// body (movement controller)
	public static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
	public static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("walk");
	public static final RawAnimation TROT_ANIMATION = RawAnimation.begin().thenLoop("trot");
	public static final RawAnimation RUN_ANIMATION = RawAnimation.begin().thenLoop("run");
	public static final RawAnimation SWIM_ANIMATION = RawAnimation.begin().thenLoop("swim");
	public static final RawAnimation AIRBORNE_ANIMATION = RawAnimation.begin().thenLoop("airborne");
	public static final RawAnimation SIT_ANIMATION = RawAnimation.begin().thenPlay("sit_down").thenLoop("sit_idle");
	public static final RawAnimation LIE_ANIMATION = RawAnimation.begin().thenPlay("lie_down").thenLoop("lie_idle");
	public static final RawAnimation SLEEP_ANIMATION = RawAnimation.begin().thenPlay("fall_asleep").thenLoop("sleep");

	// tail controller
	public static final RawAnimation TAIL_RELAXED_ANIMATION = RawAnimation.begin().thenLoop("tail_relaxed");
	public static final RawAnimation TAIL_HAPPY_ANIMATION = RawAnimation.begin().thenLoop("tail_happy");
	public static final RawAnimation TAIL_EXCITED_ANIMATION = RawAnimation.begin().thenLoop("tail_excited");
	public static final RawAnimation TAIL_SCARED_ANIMATION = RawAnimation.begin().thenLoop("tail_scared");
	public static final RawAnimation TAIL_RUN_ANIMATION = RawAnimation.begin().thenLoop("tail_run");
	public static final RawAnimation TAIL_SWIM_ANIMATION = RawAnimation.begin().thenLoop("tail_swim");
	public static final RawAnimation TAIL_SIT_ANIMATION = RawAnimation.begin().thenLoop("tail_sit");
	public static final RawAnimation TAIL_LIE_ANIMATION = RawAnimation.begin().thenLoop("tail_lie");
	public static final RawAnimation TAIL_SLEEP_ANIMATION = RawAnimation.begin().thenLoop("tail_sleep");

	// one-shot actions, triggered from the server
	public static final RawAnimation SHAKE_ANIMATION = RawAnimation.begin().thenPlay("shake");
	public static final RawAnimation BARK_ANIMATION = RawAnimation.begin().thenPlay("bark");
	public static final RawAnimation HEAD_TILT_ANIMATION = RawAnimation.begin().thenPlay("head_tilt");
	public static final RawAnimation SNIFF_ANIMATION = RawAnimation.begin().thenPlay("sniff");
	public static final RawAnimation FLINCH_ANIMATION = RawAnimation.begin().thenPlay("flinch");
	public static final RawAnimation STRETCH_ANIMATION = RawAnimation.begin().thenPlay("stretch");

	// horizontal blocks per tick: walking is ~0.14, following food ~0.2, panicking ~0.3
	private static final float WALK_SPEED = 0.015f;
	private static final float TROT_SPEED = 0.17f;
	private static final float RUN_SPEED = 0.25f;
	private static final int SHAKE_TICKS = 26;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	// server
	private boolean wet;
	private int shakeTicks;

	// client, drives animation choice
	private float groundSpeed;
	private int scaredTicks;
	private int excitement;

	public LunaEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
		super(entityType, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		this.goalSelector.addGoal(1, new TemptGoal(this, 1.2, LunaEntity::isFood, false));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(2, new LunaRestGoal(this));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0f));
		this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 10.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	private static boolean isFood(ItemStack stack) {
		return stack.has(DataComponents.FOOD);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_REST_STATE, (byte) 0);
	}

	public RestState getRestState() {
		return RestState.values()[this.entityData.get(DATA_REST_STATE)];
	}

	public void setRestState(RestState state) {
		this.entityData.set(DATA_REST_STATE, (byte) state.ordinal());
	}

	public boolean isShaking() {
		return shakeTicks > 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			tickAnimationState();
		} else {
			tickShake();
			tickIdleActions();
		}
	}

	private void tickShake() {
		if (isInWaterRainOrBubble()) {
			wet = true;
		} else if (wet && onGround() && getRestState() == RestState.NONE) {
			wet = false;
			shakeTicks = SHAKE_TICKS;
			getNavigation().stop();
			triggerAnim(ACTION_CONTROLLER, "shake");
			playSound(SoundEvents.WOLF_SHAKE, getSoundVolume(), (random.nextFloat() - random.nextFloat()) * 0.2f + 1.0f);
		}

		if (shakeTicks > 0) {
			shakeTicks--;
			if (shakeTicks > 4 && shakeTicks < SHAKE_TICKS - 4 && level() instanceof ServerLevel server) {
				server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 6, getBbWidth() * 0.4, 0.15, getBbWidth() * 0.4, 0.0);
			}
		}
	}

	private void tickIdleActions() {
		if (getRestState() != RestState.NONE || isShaking() || !onGround() || !getNavigation().isDone()) {
			return;
		}
		if (random.nextInt(300) != 0) {
			return;
		}

		// tilt her head at whoever is staring at her, otherwise have a sniff around
		Player player = level().getNearestPlayer(this, 6.0);
		if (player != null && isLookedAtBy(player)) {
			triggerAnim(ACTION_CONTROLLER, "head_tilt");
		} else {
			triggerAnim(ACTION_CONTROLLER, "sniff");
		}
	}

	private boolean isLookedAtBy(Player player) {
		Vec3 toLuna = getEyePosition().subtract(player.getEyePosition()).normalize();
		return player.getViewVector(1.0f).dot(toLuna) > 0.96;
	}

	private void tickAnimationState() {
		double dx = getX() - xo;
		double dz = getZ() - zo;
		groundSpeed = Mth.lerp(0.4f, groundSpeed, (float) Math.sqrt(dx * dx + dz * dz));

		if (hurtTime > 0) {
			scaredTicks = 100;
		} else if (scaredTicks > 0) {
			scaredTicks--;
		}

		if (tickCount % 5 == 0) {
			Player player = level().getNearestPlayer(this, 8.0);
			if (player == null) {
				excitement = 0;
			} else if (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())) {
				excitement = 2;
			} else {
				excitement = distanceToSqr(player) < 5.0 * 5.0 ? 1 : 0;
			}
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hurt = super.hurt(source, amount);
		if (hurt && !level().isClientSide && isAlive()) {
			triggerAnim(ACTION_CONTROLLER, "flinch");
		}
		return hurt;
	}

	@Override
	public void playAmbientSound() {
		super.playAmbientSound();
		if (!level().isClientSide && getRestState() == RestState.NONE && !isShaking()) {
			triggerAnim(ACTION_CONTROLLER, "bark");
		}
	}

	@Override
	@Nullable
	protected SoundEvent getAmbientSound() {
		return getRestState() == RestState.SLEEP ? null : LunaMod.LUNA_WOOF_SOUND_EVENT.get();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return LunaMod.LUNA_HURT_SOUND_EVENT.get();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return LunaMod.LUNA_DEATH_SOUND_EVENT.get();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.PIG_STEP, 0.15f, 1.0f);
	}

	@Override
	public Vec3 getLeashOffset() {
		return new Vec3(0.0, 0.6f * this.getEyeHeight(), this.getBbWidth() * 0.4f);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
		// later controllers win where they animate the same bones
		controllerRegistrar.add(new AnimationController<>(this, "movement", 5, this::movementPredicate));
		controllerRegistrar.add(new AnimationController<>(this, "tail", 5, this::tailPredicate));
		controllerRegistrar.add(new AnimationController<>(this, ACTION_CONTROLLER, 3, state -> PlayState.STOP)
			.triggerableAnim("shake", SHAKE_ANIMATION)
			.triggerableAnim("bark", BARK_ANIMATION)
			.triggerableAnim("head_tilt", HEAD_TILT_ANIMATION)
			.triggerableAnim("sniff", SNIFF_ANIMATION)
			.triggerableAnim("flinch", FLINCH_ANIMATION)
			.triggerableAnim("stretch", STRETCH_ANIMATION));
	}

	private PlayState movementPredicate(AnimationState<LunaEntity> state) {
		switch (getRestState()) {
			case SIT -> { return state.setAndContinue(SIT_ANIMATION); }
			case LIE -> { return state.setAndContinue(LIE_ANIMATION); }
			case SLEEP -> { return state.setAndContinue(SLEEP_ANIMATION); }
			default -> { }
		}

		if (isInWaterOrBubble()) {
			return state.setAndContinue(SWIM_ANIMATION);
		}
		if (!onGround() && Math.abs(getY() - yo) > 0.05) {
			return state.setAndContinue(AIRBORNE_ANIMATION);
		}
		if (groundSpeed > RUN_SPEED) {
			return state.setAndContinue(RUN_ANIMATION);
		}
		if (groundSpeed > TROT_SPEED) {
			return state.setAndContinue(TROT_ANIMATION);
		}
		if (groundSpeed > WALK_SPEED) {
			return state.setAndContinue(WALK_ANIMATION);
		}
		return state.setAndContinue(IDLE_ANIMATION);
	}

	private PlayState tailPredicate(AnimationState<LunaEntity> state) {
		switch (getRestState()) {
			case SIT -> { return state.setAndContinue(TAIL_SIT_ANIMATION); }
			case LIE -> { return state.setAndContinue(TAIL_LIE_ANIMATION); }
			case SLEEP -> { return state.setAndContinue(TAIL_SLEEP_ANIMATION); }
			default -> { }
		}

		if (isInWaterOrBubble()) {
			return state.setAndContinue(TAIL_SWIM_ANIMATION);
		}
		if (scaredTicks > 0) {
			return state.setAndContinue(TAIL_SCARED_ANIMATION);
		}
		if (groundSpeed > RUN_SPEED) {
			return state.setAndContinue(TAIL_RUN_ANIMATION);
		}
		return state.setAndContinue(switch (excitement) {
			case 2 -> TAIL_EXCITED_ANIMATION;
			case 1 -> TAIL_HAPPY_ANIMATION;
			default -> TAIL_RELAXED_ANIMATION;
		});
	}

}
