package dev.bluevista.lunamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import static net.minecraft.commands.Commands.*;

@Mod(LunaMod.MODID)
public class LunaMod {

	public static final String MODID = "lunamod";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
	public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);

	public static final DeferredHolder<EntityType<?>, EntityType<LunaEntity>> LUNA = ENTITY_TYPES.register("luna", () -> EntityType.Builder
		.of(LunaEntity::new, MobCategory.CREATURE)
		.clientTrackingRange(10)
		.sized(0.9F, 0.9F)
		.build("luna"));

	public static final DeferredItem<Item> LUNA_SPAWN_EGG = ITEMS.register("luna_spawn_egg", () ->
		new DeferredSpawnEggItem(LUNA, FastColor.ARGB32.color(255, 210, 209, 183), FastColor.ARGB32.color(255, 80, 64, 50), new Item.Properties())
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_WOOF_SOUND_EVENT = registerSound("woof");
	public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_HURT_SOUND_EVENT = registerSound("hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_DEATH_SOUND_EVENT = registerSound("death");

	public LunaMod(IEventBus modBus) {
		LOGGER.info("woof.");
		ENTITY_TYPES.register(modBus);
		ITEMS.register(modBus);
		SOUND_EVENTS.register(modBus);

		modBus.addListener(this::onCreateAttributes);
		modBus.addListener(this::onModifyGroupEntries);
		NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}

	private static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
		return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
	}

	private void onCreateAttributes(EntityAttributeCreationEvent event) {
		event.put(LUNA.get(), LunaEntity.createAttributes().build());
	}

	private void onModifyGroupEntries(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
			event.accept(LUNA_SPAWN_EGG);
		}
	}

	private void onRegisterCommands(RegisterCommandsEvent event) {
		event.getDispatcher().register(literal("lunasplosion")
			.then(argument("amount", IntegerArgumentType.integer(1))
			.executes(ctx -> {
				int amount = IntegerArgumentType.getInteger(ctx, "amount");
				var pos = ctx.getSource().getPosition();
				var level = ctx.getSource().getLevel();
				for (int i = 0; i < amount; i++) {
					var luna = LUNA.get().create(level);

					// minimal amount of spacing
					luna.setPos(
						pos.x + (level.random.nextDouble() - 0.5) * amount * 0.02,
						pos.y,
						pos.z + (level.random.nextDouble() - 0.5) * amount * 0.02
					);
					level.addFreshEntity(luna);
				}
				return 1;
			}))
		);
	}

}
