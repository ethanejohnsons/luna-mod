package dev.bluevista.lunamod.block;

import com.mojang.serialization.MapCodec;
import dev.bluevista.lunamod.registry.LunaItems;
import dev.bluevista.lunamod.registry.LunaRegistries;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fill it with treats or meat; Luna comes and eats from it when she's hurt or hungry.
 */
public class FoodBowlBlock extends Block {

	public static final MapCodec<FoodBowlBlock> CODEC = simpleCodec(FoodBowlBlock::new);
	public static final int MAX_SERVINGS = 4;
	public static final IntegerProperty SERVINGS = IntegerProperty.create("servings", 0, MAX_SERVINGS);
	private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 4, 13);

	public FoodBowlBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(SERVINGS, 0));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SERVINGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!stack.is(LunaRegistries.LUNA_FOOD)) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		int servings = state.getValue(SERVINGS);
		if (servings >= MAX_SERVINGS) {
			return ItemInteractionResult.CONSUME;
		}
		if (!level.isClientSide) {
			// a treat is a snack, a steak is a meal
			int added = stack.is(LunaItems.DOG_TREAT) ? 1 : 2;
			level.setBlock(pos, state.setValue(SERVINGS, Math.min(MAX_SERVINGS, servings + added)), Block.UPDATE_ALL);
			level.playSound(null, pos, LunaSounds.BOWL_FILL.get(), SoundSource.BLOCKS, 1.0f, 0.9f + level.random.nextFloat() * 0.2f);
			stack.consume(1, player);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	public static boolean hasFood(BlockState state) {
		return state.getBlock() instanceof FoodBowlBlock && state.getValue(SERVINGS) > 0;
	}

	public static void eatServing(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (hasFood(state)) {
			level.setBlock(pos, state.setValue(SERVINGS, state.getValue(SERVINGS) - 1), Block.UPDATE_ALL);
		}
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return state.getValue(SERVINGS) * 15 / MAX_SERVINGS;
	}

}
