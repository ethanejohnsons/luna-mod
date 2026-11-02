package dev.bluevista.lunamod.registry;

import com.mojang.serialization.Codec;
import dev.bluevista.lunamod.LunaMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * The small registrations: creative tab, tags, player data and game rules.
 */
public class LunaRegistries {

	public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LunaMod.MODID);
	public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LunaMod.MODID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("lunamod", () -> CreativeModeTab.builder()
		.title(Component.translatable("itemGroup.lunamod"))
		.icon(() -> new ItemStack(LunaItems.TENNIS_BALL.get()))
		.displayItems((params, output) -> LunaItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
		.build());

	/** Game time a stray Luna last came to this player's dog bed and bowl, or 0 if none has yet. */
	public static final Supplier<AttachmentType<Long>> LAST_STRAY_LUNA = ATTACHMENT_TYPES.register("last_stray_luna", () -> AttachmentType
		.builder(() -> 0L)
		.serialize(Codec.LONG)
		.copyOnDeath()
		.build());

	/** Meat, treats, and anything else Luna will eat. */
	public static final TagKey<Item> LUNA_FOOD = TagKey.create(Registries.ITEM, LunaMod.id("luna_food"));

	public static final GameRules.Key<GameRules.BooleanValue> RULE_LUNA_FINDS_YOU =
		GameRules.register("lunaFindsYou", GameRules.Category.SPAWNING, GameRules.BooleanValue.create(true));

	public static final GameRules.Key<GameRules.BooleanValue> RULE_LUNA_POOPS =
		GameRules.register("lunaPoops", GameRules.Category.MOBS, GameRules.BooleanValue.create(true));

	public static void register(IEventBus modBus) {
		LunaBlocks.BLOCKS.register(modBus);
		LunaBlockEntities.BLOCK_ENTITY_TYPES.register(modBus);
		LunaItems.ITEMS.register(modBus);
		LunaEntities.ENTITY_TYPES.register(modBus);
		LunaSounds.SOUND_EVENTS.register(modBus);
		CREATIVE_TABS.register(modBus);
		ATTACHMENT_TYPES.register(modBus);
	}

}
