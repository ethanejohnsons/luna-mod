package dev.bluevista.lunamod;

import com.mojang.logging.LogUtils;
import dev.bluevista.lunamod.command.LunasplosionCommand;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.registry.LunaEntities;
import dev.bluevista.lunamod.registry.LunaItems;
import dev.bluevista.lunamod.registry.LunaRegistries;
import dev.bluevista.lunamod.world.LunaFindsYou;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import org.slf4j.Logger;

@Mod(LunaMod.MODID)
public class LunaMod {

	public static final String MODID = "lunamod";
	public static final Logger LOGGER = LogUtils.getLogger();

	public LunaMod(IEventBus modBus) {
		LOGGER.info("woof.");
		LunaRegistries.register(modBus);

		modBus.addListener(this::onCreateAttributes);
		modBus.addListener(this::onRegisterSpawnPlacements);
		modBus.addListener(this::onModifyGroupEntries);
		NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
		NeoForge.EVENT_BUS.addListener(LunaFindsYou::onPlayerTick);
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}

	private void onCreateAttributes(EntityAttributeCreationEvent event) {
		event.put(LunaEntities.LUNA.get(), LunaEntity.createAttributes().build());
	}

	private void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
		event.register(LunaEntities.LUNA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
	}

	private void onModifyGroupEntries(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
			event.accept(LunaItems.LUNA_SPAWN_EGG);
		}
	}

	private void onRegisterCommands(RegisterCommandsEvent event) {
		LunasplosionCommand.register(event.getDispatcher());
	}

}
