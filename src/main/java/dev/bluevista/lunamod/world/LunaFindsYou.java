package dev.bluevista.lunamod.world;

import dev.bluevista.lunamod.registry.LunaEntities;
import dev.bluevista.lunamod.registry.LunaRegistries;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Every player gets found by a Luna once: a few minutes into playing, outdoors in the daytime,
 * a wild Luna comes trotting over from somewhere nearby. Toggle with /gamerule lunaFindsYou.
 */
public class LunaFindsYou {

	private static final int MIN_PLAY_TICKS = 20 * 60 * 3;

	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
			return;
		}
		ServerLevel level = player.serverLevel();
		if (player.getData(LunaRegistries.FOUND_BY_LUNA)
			|| !level.getGameRules().getBoolean(LunaRegistries.RULE_LUNA_FINDS_YOU)
			|| level.dimension() != Level.OVERWORLD
			|| !level.isDay()
			|| player.isSpectator()
			|| player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) < MIN_PLAY_TICKS
			|| !level.canSeeSky(player.blockPosition())) {
			return;
		}

		for (int attempt = 0; attempt < 10; attempt++) {
			float angle = player.getRandom().nextFloat() * Mth.TWO_PI;
			int distance = 16 + player.getRandom().nextInt(8);
			int x = Mth.floor(player.getX() + Mth.cos(angle) * distance);
			int z = Mth.floor(player.getZ() + Mth.sin(angle) * distance);
			BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (!level.getFluidState(pos.below()).isEmpty() || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
				continue;
			}

			var luna = LunaEntities.LUNA.get().spawn(level, pos, MobSpawnType.EVENT);
			if (luna != null) {
				luna.getNavigation().moveTo(player, 1.3);
				level.playSound(null, pos, LunaSounds.WOOF.get(), SoundSource.NEUTRAL, 3.0f, 1.0f);
				player.displayClientMessage(Component.translatable("message.lunamod.found_you"), false);
				player.setData(LunaRegistries.FOUND_BY_LUNA, true);
				return;
			}
		}
	}

}
