package dev.bluevista.lunamod.registry;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.block.DogBedBlock;
import dev.bluevista.lunamod.block.DogPoopBlock;
import dev.bluevista.lunamod.block.FoodBowlBlock;
import dev.bluevista.lunamod.block.PoopSmearBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class LunaBlocks {

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LunaMod.MODID);

	public static final DeferredBlock<FoodBowlBlock> FOOD_BOWL = BLOCKS.register("food_bowl", () -> new FoodBowlBlock(BlockBehaviour.Properties.of()
		.mapColor(MapColor.METAL)
		.strength(0.8f)
		.sound(SoundType.LANTERN)
		.noOcclusion()));

	public static final DeferredBlock<DogBedBlock> DOG_BED = BLOCKS.register("dog_bed", () -> new DogBedBlock(BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_RED)
		.strength(0.4f)
		.sound(SoundType.WOOL)
		.noOcclusion()
		.ignitedByLava()));

	public static final DeferredBlock<DogPoopBlock> DOG_POOP = BLOCKS.register("dog_poop", () -> new DogPoopBlock(BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BROWN)
		.instabreak()
		.noCollission()
		.noOcclusion()
		.randomTicks()
		.sound(SoundType.HONEY_BLOCK)
		.pushReaction(PushReaction.DESTROY)));


	public static final DeferredBlock<PoopSmearBlock> POOP_SMEAR = BLOCKS.register("poop_smear", () -> new PoopSmearBlock(BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BROWN)
		.replaceable()
		.instabreak()
		.noCollission()
		.noOcclusion()
		.noLootTable()
		.randomTicks()
		.sound(SoundType.HONEY_BLOCK)
		.pushReaction(PushReaction.DESTROY)));

}
