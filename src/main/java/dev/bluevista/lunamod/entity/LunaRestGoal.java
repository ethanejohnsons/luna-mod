package dev.bluevista.lunamod.entity;

import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Luna occasionally sits, lies down, or dozes off. After lying down she stretches before moving on.
 */
public class LunaRestGoal extends Goal {

	private static final int STRETCH_TICKS = 48;

	private final LunaEntity luna;
	private int restTicks;
	private int sleepDelay;
	private int stretchTicks;

	public LunaRestGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return luna.getRandom().nextInt(reducedTickDelay(500)) == 0 && canRestHere() && luna.getNavigation().isDone();
	}

	@Override
	public boolean canContinueToUse() {
		return (restTicks > 0 || stretchTicks > 0) && canRestHere();
	}

	private boolean canRestHere() {
		return luna.onGround() && !luna.isInWaterOrBubble() && luna.hurtTime == 0 && !luna.isShaking();
	}

	@Override
	public void start() {
		var random = luna.getRandom();
		luna.getNavigation().stop();
		stretchTicks = 0;
		if (random.nextFloat() < 0.45f) {
			luna.setRestState(LunaEntity.RestState.SIT);
			restTicks = 160 + random.nextInt(240);
			sleepDelay = -1;
		} else {
			luna.setRestState(LunaEntity.RestState.LIE);
			restTicks = 400 + random.nextInt(800);
			sleepDelay = random.nextBoolean() ? 120 + random.nextInt(180) : -1;
		}
	}

	@Override
	public void tick() {
		if (stretchTicks > 0) {
			stretchTicks--;
			return;
		}

		if (sleepDelay > 0 && --sleepDelay == 0) {
			luna.setRestState(LunaEntity.RestState.SLEEP);
		}

		if (--restTicks <= 0) {
			boolean wasLying = luna.getRestState() != LunaEntity.RestState.SIT;
			luna.setRestState(LunaEntity.RestState.NONE);
			if (wasLying) {
				luna.triggerAnim(LunaEntity.ACTION_CONTROLLER, "stretch");
				stretchTicks = STRETCH_TICKS;
			}
		}
	}

	@Override
	public void stop() {
		luna.setRestState(LunaEntity.RestState.NONE);
		restTicks = 0;
		stretchTicks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
