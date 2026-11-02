package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * A stray Luna that smelled your food bowl (see LunaFindsYou) heads straight for it instead of wandering
 * off. Once she's close, EatFromBowlGoal takes over.
 */
public class StrayComesHomeGoal extends Goal {

	private static final int GIVE_UP_AFTER = 600;

	private final LunaEntity luna;
	private int ticks;

	public StrayComesHomeGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return luna.getStrayHome() != null && !luna.isBusy();
	}

	@Override
	public boolean canContinueToUse() {
		BlockPos home = luna.getStrayHome();
		return home != null && ticks < GIVE_UP_AFTER && !luna.isBusy() && !home.closerToCenterThan(luna.position(), 2.5);
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void tick() {
		BlockPos home = luna.getStrayHome();
		// re-path now and then, in case something got in the way
		if (ticks++ % 20 == 0 && home != null) {
			luna.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.2);
		}
	}

	@Override
	public void stop() {
		luna.setStrayHome(null);
		luna.getNavigation().stop();
	}

}
