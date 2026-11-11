package dev.bluevista.lunamod.entity;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.block.FoodBowlBlock;
import dev.bluevista.lunamod.entity.goal.BarkAtMonstersGoal;
import dev.bluevista.lunamod.entity.goal.EatFromBowlGoal;
import dev.bluevista.lunamod.entity.goal.FetchToyGoal;
import dev.bluevista.lunamod.entity.goal.LunaBusyGoal;
import dev.bluevista.lunamod.entity.goal.LunaRestGoal;
import dev.bluevista.lunamod.entity.goal.PoopGoal;
import dev.bluevista.lunamod.entity.goal.SnackGoal;
import dev.bluevista.lunamod.entity.goal.StrayComesHomeGoal;
import dev.bluevista.lunamod.entity.goal.TugGoal;
import dev.bluevista.lunamod.entity.goal.ZoomiesGoal;
import dev.bluevista.lunamod.item.DogToyItem;
import dev.bluevista.lunamod.registry.LunaBlocks;
import dev.bluevista.lunamod.registry.LunaEntities;
import dev.bluevista.lunamod.registry.LunaItems;
import dev.bluevista.lunamod.registry.LunaRegistries;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LunaEntity extends TamableAnimal implements GeoEntity {

	public enum RestState { NONE, SIT, LIE, SLEEP }

	private static final EntityDataAccessor<Byte> DATA_REST_STATE = SynchedEntityData.defineId(LunaEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_PERSONALITY = SynchedEntityData.defineId(LunaEntity.class, EntityDataSerializers.BYTE);
	/** Entity id of the player on the other end of the rope toy, or -1. */
	private static final EntityDataAccessor<Integer> DATA_TUG_PARTNER = SynchedEntityData.defineId(LunaEntity.class, EntityDataSerializers.INT);

	public static final String ACTION_CONTROLLER = "action";
	private static final ResourceKey<LootTable> DIG_LOOT = ResourceKey.create(Registries.LOOT_TABLE, LunaMod.id("gameplay/luna_dig"));

	// body (movement controller); legs follow the vanilla walk cycle in LunaModel while she moves
	public static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
	public static final RawAnimation SWIM_ANIMATION = RawAnimation.begin().thenLoop("swim");
	public static final RawAnimation AIRBORNE_ANIMATION = RawAnimation.begin().thenLoop("airborne");
	public static final RawAnimation SIT_ANIMATION = RawAnimation.begin().thenPlay("sit_down").thenLoop("sit_idle");
	public static final RawAnimation BEG_ANIMATION = RawAnimation.begin().thenPlay("sit_down").thenLoop("beg");
	public static final RawAnimation LIE_ANIMATION = RawAnimation.begin().thenPlay("lie_down").thenLoop("lie_idle");
	public static final RawAnimation SLEEP_ANIMATION = RawAnimation.begin().thenPlay("fall_asleep").thenLoop("sleep");
	public static final RawAnimation TUG_ANIMATION = RawAnimation.begin().thenLoop("tug");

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

	// horizontal blocks per tick: walking is ~0.14, following food ~0.2, panicking ~0.3
	private static final float WALK_SPEED = 0.015f;
	private static final float RUN_SPEED = 0.25f;

	private static final int TRUST_TO_TAME = 5;
	private static final int WILD_HEALTH = 10;
	private static final int TAME_HEALTH = 20;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	// server
	private boolean wet;
	@Nullable
	private LunaAction action;
	private int actionTicks;
	@Nullable
	private BlockPos eatingFrom;
	private boolean zoomiesAfterBow;
	private int zoomiesTicks;
	private int howlDelay;
	/** Ticks until she'll howl again, so a pack doesn't keep setting each other off all night. */
	private int howlCooldown;
	private int pantTicks;
	private int petCooldown;
	private int hungerTicks;
	private int trust;
	/** Counts down after she eats; at 0 she needs to go. -1 when there's nothing to digest. */
	private int digestTicks = -1;
	private boolean lastAmbientWasWoof;
	/** Which way she faces while resting in a dog bed, or NaN when she isn't in one. */
	private float bedYaw = Float.NaN;
	/** The food bowl a stray is on her way to, see StrayComesHomeGoal. */
	@Nullable
	private BlockPos strayHome;

	// client, drives animation choice
	private float groundSpeed;
	private int scaredTicks;
	/** 0 nobody around, 1 someone close, 2 someone holding a toy, 3 someone holding food */
	private int excitement;
	private boolean walkCycle;

	public LunaEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
		super(entityType, level);
		this.setGuaranteedDrop(EquipmentSlot.MAINHAND);
		if (!level.isClientSide) {
			this.setPersonality(LunaPersonality.random(this.random));
		}
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new TugGoal(this));
		this.goalSelector.addGoal(1, new LunaBusyGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return !(isTame() && getPersonality() == LunaPersonality.BRAVE) && super.shouldPanic();
			}
		});
		this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new ZoomiesGoal(this));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
		this.goalSelector.addGoal(3, new StrayComesHomeGoal(this));
		// above fetching, snacking and following, so a Luna in love actually goes and finds her partner
		this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false) {
			@Override
			public boolean canUse() {
				// otherwise she just trails after whoever's still holding the food she was bred with
				return !isInLove() && super.canUse();
			}
		});
		this.goalSelector.addGoal(4, new FetchToyGoal(this));
		this.goalSelector.addGoal(4, new EatFromBowlGoal(this));
		this.goalSelector.addGoal(4, new SnackGoal(this));
		this.goalSelector.addGoal(4, new PoopGoal(this));
		this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 4.0f, 2.0f) {
			@Override
			public boolean canUse() {
				return getPersonality() == LunaPersonality.CLINGY && super.canUse();
			}
		});
		this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 10.0f, 2.0f) {
			@Override
			public boolean canUse() {
				return getPersonality() != LunaPersonality.CLINGY && super.canUse();
			}
		});
		this.goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
		this.goalSelector.addGoal(7, new LunaRestGoal(this));
		this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(8, new BarkAtMonstersGoal(this));
		this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0f));
		this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

		// only brave Lunas fight, and only once someone's earned it
		this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this) {
			@Override
			public boolean canUse() {
				return getPersonality() == LunaPersonality.BRAVE && super.canUse();
			}
		});
		this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this) {
			@Override
			public boolean canUse() {
				return getPersonality() == LunaPersonality.BRAVE && super.canUse();
			}
		});
		this.targetSelector.addGoal(3, new HurtByTargetGoal(this) {
			@Override
			public boolean canUse() {
				return isTame() && getPersonality() == LunaPersonality.BRAVE && super.canUse();
			}
		});
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, WILD_HEALTH)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.ATTACK_DAMAGE, 3.0);
	}

	// ------------------------------------------------------------------ state

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_REST_STATE, (byte) 0);
		builder.define(DATA_PERSONALITY, (byte) 0);
		builder.define(DATA_TUG_PARTNER, -1);
	}

	public RestState getRestState() {
		return RestState.values()[this.entityData.get(DATA_REST_STATE)];
	}

	/** Lying down or asleep: she stays put until she gets up. */
	public boolean isLyingDown() {
		RestState state = getRestState();
		return state == RestState.LIE || state == RestState.SLEEP;
	}

	@Override
	public void travel(Vec3 input) {
		if (isLyingDown()) {
			// no crawling around on her belly, and no sliding off
			setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
			input = Vec3.ZERO;
		}
		super.travel(input);
	}

	@Override
	public boolean isPushable() {
		return !isLyingDown() && super.isPushable();
	}

	public void setRestState(RestState state) {
		this.entityData.set(DATA_REST_STATE, (byte) state.ordinal());
		if (state == RestState.NONE) {
			bedYaw = Float.NaN;
		}
	}

	/** Turns her to lie along the bed, facing out of the open end, and keeps her that way until she gets up. */
	public void settleInBed(float yaw) {
		bedYaw = yaw;
		faceBed();
	}

	private void faceBed() {
		setYRot(bedYaw);
		yBodyRot = bedYaw;
		yHeadRot = bedYaw;
	}

	public LunaPersonality getPersonality() {
		return LunaPersonality.values()[this.entityData.get(DATA_PERSONALITY)];
	}

	public void setPersonality(LunaPersonality personality) {
		this.entityData.set(DATA_PERSONALITY, (byte) personality.ordinal());
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putString("Personality", getPersonality().getSerializedName());
		tag.putInt("Trust", trust);
		tag.putInt("Hunger", hungerTicks);
		tag.putInt("Digesting", digestTicks);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("Personality")) {
			setPersonality(LunaPersonality.byName(tag.getString("Personality")));
		}
		trust = tag.getInt("Trust");
		hungerTicks = tag.getInt("Hunger");
		digestTicks = tag.contains("Digesting") ? tag.getInt("Digesting") : -1;
	}

	@Override
	public void setTame(boolean tame, boolean applyTamingSideEffects) {
		super.setTame(tame, applyTamingSideEffects);
		if (applyTamingSideEffects) {
			getAttribute(Attributes.MAX_HEALTH).setBaseValue(tame ? TAME_HEALTH : WILD_HEALTH);
			setHealth(getMaxHealth());
		}
	}

	public boolean isHungry() {
		return hungerTicks <= 0;
	}

	public void startZoomies(int ticks) {
		zoomiesTicks = ticks;
	}

	public int getZoomiesTicks() {
		return zoomiesTicks;
	}

	public void tickZoomies() {
		if (zoomiesTicks > 0) {
			zoomiesTicks--;
		}
	}

	public void endZoomies() {
		zoomiesTicks = 0;
		pantTicks = 600;
	}

	// ------------------------------------------------------------------ food & breeding

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(LunaRegistries.LUNA_FOOD);
	}

	@Override
	@Nullable
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		LunaEntity pup = LunaEntities.LUNA.get().create(level);
		if (pup != null && partner instanceof LunaEntity other) {
			// pups mostly take after a parent
			pup.setPersonality(random.nextFloat() < 0.2f
				? LunaPersonality.random(random)
				: (random.nextBoolean() ? getPersonality() : other.getPersonality()));
			if (getOwnerUUID() != null) {
				pup.setOwnerUUID(getOwnerUUID());
				pup.setTame(true, true);
			}
		}
		return pup;
	}

	@Override
	public boolean canMate(Animal other) {
		return other instanceof LunaEntity luna
			&& isTame() && luna.isTame()
			&& !isInSittingPose() && !luna.isInSittingPose()
			&& super.canMate(other);
	}

	// ------------------------------------------------------------------ interaction

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean emptyHand = hand == InteractionHand.MAIN_HAND && stack.isEmpty();

		if (level().isClientSide) {
			boolean handled = isOwnedBy(player) || isFood(stack) || stack.is(LunaItems.DOG_TREAT) || stack.is(Items.BONE) || stack.is(LunaItems.ROPE_TOY) || emptyHand;
			return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
		}

		// anyone can play tug of war; sneak to hand the rope over instead
		if (stack.is(LunaItems.ROPE_TOY) && !player.isSecondaryUseActive() && canStartTug()) {
			startTug(player);
			return InteractionResult.SUCCESS;
		}

		if (isTame()) {
			if (isFood(stack) && getHealth() < getMaxHealth()) {
				eatFromHand(player, stack);
				return InteractionResult.SUCCESS;
			}
			if (isOwnedBy(player)) {
				if (stack.getItem() instanceof DogToyItem && getMainHandItem().isEmpty()) {
					setItemInHand(InteractionHand.MAIN_HAND, stack.copyWithCount(1));
					stack.consume(1, player);
					startActionIfIdle(LunaAction.HAPPY_WIGGLE);
					return InteractionResult.SUCCESS;
				}
				if (emptyHand) {
					if (player.isSecondaryUseActive()) {
						toggleSitting();
					} else if (!getMainHandItem().isEmpty()) {
						dropHeldItem(player);
					} else {
						pet(player);
					}
					return InteractionResult.SUCCESS;
				}
			}
			return super.mobInteract(player, hand);
		}

		if (isFood(stack) || stack.is(LunaItems.DOG_TREAT) || stack.is(Items.BONE)) {
			befriendWithFood(player, stack);
			return InteractionResult.SUCCESS;
		}
		if (emptyHand) {
			pet(player);
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	private void eatFromHand(Player player, ItemStack stack) {
		FoodProperties food = stack.getFoodProperties(this);
		heal(food != null ? 2.0f * food.nutrition() : 2.0f);
		stack.consume(1, player);
		chompEffects(stack);
	}

	public void eatFromGround(ItemEntity item) {
		ItemStack stack = item.getItem().copy();
		FoodProperties food = stack.getFoodProperties(this);
		heal(food != null ? 2.0f * food.nutrition() : 2.0f);
		chompEffects(stack);
		stack.shrink(1);
		if (stack.isEmpty()) {
			item.discard();
		} else {
			item.setItem(stack);
		}
	}

	private void chompEffects(ItemStack food) {
		triggerAnim(ACTION_CONTROLLER, "eat");
		playSound(LunaSounds.EAT.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
		particles(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), getEyePosition().add(getLookAngle().scale(0.5)), 6, 0.15);
		hungerTicks = getPersonality() == LunaPersonality.FOODIE ? 2400 : 9600;
		if (digestTicks < 0) {
			digestTicks = 1200 + random.nextInt(1800);
		}
	}

	public boolean needsToPoop() {
		return digestTicks == 0;
	}

	private void befriendWithFood(Player player, ItemStack stack) {
		float tameChance = stack.is(LunaItems.DOG_TREAT) ? 0.5f : stack.is(Items.BONE) ? 0.33f : 0.0f;
		int trustGained = stack.is(LunaItems.DOG_TREAT) ? 2 : 1;
		if (isFood(stack)) {
			eatFromHand(player, stack);
		} else {
			stack.consume(1, player);
			playSound(SoundEvents.GENERIC_EAT, 1.0f, 1.0f);
		}

		if (random.nextFloat() < tameChance) {
			befriend(player);
		} else {
			addTrust(player, trustGained);
		}
	}

	/** Treats, play and pets all count. Enough of it and she's yours. */
	public void addTrust(Player player, int amount) {
		if (isTame()) {
			return;
		}
		trust += amount;
		if (trust >= TRUST_TO_TAME) {
			befriend(player);
		} else {
			particles(ParticleTypes.HAPPY_VILLAGER, position().add(0, 0.8, 0), 5, 0.4);
		}
	}

	private void befriend(Player player) {
		if (EventHooks.onAnimalTame(this, player)) {
			return;
		}
		tame(player);
		navigation.stop();
		setTarget(null);
		level().broadcastEntityEvent(this, (byte) 7);
		startActionIfIdle(LunaAction.HAPPY_WIGGLE);
		player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.lunamod.tamed", getDisplayName(), getPersonality().getDisplayName()), false);
	}

	private void pet(Player player) {
		particles(ParticleTypes.HEART, position().add(0, 0.9, 0), 3, 0.3);
		playSound(LunaSounds.PANT.get(), 0.8f, getVoicePitch());
		pantTicks = 200;

		float flopChance = switch (getPersonality()) {
			case GOOFY -> 0.5f;
			case PLAYFUL, CLINGY -> 0.3f;
			default -> 0.1f;
		};
		startActionIfIdle(random.nextFloat() < flopChance ? LunaAction.FLOP : LunaAction.HAPPY_WIGGLE);

		if (!isTame() && petCooldown == 0) {
			petCooldown = 600;
			addTrust(player, 1);
		}
	}

	private void toggleSitting() {
		endTug(null);
		setOrderedToSit(!isOrderedToSit());
		jumping = false;
		navigation.stop();
		setTarget(null);
		cancelAction();
		setRestState(RestState.NONE);
	}

	/** Drops whatever's in her mouth, tossed gently toward someone. */
	public void dropHeldItem(@Nullable Entity toward) {
		ItemStack held = getMainHandItem();
		if (held.isEmpty()) {
			return;
		}
		Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.4)).subtract(0, 0.2, 0);
		ItemEntity item = new ItemEntity(level(), mouth.x, mouth.y, mouth.z, held.copy());
		if (toward != null) {
			item.setDeltaMovement(toward.position().subtract(mouth).normalize().scale(0.2).add(0, 0.15, 0));
		}
		item.setNoPickUpDelay();
		level().addFreshEntity(item);
		setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	/** Called by the fetch goal once she's brought a toy back to someone. */
	public void deliverToy(Player player) {
		dropHeldItem(player);
		pantTicks = 300;
		if (!isTame()) {
			addTrust(player, 2);
		}
		if (canStartAction()) {
			startAction(LunaAction.PLAY_BOW);
		}
	}

	/** Someone squeaked a toy nearby. */
	public void hearSqueak(Player player) {
		if (canStartAction() && distanceToSqr(player) < 12 * 12) {
			getLookControl().setLookAt(player);
			startAction(random.nextBoolean() ? LunaAction.HEAD_TILT : LunaAction.PLAY_BOW);
		}
	}

	// ------------------------------------------------------------------ tug of war

	public boolean isTugging() {
		return entityData.get(DATA_TUG_PARTNER) >= 0;
	}

	public int getTugPartnerId() {
		return entityData.get(DATA_TUG_PARTNER);
	}

	@Nullable
	public Player getTugPartner() {
		int id = entityData.get(DATA_TUG_PARTNER);
		return id >= 0 && level().getEntity(id) instanceof Player player && player.isAlive() && !player.isSpectator() ? player : null;
	}

	public static boolean isHoldingRope(Player player) {
		return player.getMainHandItem().is(LunaItems.ROPE_TOY) || player.getOffhandItem().is(LunaItems.ROPE_TOY);
	}

	private boolean canStartTug() {
		return !isTugging() && !isOrderedToSit() && onGround() && !isInWaterOrBubble() && zoomiesTicks == 0 && getTarget() == null;
	}

	void startTug(Player player) {
		cancelAction();
		setRestState(RestState.NONE);
		dropHeldItem(player);
		navigation.stop();
		entityData.set(DATA_TUG_PARTNER, player.getId());
		playSound(LunaSounds.GROWL.get(), 0.8f, 1.3f);
	}

	/**
	 * Ends a game of tug. lunaWon is null when it was cut short (the player let go, walked off, or
	 * something else came up), in which case nobody wins.
	 */
	public void endTug(@Nullable Boolean lunaWon) {
		Player partner = getTugPartner();
		if (!isTugging()) {
			return;
		}
		entityData.set(DATA_TUG_PARTNER, -1);
		if (partner == null || lunaWon == null) {
			return;
		}
		if (lunaWon) {
			// one last yank and the toy's hers
			InteractionHand hand = partner.getMainHandItem().is(LunaItems.ROPE_TOY) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
			ItemStack rope = partner.getItemInHand(hand);
			if (getMainHandItem().isEmpty()) {
				setItemInHand(InteractionHand.MAIN_HAND, rope.copyWithCount(1));
				rope.consume(1, partner);
			}
			Vec3 yank = new Vec3(getX() - partner.getX(), 0, getZ() - partner.getZ()).normalize().scale(0.6);
			partner.setDeltaMovement(partner.getDeltaMovement().add(yank.x, 0.25, yank.z));
			partner.hurtMarked = true;
			playSound(LunaSounds.WOOF.get(), getSoundVolume(), getVoicePitch());
			startZoomies(100 + random.nextInt(60));
		} else {
			// she wants a rematch
			pantTicks = 300;
			startActionIfIdle(LunaAction.PLAY_BOW);
		}
		if (!isTame()) {
			addTrust(partner, 2);
		}
	}

	// ------------------------------------------------------------------ actions

	@Nullable
	public BlockPos getStrayHome() {
		return strayHome;
	}

	public void setStrayHome(@Nullable BlockPos home) {
		this.strayHome = home;
	}

	public boolean isBusy() {
		return action != null;
	}

	public boolean canStartAction() {
		return action == null
			&& !isTugging()
			&& getRestState() == RestState.NONE
			&& !isInSittingPose()
			&& onGround()
			&& !isInWaterOrBubble()
			&& zoomiesTicks == 0
			&& getTarget() == null;
	}

	private void startActionIfIdle(LunaAction action) {
		if (canStartAction()) {
			startAction(action);
		}
	}

	public void startAction(LunaAction action) {
		this.action = action;
		this.actionTicks = 0;
		navigation.stop();
		triggerAnim(ACTION_CONTROLLER, action.animation);

		switch (action) {
			case SHAKE -> playSound(LunaSounds.SHAKE.get(), getSoundVolume(), getVoicePitch());
			case FLOP -> playSound(LunaSounds.PANT.get(), 0.8f, getVoicePitch());
			case HOWL -> {
				// everyone nearby joins in, but someone joining in doesn't set the rest off again
				boolean joining = howlCooldown < 0;
				howlCooldown = 3600 + random.nextInt(3600);
				if (!joining) {
					for (LunaEntity other : level().getEntitiesOfClass(LunaEntity.class, getBoundingBox().inflate(48))) {
						if (other != this && other.howlDelay == 0 && other.howlCooldown <= 0 && other.canStartAction()) {
							other.howlDelay = 10 + random.nextInt(40);
						}
					}
				}
			}
			default -> { }
		}
	}

	public void startEating(BlockPos bowl) {
		eatingFrom = bowl;
		startAction(LunaAction.EAT);
	}

	private void cancelAction() {
		if (action != null) {
			stopTriggeredAnim(ACTION_CONTROLLER, action.animation);
		}
		action = null;
		eatingFrom = null;
		zoomiesAfterBow = false;
	}

	private void tickAction() {
		LunaAction current = this.action;
		int t = ++actionTicks;

		switch (current) {
			case SNIFF -> {
				if (t == 10) playSound(LunaSounds.SNIFF.get(), 0.6f, 1.0f);
			}
			case HEAD_TILT -> {
				if (t == 4 && random.nextBoolean()) playSound(LunaSounds.WHINE.get(), 0.5f, 1.3f);
			}
			case SNEEZE -> {
				if (t == 8) {
					playSound(LunaSounds.SNEEZE.get(), 1.0f, getVoicePitch());
					particles(ParticleTypes.POOF, getEyePosition().add(getLookAngle().scale(0.6)), 3, 0.05);
				}
			}
			case TAIL_CHASE -> {
				if (t == 30) playSound(LunaSounds.WOOF.get(), getSoundVolume(), getVoicePitch());
			}
			case HOWL -> {
				if (t == 12) playSound(LunaSounds.HOWL.get(), 3.0f, getVoicePitch());
			}
			case EAT -> {
				if (t == 8 || t == 20) playSound(LunaSounds.EAT.get(), 0.8f, getVoicePitch());
			}
			case DIG -> {
				BlockState ground = level().getBlockState(blockPosition().below());
				if (t > 6 && t < 50 && t % 5 == 0) {
					playSound(ground.getSoundType().getHitSound(), 0.4f, 0.8f + random.nextFloat() * 0.4f);
					if (t % 10 == 0) {
						playSound(LunaSounds.DIG.get(), 0.8f, 0.9f + random.nextFloat() * 0.2f);
					}
					particles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getEyePosition().add(getLookAngle().scale(0.5)).subtract(0, 0.4, 0), 6, 0.2);
				}
			}
			case POOP -> {
				if (t == 60) {
					doBusiness();
				} else if (t > 66 && t < 84 && t % 4 == 0) {
					BlockState ground = level().getBlockState(blockPosition().below());
					particles(new BlockParticleOption(ParticleTypes.BLOCK, ground), position().subtract(facing().scale(0.7)).add(0, 0.1, 0), 4, 0.15);
				}
			}
			case SHAKE -> {
				if (t > 4 && t < current.ticks - 4) {
					particles(ParticleTypes.SPLASH, position().add(0, getBbHeight() * 0.6, 0), 6, getBbWidth() * 0.4);
				}
			}
			default -> { }
		}

		if (t >= current.ticks) {
			this.action = null;
			finishAction(current);
		}
	}

	private void finishAction(LunaAction finished) {
		switch (finished) {
			case EAT -> {
				if (eatingFrom != null && FoodBowlBlock.hasFood(level().getBlockState(eatingFrom))) {
					FoodBowlBlock.eatServing(level(), eatingFrom);
					heal(6.0f);
					chompEffects(new ItemStack(LunaItems.DOG_TREAT.get()));
				}
				eatingFrom = null;
			}
			case DIG -> digUpGift();
			case PLAY_BOW -> {
				if (zoomiesAfterBow) {
					zoomiesAfterBow = false;
					startZoomies(100 + random.nextInt(60));
				}
			}
			case POOP -> {
				// post-poop zoomies are a real thing
				boolean wild = getPersonality() == LunaPersonality.GOOFY || getPersonality() == LunaPersonality.PLAYFUL;
				if (random.nextFloat() < (wild ? 0.5f : 0.2f)) {
					startZoomies(80 + random.nextInt(60));
				}
			}
			case SHAKE -> {
				// the classic post-bath zoomies
				boolean wild = getPersonality() == LunaPersonality.GOOFY || getPersonality() == LunaPersonality.PLAYFUL;
				if (random.nextFloat() < (wild ? 0.75f : 0.35f)) {
					startZoomies(100 + random.nextInt(60));
				}
			}
			default -> { }
		}
	}

	private void digUpGift() {
		if (!(level() instanceof ServerLevel server) || !isDiggable(level().getBlockState(blockPosition().below()))) {
			return;
		}
		LootTable table = server.getServer().reloadableRegistries().getLootTable(DIG_LOOT);
		LootParams params = new LootParams.Builder(server)
			.withParameter(LootContextParams.ORIGIN, position())
			.withParameter(LootContextParams.THIS_ENTITY, this)
			.create(LootContextParamSets.GIFT);
		for (ItemStack gift : table.getRandomItems(params)) {
			spawnAtLocation(gift, 0.3f);
		}
	}

	/** Leaves a little something behind her. */
	private void doBusiness() {
		digestTicks = -1;
		playSound(LunaSounds.POOP.get(), 0.8f, isBaby() ? 1.4f : 1.0f);
		Vec3 behind = position().subtract(facing().scale(0.55));
		BlockPos pos = BlockPos.containing(behind.x, getY() + 0.01, behind.z);
		BlockState poop = LunaBlocks.DOG_POOP.get().defaultBlockState();
		if (level().getBlockState(pos).canBeReplaced() && level().getFluidState(pos).isEmpty() && poop.canSurvive(level(), pos)) {
			level().setBlockAndUpdate(pos, poop);
		} else {
			spawnAtLocation(new ItemStack(LunaItems.DOG_POOP.get()), 0.1f);
		}
	}

	private Vec3 facing() {
		return Vec3.directionFromRotation(0, getYRot());
	}

	private static boolean isDiggable(BlockState ground) {
		return ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND);
	}

	@Nullable
	private LunaAction pickIdleAction() {
		LunaPersonality p = getPersonality();
		Player player = level().getNearestPlayer(this, 6.0);
		boolean staredAt = player != null && isLookedAtBy(player);
		boolean night = level().isNight() && level().canSeeSky(blockPosition());

		float[] weights = new float[LunaAction.values().length];
		weights[LunaAction.SNIFF.ordinal()] = 4 + (p == LunaPersonality.FOODIE ? 3 : 0);
		weights[LunaAction.HEAD_TILT.ordinal()] = staredAt ? 8 : (p == LunaPersonality.CLINGY && player != null ? 2 : 0);
		weights[LunaAction.SNEEZE.ordinal()] = 1 + (p == LunaPersonality.GOOFY ? 3 : 0);
		weights[LunaAction.TAIL_CHASE.ordinal()] = 0.4f + (p == LunaPersonality.GOOFY ? 3 : 0) + (p == LunaPersonality.PLAYFUL ? 1.5f : 0);
		weights[LunaAction.DIG.ordinal()] = isDiggable(level().getBlockState(blockPosition().below()))
			? 1 + (p == LunaPersonality.FOODIE ? 2 : 0) + (p == LunaPersonality.GOOFY || p == LunaPersonality.PLAYFUL ? 1 : 0)
			: 0;
		weights[LunaAction.YAWN.ordinal()] = 0.8f + (p == LunaPersonality.SLEEPY ? 4 : 0);
		weights[LunaAction.HOWL.ordinal()] = night && howlCooldown <= 0 ? (level().getMoonPhase() == 0 ? 2 : 0.5f) + (p == LunaPersonality.BRAVE ? 0.5f : 0) : 0;
		weights[LunaAction.FLOP.ordinal()] = p == LunaPersonality.GOOFY ? 1 : 0;
		// play bow leads into the zoomies
		weights[LunaAction.PLAY_BOW.ordinal()] = switch (p) {
			case PLAYFUL -> 1.2f;
			case GOOFY -> 0.8f;
			default -> 0.2f;
		};

		float total = 0;
		for (float w : weights) total += w;
		float roll = random.nextFloat() * total;
		for (LunaAction candidate : LunaAction.values()) {
			roll -= weights[candidate.ordinal()];
			if (roll < 0) {
				zoomiesAfterBow = candidate == LunaAction.PLAY_BOW;
				return candidate;
			}
		}
		return null;
	}

	private boolean isLookedAtBy(Player player) {
		Vec3 toLuna = getEyePosition().subtract(player.getEyePosition()).normalize();
		return player.getViewVector(1.0f).dot(toLuna) > 0.96;
	}

	private void particles(ParticleOptions particle, Vec3 at, int count, double spread) {
		if (level() instanceof ServerLevel server) {
			server.sendParticles(particle, at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0.0);
		}
	}

	// ------------------------------------------------------------------ ticking

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			tickAnimationState();
			return;
		}

		if (!Float.isNaN(bedYaw)) {
			faceBed();
		}

		if (petCooldown > 0) petCooldown--;
		if (pantTicks > 0) pantTicks--;
		if (hungerTicks > 0) hungerTicks--;
		if (digestTicks > 0) digestTicks--;
		// she doesn't only go after meals
		if (digestTicks < 0 && random.nextInt(24000) == 0) digestTicks = 1;

		if (isInWaterRainOrBubble()) {
			wet = true;
		} else if (wet && canStartAction()) {
			wet = false;
			startAction(LunaAction.SHAKE);
		}

		if (howlCooldown > 0) {
			howlCooldown--;
		}
		if (action != null) {
			tickAction();
		} else if (howlDelay > 0) {
			if (--howlDelay == 0 && canStartAction()) {
				howlCooldown = -1;
				startAction(LunaAction.HOWL);
			}
		} else if (random.nextInt(350) == 0 && !isInLove() && canStartAction() && getNavigation().isDone()) {
			LunaAction idle = pickIdleAction();
			if (idle != null) {
				startAction(idle);
			}
		}
	}

	private void tickAnimationState() {
		double dx = getX() - xo;
		double dz = getZ() - zo;
		groundSpeed = Mth.lerp(0.4f, groundSpeed, (float) Math.sqrt(dx * dx + dz * dz));
		walkCycle = !isTugging() && !isInSittingPose() && getRestState() == RestState.NONE && !isInWaterOrBubble() && !isAirborne();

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
				excitement = 3;
			} else if (player.getMainHandItem().getItem() instanceof DogToyItem || player.getOffhandItem().getItem() instanceof DogToyItem) {
				excitement = 2;
			} else {
				excitement = distanceToSqr(player) < 5.0 * 5.0 ? 1 : 0;
			}
		}
	}

	private boolean isAirborne() {
		return !onGround() && Math.abs(getY() - yo) > 0.05;
	}

	/** Client only: whether LunaModel should swing her legs with the vanilla walk cycle. */
	public boolean usesWalkCycle() {
		return walkCycle;
	}

	// ------------------------------------------------------------------ combat & damage

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hurt = super.hurt(source, amount);
		if (hurt && !level().isClientSide && isAlive()) {
			endTug(null);
			cancelAction();
			zoomiesTicks = 0;
			triggerAnim(ACTION_CONTROLLER, "flinch");
		}
		return hurt;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		triggerAnim(ACTION_CONTROLLER, "bark");
		playSound(LunaSounds.GROWL.get(), 1.0f, getVoicePitch());
		return super.doHurtTarget(target);
	}

	@Override
	public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
		if (target instanceof Creeper || target instanceof Ghast || target instanceof Player) {
			return false;
		}
		return !(target instanceof TamableAnimal pet && pet.isTame() && pet.getOwner() == owner);
	}

	// ------------------------------------------------------------------ sounds

	@Override
	public int getAmbientSoundInterval() {
		return 160;
	}

	@Override
	public void playAmbientSound() {
		super.playAmbientSound();
		if (lastAmbientWasWoof && canStartAction()) {
			triggerAnim(ACTION_CONTROLLER, "bark");
		}
	}

	@Override
	@Nullable
	protected SoundEvent getAmbientSound() {
		lastAmbientWasWoof = false;
		if (getRestState() == RestState.SLEEP) {
			return LunaSounds.SNORE.get();
		}
		if (pantTicks > 0) {
			return LunaSounds.PANT.get();
		}
		if (getHealth() < getMaxHealth() * 0.4f) {
			return LunaSounds.WHINE.get();
		}
		if (getPersonality() == LunaPersonality.CLINGY && getOwner() != null && distanceToSqr(getOwner()) > 16 * 16) {
			return LunaSounds.WHINE.get();
		}
		if (getRestState() != RestState.NONE || random.nextInt(4) == 0) {
			return LunaSounds.PANT.get();
		}
		lastAmbientWasWoof = true;
		return LunaSounds.WOOF.get();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return LunaSounds.HURT.get();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return LunaSounds.DEATH.get();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.WOLF_STEP, 0.15f, 1.0f);
		// her collar jingles every few steps
		if (random.nextInt(3) == 0) {
			this.playSound(LunaSounds.STEP.get(), 0.5f, 0.9f + random.nextFloat() * 0.2f);
		}
	}

	@Override
	public Vec3 getLeashOffset() {
		return new Vec3(0.0, 0.6f * this.getEyeHeight(), this.getBbWidth() * 0.4f);
	}

	// ------------------------------------------------------------------ animation

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
		// later controllers win where they animate the same bones
		controllerRegistrar.add(new AnimationController<>(this, "movement", 5, this::movementPredicate));
		controllerRegistrar.add(new AnimationController<>(this, "tail", 5, this::tailPredicate));
		var actions = new AnimationController<>(this, ACTION_CONTROLLER, 3, state -> PlayState.STOP);
		for (LunaAction action : LunaAction.values()) {
			actions.triggerableAnim(action.animation, RawAnimation.begin().thenPlay(action.animation));
		}
		actions.triggerableAnim("bark", RawAnimation.begin().thenPlay("bark"));
		actions.triggerableAnim("flinch", RawAnimation.begin().thenPlay("flinch"));
		controllerRegistrar.add(actions);
	}

	private PlayState movementPredicate(AnimationState<LunaEntity> state) {
		if (isTugging()) {
			return state.setAndContinue(TUG_ANIMATION);
		}
		if (isInSittingPose()) {
			return state.setAndContinue(SIT_ANIMATION);
		}
		switch (getRestState()) {
			case SIT -> { return state.setAndContinue(SIT_ANIMATION); }
			case LIE -> { return state.setAndContinue(LIE_ANIMATION); }
			case SLEEP -> { return state.setAndContinue(SLEEP_ANIMATION); }
			default -> { }
		}

		if (isInWaterOrBubble()) {
			return state.setAndContinue(SWIM_ANIMATION);
		}
		if (isAirborne()) {
			return state.setAndContinue(AIRBORNE_ANIMATION);
		}
		if (groundSpeed < WALK_SPEED && excitement == 3) {
			return state.setAndContinue(BEG_ANIMATION);
		}
		return state.setAndContinue(IDLE_ANIMATION);
	}

	private PlayState tailPredicate(AnimationState<LunaEntity> state) {
		if (isTugging()) {
			return state.setAndContinue(TAIL_EXCITED_ANIMATION);
		}
		if (isInSittingPose()) {
			return state.setAndContinue(TAIL_SIT_ANIMATION);
		}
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
		if (excitement >= 2 || !getMainHandItem().isEmpty()) {
			return state.setAndContinue(TAIL_EXCITED_ANIMATION);
		}
		return state.setAndContinue(excitement == 1 ? TAIL_HAPPY_ANIMATION : TAIL_RELAXED_ANIMATION);
	}

}
