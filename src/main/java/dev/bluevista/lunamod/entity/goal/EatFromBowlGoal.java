package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.block.FoodBowlBlock;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * When she's hurt or hungry, Luna walks to a nearby food bowl and has a meal.
 */
public class EatFromBowlGoal extends Goal {

	private static final int TIMEOUT = 300;

	private final LunaEntity luna;
	@Nullable
	private BlockPos bowl;
	private int ticks;
	private boolean done;

	public EatFromBowlGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (luna.isBusy() || luna.isOrderedToSit() || luna.getRestState() != LunaEntity.RestState.NONE) {
			return false;
		}
		if (luna.getHealth() >= luna.getMaxHealth() && !luna.isHungry()) {
			return false;
		}
		if (luna.getRandom().nextInt(reducedTickDelay(60)) != 0) {
			return false;
		}
		bowl = BlockPos.findClosestMatch(luna.blockPosition(), 12, 3, pos -> FoodBowlBlock.hasFood(luna.level().getBlockState(pos))).orElse(null);
		return bowl != null;
	}

	@Override
	public boolean canContinueToUse() {
		return !done && ticks < TIMEOUT && bowl != null && FoodBowlBlock.hasFood(luna.level().getBlockState(bowl));
	}

	@Override
	public void start() {
		ticks = 0;
		done = false;
	}

	@Override
	public void tick() {
		// every-tick goals also tick between canContinueToUse checks
		if (done) {
			return;
		}
		ticks++;
		var center = bowl.getCenter();
		luna.getLookControl().setLookAt(center.x, center.y - 0.3, center.z);
		double dx = luna.getX() - center.x;
		double dz = luna.getZ() - center.z;
		if (dx * dx + dz * dz < 1.3 * 1.3 && Math.abs(luna.getY() - bowl.getY()) < 1.5) {
			done = true;
			luna.startEating(bowl);
		} else if (ticks % 20 == 1) {
			luna.getNavigation().moveTo(center.x, bowl.getY(), center.z, 1.1);
		}
	}

	@Override
	public void stop() {
		bowl = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
