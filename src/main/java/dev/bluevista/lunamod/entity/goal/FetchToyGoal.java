package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.LunaPersonality;
import dev.bluevista.lunamod.item.DogToyItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Chases down toys that a player threw and brings them back. Tamed Lunas always play; wild ones
 * only if they're playful (and it earns their trust).
 */
public class FetchToyGoal extends Goal {

	private static final int TIMEOUT = 400;

	private final LunaEntity luna;
	@Nullable
	private ItemEntity toy;
	@Nullable
	private Player returnTo;
	private int ticks;
	private int searchCooldown;

	public FetchToyGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (luna.isOrderedToSit() || luna.isBusy() || luna.getRestState() != LunaEntity.RestState.NONE) {
			return false;
		}
		if (!luna.isTame() && luna.getPersonality() != LunaPersonality.PLAYFUL) {
			return false;
		}
		if (--searchCooldown > 0) {
			return false;
		}
		searchCooldown = 10;

		if (!luna.getMainHandItem().isEmpty()) {
			// already carrying something: now and then, bring it to her owner
			LivingEntity owner = luna.getOwner();
			if (owner instanceof Player player && luna.distanceToSqr(player) < 24 * 24 && luna.getRandom().nextInt(20) == 0) {
				returnTo = player;
				return true;
			}
			return false;
		}

		toy = luna.level().getEntitiesOfClass(ItemEntity.class, luna.getBoundingBox().inflate(16), FetchToyGoal::isThrownToy)
			.stream()
			.min(Comparator.comparingDouble(luna::distanceToSqr))
			.orElse(null);
		return toy != null;
	}

	/** Toys a player threw or dropped. The ones Luna drops herself have no thrower, so she leaves those for you. */
	private static boolean isThrownToy(ItemEntity item) {
		return item.isAlive() && item.getItem().getItem() instanceof DogToyItem && item.getOwner() instanceof Player;
	}

	@Override
	public boolean canContinueToUse() {
		if (ticks > TIMEOUT) {
			return false;
		}
		if (toy != null) {
			return toy.isAlive();
		}
		return returnTo != null && returnTo.isAlive() && !luna.getMainHandItem().isEmpty();
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void tick() {
		ticks++;
		if (toy != null) {
			luna.getLookControl().setLookAt(toy, 30, 30);
			if (ticks % 8 == 1) {
				luna.getNavigation().moveTo(toy, 1.6);
			}
			if (luna.distanceToSqr(toy) < 2.0) {
				pickUp(toy);
			}
		} else if (returnTo != null) {
			luna.getLookControl().setLookAt(returnTo, 30, 30);
			if (ticks % 10 == 1) {
				luna.getNavigation().moveTo(returnTo, 1.4);
			}
			if (luna.distanceToSqr(returnTo) < 2.5 * 2.5) {
				Player player = returnTo;
				returnTo = null;
				luna.getNavigation().stop();
				luna.deliverToy(player);
			}
		}
	}

	private void pickUp(ItemEntity item) {
		luna.setItemInHand(InteractionHand.MAIN_HAND, item.getItem().copy());
		luna.playSound(SoundEvents.ITEM_PICKUP, 0.4f, 1.2f);
		Player thrower = item.getOwner() instanceof Player p && p.isAlive() && luna.distanceToSqr(p) < 48 * 48 ? p : null;
		item.discard();
		toy = null;
		ticks = 0;
		returnTo = thrower != null ? thrower : (luna.getOwner() instanceof Player owner ? owner : null);
	}

	@Override
	public void stop() {
		toy = null;
		returnTo = null;
		luna.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
