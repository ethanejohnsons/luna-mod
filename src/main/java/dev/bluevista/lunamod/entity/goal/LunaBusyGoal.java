package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Keeps Luna in place while she's in the middle of an action (digging, flopping over, howling...).
 */
public class LunaBusyGoal extends Goal {

	private final LunaEntity luna;

	public LunaBusyGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return luna.isBusy();
	}

	@Override
	public void start() {
		luna.getNavigation().stop();
	}

}
