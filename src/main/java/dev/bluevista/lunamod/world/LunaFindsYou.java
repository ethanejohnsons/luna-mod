package dev.bluevista.lunamod.world;

import dev.bluevista.lunamod.block.DogBedBlock;
import dev.bluevista.lunamod.block.FoodBowlBlock;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.registry.LunaEntities;
import dev.bluevista.lunamod.registry.LunaRegistries;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Optional;

/**
 * Lunas don't spawn naturally; one has to find you. Set out a dog bed and a food bowl with food in it
 * near each other, and before long a stray Luna smells the food and comes trotting over from somewhere
 * nearby. At most one stray per player per day, and none while a Luna is already around the bowl.
 * Toggle with /gamerule lunaFindsYou.
 */
public class LunaFindsYou {

	private static final int SEARCH_RADIUS = 16;
	private static final int BED_RADIUS = 8;
	private static final long COOLDOWN = 24000;

	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
			return;
		}
		ServerLevel level = player.serverLevel();
		long now = level.getGameTime();
		long last = player.getData(LunaRegistries.LAST_STRAY_LUNA);
		if (!level.getGameRules().getBoolean(LunaRegistries.RULE_LUNA_FINDS_YOU)
			|| level.dimension() != Level.OVERWORLD
			|| player.isSpectator()
			|| (last != 0 && now - last < COOLDOWN)
			// about half a minute after the home is ready, on average
			|| player.getRandom().nextInt(6) != 0) {
			return;
		}

		Optional<BlockPos> bowl = BlockPos.findClosestMatch(player.blockPosition(), SEARCH_RADIUS, 6, pos -> FoodBowlBlock.hasFood(level.getBlockState(pos)));
		if (bowl.isEmpty()
			|| BlockPos.findClosestMatch(bowl.get(), BED_RADIUS, 3, pos -> level.getBlockState(pos).getBlock() instanceof DogBedBlock).isEmpty()
			|| !level.getEntitiesOfClass(LunaEntity.class, new AABB(bowl.get()).inflate(32)).isEmpty()) {
			return;
		}

		BlockPos home = bowl.get();
		for (int attempt = 0; attempt < 10; attempt++) {
			float angle = player.getRandom().nextFloat() * Mth.TWO_PI;
			// within her pathfinding range, so she can find her way to the bowl
			int distance = 12 + player.getRandom().nextInt(4);
			int x = Mth.floor(home.getX() + Mth.cos(angle) * distance);
			int z = Mth.floor(home.getZ() + Mth.sin(angle) * distance);
			if (!level.hasChunkAt(new BlockPos(x, home.getY(), z))) {
				continue;
			}
			BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (!level.getFluidState(pos.below()).isEmpty() || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
				continue;
			}

			var luna = LunaEntities.LUNA.get().spawn(level, pos, MobSpawnType.EVENT);
			if (luna != null) {
				luna.setStrayHome(home);
				level.playSound(null, pos, LunaSounds.WOOF.get(), SoundSource.NEUTRAL, 3.0f, 1.0f);
				player.displayClientMessage(Component.translatable("message.lunamod.found_you"), false);
				player.setData(LunaRegistries.LAST_STRAY_LUNA, now);
				return;
			}
		}
	}

}
