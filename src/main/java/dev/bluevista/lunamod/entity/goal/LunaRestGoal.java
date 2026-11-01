package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.block.DogBedBlock;
import dev.bluevista.lunamod.entity.LunaAction;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.LunaPersonality;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Luna occasionally sits, lies down, or dozes off, on her dog bed if she has one nearby. Tamed
 * Lunas go to sleep at night until morning. After lying down she stretches before moving on.
 */
public class LunaRestGoal extends Goal {

	private static final int BED_SEARCH_RADIUS = 12;

	private final LunaEntity luna;
	@Nullable
	private BlockPos bed;
	private int bedTimeout;
	private int restTicks;
	private int sleepDelay;
	private boolean overnight;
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
		return !finished && canRestHere() && !luna.isOrderedToSit();
	}

	private boolean canRestHere() {
		return !luna.isInWaterOrBubble() && luna.hurtTime == 0 && luna.getTarget() == null;
	}

	private boolean isBedtime() {
		return luna.isTame() && luna.level().isNight();
	}

	@Override
	public void start() {
		finished = false;
		overnight = isBedtime();
		bed = luna.isTame() ? findBed() : null;
		if (bed != null) {
			bedTimeout = 200;
			luna.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 1.0);
		} else {
			beginResting();
		}
	}

	@Nullable
	private BlockPos findBed() {
		return BlockPos.findClosestMatch(luna.blockPosition(), BED_SEARCH_RADIUS, 3,
			pos -> luna.level().getBlockState(pos).getBlock() instanceof DogBedBlock).orElse(null);
	}

	private void beginResting() {
		var random = luna.getRandom();
		boolean sleepy = luna.getPersonality() == LunaPersonality.SLEEPY;
		luna.getNavigation().stop();
		if (overnight) {
			luna.setRestState(LunaEntity.RestState.LIE);
			restTicks = 200;
			sleepDelay = 40;
		} else if (!sleepy && random.nextFloat() < (bed != null ? 0.15f : 0.45f)) {
			luna.setRestState(LunaEntity.RestState.SIT);
			restTicks = 160 + random.nextInt(240);
			sleepDelay = -1;
		} else {
			luna.setRestState(LunaEntity.RestState.LIE);
			restTicks = 400 + random.nextInt(sleepy ? 1600 : 800);
			sleepDelay = sleepy || random.nextBoolean() ? 120 + random.nextInt(180) : -1;
		}
	}

	@Override
	public void tick() {
		// every-tick goals also tick between canContinueToUse checks
		if (finished) {
			return;
		}
		if (luna.getRestState() == LunaEntity.RestState.NONE) {
			// still walking to the bed
			var center = bed.getBottomCenter();
			if (luna.position().distanceToSqr(center.x, luna.getY(), center.z) < 0.5 * 0.5 || --bedTimeout <= 0) {
				beginResting();
			} else if (luna.getNavigation().isDone()) {
				luna.getNavigation().moveTo(center.x, center.y, center.z, 1.0);
			}
			return;
		}

		if (sleepDelay > 0 && --sleepDelay == 0) {
			luna.setRestState(LunaEntity.RestState.SLEEP);
		}

		if (overnight && luna.level().isNight()) {
			restTicks = Math.max(restTicks, 20);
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

	@Override
	public void stop() {
		if (luna.getRestState() != LunaEntity.RestState.NONE) {
			luna.setRestState(LunaEntity.RestState.NONE);
		}
		bed = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
