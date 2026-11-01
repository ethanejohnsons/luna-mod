package dev.bluevista.lunamod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A two block long dog bed, big enough for Luna to stretch out in. Like a vanilla bed, FACING points
 * from the open FOOT end to the cushioned HEAD end. Lunas nap here, and tamed ones sleep here at night.
 * It's also very bouncy.
 */
public class DogBedBlock extends HorizontalDirectionalBlock {

	public static final MapCodec<DogBedBlock> CODEC = simpleCodec(DogBedBlock::new);
	public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);
	private static final VoxelShape COLLISION = Block.box(0, 0, 0, 16, 3, 16);

	public DogBedBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PART);
	}

	/** Where a Luna should stand to lie in this bed: across the middle, nudged so her body (not her nose) is centred. */
	public static Vec3 restingSpot(BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		BlockPos foot = state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(facing.getOpposite());
		Vec3 middle = Vec3.atBottomCenterOf(foot).add(facing.getStepX() * 0.5, 3 / 16.0, facing.getStepZ() * 0.5);
		return middle.add(facing.getStepX() * 0.12, 0, facing.getStepZ() * 0.12);
	}

	/** Lunas lie facing out of the open end. */
	public static float restingYaw(BlockState state) {
		return state.getValue(FACING).getOpposite().toYRot();
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getHorizontalDirection();
		BlockPos head = context.getClickedPos().relative(facing);
		Level level = context.getLevel();
		if (!level.getBlockState(head).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(head)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide) {
			BlockPos head = pos.relative(state.getValue(FACING));
			level.setBlock(head, state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
			level.blockUpdated(pos, Blocks.AIR);
			state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
		}
	}

	private static Direction towardOtherHalf(BlockState state) {
		Direction facing = state.getValue(FACING);
		return state.getValue(PART) == BedPart.FOOT ? facing : facing.getOpposite();
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (direction == towardOtherHalf(state)) {
			// the HEAD half has the loot table, so breaking either half drops one bed
			return neighborState.is(this) && neighborState.getValue(PART) != state.getValue(PART) ? state : Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creative, breaking the foot shouldn't drop the head
		if (!level.isClientSide && player.isCreative() && state.getValue(PART) == BedPart.FOOT) {
			BlockPos head = pos.relative(towardOtherHalf(state));
			BlockState headState = level.getBlockState(head);
			if (headState.is(this) && headState.getValue(PART) == BedPart.HEAD) {
				level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, head, Block.getId(headState));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return COLLISION;
	}

	@Override
	public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
		super.fallOn(level, state, pos, entity, fallDistance * 0.5f);
	}

	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		if (entity.isSuppressingBounce()) {
			super.updateEntityAfterFallOn(level, entity);
			return;
		}
		Vec3 motion = entity.getDeltaMovement();
		if (motion.y < 0.0) {
			double bounce = entity instanceof LivingEntity ? 1.0 : 0.8;
			entity.setDeltaMovement(motion.x, -motion.y * 0.7 * bounce, motion.z);
		}
	}

}
