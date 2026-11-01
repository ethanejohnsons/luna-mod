package dev.bluevista.lunamod.entity;

import dev.bluevista.lunamod.LunaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LunaEntity extends PathfinderMob implements GeoEntity {

	public static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
	public static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("walk");
	public static final RawAnimation RUN_ANIMATION = RawAnimation.begin().thenLoop("run");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public LunaEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
		super(entityType, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		this.goalSelector.addGoal(1, new TemptGoal(this, 1.2, stack -> stack.has(DataComponents.FOOD), false));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0f));
		this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 10.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return LunaMod.LUNA_WOOF_SOUND_EVENT.get();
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
		controllerRegistrar.add((new AnimationController<>(this, "luna_controller", 3, this::predicate)));
	}

	private PlayState predicate(AnimationState<LunaEntity> state) {
		var vel2 = getDeltaMovement().lengthSqr();
		if (state.isMoving()) {
			if (vel2 > 0.008) {
				return state.setAndContinue(RUN_ANIMATION);
			} else if (vel2 > 0.001) {
				return state.setAndContinue(WALK_ANIMATION);
			}
		}
		return state.setAndContinue(IDLE_ANIMATION);
	}

}
