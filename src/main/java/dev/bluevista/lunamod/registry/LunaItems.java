package dev.bluevista.lunamod.registry;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.item.DescribedBlockItem;
import dev.bluevista.lunamod.item.DogPoopItem;
import dev.bluevista.lunamod.item.DogToyItem;
import net.minecraft.util.FastColor;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class LunaItems {

	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LunaMod.MODID);

	public static final DeferredItem<Item> LUNA_SPAWN_EGG = ITEMS.register("luna_spawn_egg", () ->
		new DeferredSpawnEggItem(LunaEntities.LUNA, FastColor.ARGB32.color(255, 66, 42, 26), FastColor.ARGB32.color(255, 122, 86, 56), new Item.Properties())
	);

	// edible by players too, if they insist
	public static final DeferredItem<Item> DOG_TREAT = ITEMS.registerSimpleItem("dog_treat", new Item.Properties()
		.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).build()));

	public static final DeferredItem<DogToyItem> TENNIS_BALL = ITEMS.register("tennis_ball", () ->
		new DogToyItem(1.25f, LunaSounds.SQUEAK, new Item.Properties().stacksTo(16)));
	public static final DeferredItem<DogToyItem> SQUEAKY_BONE = ITEMS.register("squeaky_bone", () ->
		new DogToyItem(0.9f, LunaSounds.SQUEAK, new Item.Properties().stacksTo(16)));
	public static final DeferredItem<DogToyItem> ROPE_TOY = ITEMS.register("rope_toy", () ->
		new DogToyItem(0.8f, null, new Item.Properties().stacksTo(16)));
	public static final DeferredItem<DogToyItem> RUBBER_CHICKEN = ITEMS.register("rubber_chicken", () ->
		new DogToyItem(0.95f, LunaSounds.HONK, new Item.Properties().stacksTo(16)));

	public static final DeferredItem<BlockItem> FOOD_BOWL = ITEMS.register("food_bowl", () ->
		new DescribedBlockItem(LunaBlocks.FOOD_BOWL.get(), new Item.Properties()));
	public static final DeferredItem<BlockItem> DOG_BED = ITEMS.register("dog_bed", () ->
		new DescribedBlockItem(LunaBlocks.DOG_BED.get(), new Item.Properties()));
	public static final DeferredItem<DogPoopItem> DOG_POOP = ITEMS.register("dog_poop", () ->
		new DogPoopItem(LunaBlocks.DOG_POOP.get(), new Item.Properties()));

	// a 1 in 10 drop when a grown Luna dies
	public static final DeferredItem<Item> LUNA_SKULL = ITEMS.registerSimpleItem("luna_skull", new Item.Properties()
		.rarity(Rarity.UNCOMMON));

}
