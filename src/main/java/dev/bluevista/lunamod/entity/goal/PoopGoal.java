package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaAction;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.registry.LunaRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * When nature calls, Luna looks for a nice patch of grass or dirt nearby (dogs have standards),
 * walks over, and does her business there. If there's nowhere suitable she goes where she stands.
 */
public class PoopGoal extends Goal {

	private static final int SEARCH_RADIUS = 8;
	private static final int TIMEOUT = 200;

	private final LunaEntity luna;
	@Nullable
	private BlockPos spot;
	private int ticks;

	public PoopGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return luna.needsToPoop()
			&& luna.level().getGameRules().getBoolean(LunaRegistries.RULE_LUNA_POOPS)
			&& luna.canStartAction()
			&& !luna.isOrderedToSit()
			&& !luna.isLeashed();
	}

	@Override
	public boolean canContinueToUse() {
		return spot != null && ticks < TIMEOUT && !luna.isBusy() && !luna.isOrderedToSit();
	}

	@Override
	public void start() {
		ticks = 0;
		spot = BlockPos.findClosestMatch(luna.blockPosition(), SEARCH_RADIUS, 2, this::isNiceSpot).orElse(null);
		if (spot == null) {
			luna.startAction(LunaAction.POOP);
		} else {
			luna.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
		}
	}

	private boolean isNiceSpot(BlockPos pos) {
		return luna.level().isEmptyBlock(pos) && luna.level().getBlockState(pos.below()).is(BlockTags.DIRT);
	}

	@Override
	public void tick() {
		// every-tick goals also tick between canContinueToUse checks
		if (spot == null) {
			return;
		}
		ticks++;
		boolean arrived = luna.blockPosition().equals(spot) || luna.position().distanceToSqr(spot.getBottomCenter()) < 0.6 * 0.6;
		if (arrived || ticks >= TIMEOUT - 1) {
			spot = null;
			if (luna.canStartAction()) {
				luna.startAction(LunaAction.POOP);
			}
		} else if (luna.getNavigation().isDone()) {
			luna.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
		}
	}

	@Override
	public void stop() {
		spot = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
