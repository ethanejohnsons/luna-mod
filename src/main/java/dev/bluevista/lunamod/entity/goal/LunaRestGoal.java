package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.block.DogBedBlock;
import dev.bluevista.lunamod.entity.LunaAction;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.LunaPersonality;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;

/**
 * Luna occasionally sits, lies down, or dozes off, in a dog bed if there's a free one nearby. Tamed
 * Lunas go to sleep at night until morning. After lying down she stretches before moving on.
 */
public class LunaRestGoal extends Goal {

	private static final int BED_SEARCH_RADIUS = 12;

	private final LunaEntity luna;
	@Nullable
	private Vec3 bedSpot;
	/** The bed she's lying in, so she gets up if someone breaks it. */
	@Nullable
	private BlockPos inBed;
	private float bedYaw;
	private int bedTimeout;
	private int restTicks;
	private int sleepDelay;
	private boolean overnight;
	/** Naps that start at night end soon after sunrise, however long they were meant to be. */
	private boolean startedAtNight;
	private boolean finished;

	public LunaRestGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (luna.isOrderedToSit() || luna.isBusy() || luna.getZoomiesTicks() > 0 || !canRestHere() || !luna.onGround()) {
			return false;
		}
		int chance = isBedtime() ? 40 : luna.getPersonality() == LunaPersonality.SLEEPY ? 160 : 500;
		return luna.getRandom().nextInt(reducedTickDelay(chance)) == 0 && luna.getNavigation().isDone();
	}

	@Override
	public boolean canContinueToUse() {
		return !finished && canRestHere() && !luna.isOrderedToSit()
			&& (inBed == null || luna.level().getBlockState(inBed).getBlock() instanceof DogBedBlock);
	}

	private boolean canRestHere() {
		return !luna.isInWaterOrBubble() && luna.hurtTime == 0 && luna.getTarget() == null;
	}

	private boolean isBedtime() {
		return luna.isTame() && isSleepTime();
	}

	/**
	 * The hours players can use a bed in clear weather. Going by the clock rather than Level.isNight means a
	 * daytime thunderstorm doesn't count as night, and /time set day wakes everyone straight away.
	 */
	private boolean isSleepTime() {
		long time = luna.level().getDayTime() % 24000;
		return !luna.level().dimensionType().hasFixedTime() && time >= 12542 && time < 23460;
	}

	@Override
	public void start() {
		finished = false;
		overnight = isBedtime();
		startedAtNight = isSleepTime();
		bedSpot = null;
		inBed = null;
		findBed().ifPresent(pos -> {
			inBed = pos;
			BlockState state = luna.level().getBlockState(pos);
			bedSpot = DogBedBlock.restingSpot(pos, state);
			bedYaw = DogBedBlock.restingYaw(state);
		});
		if (bedSpot != null) {
			bedTimeout = 300;
			luna.getNavigation().moveTo(bedSpot.x, bedSpot.y, bedSpot.z, 1.0);
		} else {
			beginResting();
		}
	}

	private Optional<BlockPos> findBed() {
		return BlockPos.findClosestMatch(luna.blockPosition(), BED_SEARCH_RADIUS, 3, pos -> {
			BlockState state = luna.level().getBlockState(pos);
			return state.getBlock() instanceof DogBedBlock && !isTaken(DogBedBlock.restingSpot(pos, state));
		});
	}

	private boolean isTaken(Vec3 spot) {
		return !luna.level().getEntitiesOfClass(LunaEntity.class, new AABB(spot, spot).inflate(0.6, 0.5, 0.6),
			other -> other != luna && other.getRestState() != LunaEntity.RestState.NONE).isEmpty();
	}

	private void beginResting() {
		var random = luna.getRandom();
		boolean sleepy = luna.getPersonality() == LunaPersonality.SLEEPY;
		luna.getNavigation().stop();
		boolean settled = bedSpot != null && luna.position().distanceToSqr(bedSpot) < 0.4 * 0.4;
		if (!settled) {
			inBed = null;
		}
		if (settled) {
			// the last few centimetres, so she's lying in the middle rather than half over the edge
			luna.setPos(bedSpot);
			luna.setDeltaMovement(luna.getDeltaMovement().multiply(0, 1, 0));
			luna.getMoveControl().setWantedPosition(bedSpot.x, bedSpot.y, bedSpot.z, 0);
			luna.settleInBed(bedYaw);
		}
		if (overnight) {
			luna.setRestState(LunaEntity.RestState.LIE);
			restTicks = 200;
			sleepDelay = 40;
		} else if (!sleepy && !settled && random.nextFloat() < 0.45f) {
			luna.setRestState(LunaEntity.RestState.SIT);
			restTicks = 160 + random.nextInt(240);
			sleepDelay = -1;
		} else {
			luna.setRestState(LunaEntity.RestState.LIE);
			restTicks = 400 + random.nextInt(sleepy ? 1600 : 800);
			// nobody stays awake long in a dog bed
			sleepDelay = sleepy || settled || random.nextBoolean() ? 120 + random.nextInt(180) : -1;
		}
	}

	@Override
	public void tick() {
		// every-tick goals also tick between canContinueToUse checks
		if (finished) {
			return;
		}
		if (luna.getRestState() == LunaEntity.RestState.NONE) {
			walkToBed();
			return;
		}

		if (sleepDelay > 0 && --sleepDelay == 0) {
			luna.setRestState(LunaEntity.RestState.SLEEP);
		}

		if (isSleepTime()) {
			if (overnight) {
				restTicks = Math.max(restTicks, 20);
			}
		} else if (startedAtNight) {
			// morning: up within a few seconds, not all at once
			startedAtNight = false;
			restTicks = Math.min(restTicks, 20 + luna.getRandom().nextInt(60));
		}

		if (--restTicks <= 0) {
			boolean wasLying = luna.getRestState() != LunaEntity.RestState.SIT;
			luna.setRestState(LunaEntity.RestState.NONE);
			finished = true;
			if (wasLying && luna.canStartAction()) {
				boolean yawn = luna.getPersonality() == LunaPersonality.SLEEPY && luna.getRandom().nextBoolean();
				luna.startAction(yawn ? LunaAction.YAWN : LunaAction.STRETCH);
			}
		}
	}

	private void walkToBed() {
		double dx = bedSpot.x - luna.getX();
		double dz = bedSpot.z - luna.getZ();
		double distSqr = dx * dx + dz * dz;
		if (--bedTimeout <= 0) {
			beginResting();
		} else if (distSqr < 0.15 * 0.15 && Math.abs(luna.getY() - bedSpot.y) < 0.5) {
			beginResting();
		} else if (distSqr < 1.5 * 1.5) {
			// pathfinding only gets her to the block, so step the last bit by hand
			luna.getNavigation().stop();
			luna.getMoveControl().setWantedPosition(bedSpot.x, bedSpot.y, bedSpot.z, 0.6);
		} else if (luna.getNavigation().isDone()) {
			luna.getNavigation().moveTo(bedSpot.x, bedSpot.y, bedSpot.z, 1.0);
		}
	}

	@Override
	public void stop() {
		if (luna.getRestState() != LunaEntity.RestState.NONE) {
			luna.setRestState(LunaEntity.RestState.NONE);
		}
		bedSpot = null;
		inBed = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
