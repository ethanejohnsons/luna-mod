package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Tug of war with a rope toy. Luna backs away, wandering side to side, and drags her partner along
 * (TugPullHandler pulls the player on their side). Pull back hard enough for long enough and she lets
 * go; otherwise she eventually yanks the toy right out of your hand.
 */
public class TugGoal extends Goal {

	/** How far apart they stand with the rope just taut. */
	public static final double ROPE_LENGTH = 2.2;
	private static final int PLAYER_WINS_AFTER = 70;
	private static final int LUNA_WINS_AFTER = 260;

	private final LunaEntity luna;
	private int ticks;
	private int strain;
	private float wander;
	private int yankTicks;

	public TugGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return luna.isTugging();
	}

	@Override
	public void start() {
		ticks = 0;
		strain = 0;
		wander = 0;
		yankTicks = 0;
		luna.getNavigation().stop();
	}

	@Override
	public void tick() {
		Player partner = luna.getTugPartner();
		if (partner == null || !LunaEntity.isHoldingRope(partner) || luna.distanceToSqr(partner) > 8 * 8 || luna.isInWaterOrBubble()) {
			luna.endTug(null);
			return;
		}
		var random = luna.getRandom();
		ticks++;

		Vec3 toPartner = new Vec3(partner.getX() - luna.getX(), 0, partner.getZ() - luna.getZ());
		double dist = toPartner.length();
		Vec3 dir = dist > 1.0e-4 ? toPartner.scale(1 / dist) : Vec3.directionFromRotation(0, luna.getYRot());
		double tension = dist - ROPE_LENGTH;

		// always facing her partner, even while backing away
		float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90;
		luna.setYRot(yaw);
		luna.yBodyRot = yaw;
		luna.yHeadRot = yaw;

		// she drifts off to one side or the other, so you get dragged around rather than in a line
		wander = Mth.clamp(wander + (random.nextFloat() - 0.5f) * 0.25f, -0.9f, 0.9f);
		if (yankTicks > 0) {
			yankTicks--;
		} else if (random.nextInt(50) == 0) {
			yankTicks = 6;
			luna.playSound(LunaSounds.GROWL.get(), 0.7f, 1.2f + random.nextFloat() * 0.2f);
		} else if (random.nextInt(45) == 0) {
			luna.playSound(LunaSounds.GROWL.get(), 0.5f, 1.25f + random.nextFloat() * 0.2f);
		}
		double effort = (luna.isBaby() ? 0.03 : 0.055) * (yankTicks > 0 ? 2.5 : 1.0);
		Vec3 away = dir.reverse().yRot(wander);
		Vec3 push = away.scale(effort);
		if (tension > 0) {
			// a taut rope pulls her back toward whoever's on the other end
			push = push.add(dir.scale(Math.min(tension, 1.2) * 0.1));
		}
		luna.setDeltaMovement(luna.getDeltaMovement().add(push.x, 0, push.z));
		if (luna.horizontalCollision && luna.onGround()) {
			luna.getJumpControl().jump();
		}

		// pulling back hard wins; slacking off lets her build up a lead again
		strain = tension > 0.8 ? strain + 1 : Math.max(0, strain - 1);
		if (strain >= PLAYER_WINS_AFTER) {
			luna.endTug(false);
		} else if (ticks >= LUNA_WINS_AFTER) {
			luna.endTug(true);
		}
	}

	@Override
	public void stop() {
		if (luna.isTugging()) {
			luna.endTug(null);
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

}
