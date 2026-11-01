package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.LunaPersonality;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Foodie Lunas will absolutely eat that steak you dropped.
 */
public class SnackGoal extends Goal {

	private final LunaEntity luna;
	@Nullable
	private ItemEntity snack;
	private int ticks;

	public SnackGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (luna.getPersonality() != LunaPersonality.FOODIE || luna.isBusy() || luna.isOrderedToSit()
			|| luna.getRestState() != LunaEntity.RestState.NONE || luna.getRandom().nextInt(10) != 0) {
			return false;
		}
		snack = luna.level().getEntitiesOfClass(ItemEntity.class, luna.getBoundingBox().inflate(8), item -> item.isAlive() && luna.isFood(item.getItem()))
			.stream()
			.min(Comparator.comparingDouble(luna::distanceToSqr))
			.orElse(null);
		return snack != null;
	}

	@Override
	public boolean canContinueToUse() {
		return snack != null && snack.isAlive() && ticks < 200;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void tick() {
		// every-tick goals also tick between canContinueToUse checks
		if (snack == null) {
			return;
		}
		ticks++;
		luna.getLookControl().setLookAt(snack, 30, 30);
		if (ticks % 10 == 1) {
			luna.getNavigation().moveTo(snack, 1.3);
		}
		if (luna.distanceToSqr(snack) < 2.0) {
			luna.eatFromGround(snack);
			snack = null;
		}
	}

	@Override
	public void stop() {
		snack = null;
		luna.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
