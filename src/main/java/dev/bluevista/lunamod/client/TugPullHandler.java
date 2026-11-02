package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.goal.TugGoal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The player's half of tug of war. Players move themselves, so the rope's pull on them is applied here
 * on the client: while it's taut, Luna drags you toward her. Walk or sprint backwards to fight it.
 */
public class TugPullHandler {

	private static final double PULL = 0.085;
	private static final double PUPPY_PULL = 0.04;

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.isPaused() || player.isSpectator()) {
			return;
		}
		for (LunaEntity luna : player.level().getEntitiesOfClass(LunaEntity.class, player.getBoundingBox().inflate(10), luna -> luna.getTugPartnerId() == player.getId())) {
			Vec3 toLuna = new Vec3(luna.getX() - player.getX(), 0, luna.getZ() - player.getZ());
			double tension = toLuna.length() - TugGoal.ROPE_LENGTH;
			if (tension > 0) {
				Vec3 pull = toLuna.normalize().scale(Math.min(tension, 1.5) * (luna.isBaby() ? PUPPY_PULL : PULL));
				player.setDeltaMovement(player.getDeltaMovement().add(pull));
			}
		}
	}

}
