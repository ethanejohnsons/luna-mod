package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Sprints in loops around wherever the zoomies struck, then pants for a while.
 */
public class ZoomiesGoal extends Goal {

	private static final double SPEED = 1.8;

	private final LunaEntity luna;
	private Vec3 center = Vec3.ZERO;
	private int repath;

	public ZoomiesGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return luna.getZoomiesTicks() > 0 && luna.onGround() && !luna.isInSittingPose() && !luna.isBusy();
	}

	@Override
	public boolean canContinueToUse() {
		return luna.getZoomiesTicks() > 0 && !luna.isInWaterOrBubble() && !luna.isInSittingPose();
	}

	@Override
	public void start() {
		center = luna.position();
		repath = 0;
	}

	@Override
	public void tick() {
		luna.tickZoomies();
		if (--repath <= 0 || luna.getNavigation().isDone()) {
			repath = 15;
			float angle = luna.getRandom().nextFloat() * Mth.TWO_PI;
			double radius = 3 + luna.getRandom().nextDouble() * 4;
			luna.getNavigation().moveTo(center.x + Mth.cos(angle) * radius, center.y, center.z + Mth.sin(angle) * radius, SPEED);
		}
	}

	@Override
	public void stop() {
		luna.endZoomies();
		luna.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
