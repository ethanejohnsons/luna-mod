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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A cushioned 2x2 bolster bed, big enough for Luna to stretch out in. Like a vanilla bed, FACING points from the
 * FOOT end to the HEAD end; RIGHT marks the half to the right of someone facing that way.
 * Lunas nap here, and tamed ones sleep here at night. It's also very bouncy.
 */
public class DogBedBlock extends HorizontalDirectionalBlock {

	public static final MapCodec<DogBedBlock> CODEC = simpleCodec(DogBedBlock::new);
	public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7.0625, 16);
	// Keep in sync with the cushion top in tools/modelgen/gen_dog_bed.py.
	private static final double CUSHION_HEIGHT = 3.5;
	private static final VoxelShape COLLISION = Block.box(0, 0, 0, 16, CUSHION_HEIGHT, 16);

	public DogBedBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT).setValue(RIGHT, false));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PART, RIGHT);
	}

	/** The left foot quarter, where the bed was placed from. */
	private static BlockPos corner(BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		BlockPos foot = state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(facing.getOpposite());
		return state.getValue(RIGHT) ? foot.relative(facing.getCounterClockWise()) : foot;
	}

	/** Where a Luna should stand to lie in this bed: the middle, nudged so her body (not her nose) is centred. */
	public static Vec3 restingSpot(BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		Direction right = facing.getClockWise();
		Vec3 middle = Vec3.atBottomCenterOf(corner(pos, state)).add(
			(facing.getStepX() + right.getStepX()) * 0.5, CUSHION_HEIGHT / 16.0, (facing.getStepZ() + right.getStepZ()) * 0.5);
		return middle.add(facing.getStepX() * 0.12, 0, facing.getStepZ() * 0.12);
	}

	/** Lunas lie facing the FOOT end, toward whoever placed the bed. */
	public static float restingYaw(BlockState state) {
		return state.getValue(FACING).getOpposite().toYRot();
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getHorizontalDirection();
		BlockPos foot = context.getClickedPos();
		Level level = context.getLevel();
		for (BlockPos other : List.of(foot.relative(facing), foot.relative(facing.getClockWise()), foot.relative(facing).relative(facing.getClockWise()))) {
			if (!level.getBlockState(other).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(other)) {
				return null;
			}
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide) {
			Direction facing = state.getValue(FACING);
			Direction right = facing.getClockWise();
			level.setBlock(pos.relative(facing), state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
			level.setBlock(pos.relative(right), state.setValue(RIGHT, true), Block.UPDATE_ALL);
			level.setBlock(pos.relative(facing).relative(right), state.setValue(PART, BedPart.HEAD).setValue(RIGHT, true), Block.UPDATE_ALL);
			level.blockUpdated(pos, Blocks.AIR);
			state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
		}
	}

	private static Direction towardOtherEnd(BlockState state) {
		Direction facing = state.getValue(FACING);
		return state.getValue(PART) == BedPart.FOOT ? facing : facing.getOpposite();
	}

	private static Direction towardOtherSide(BlockState state) {
		Direction facing = state.getValue(FACING);
		return state.getValue(RIGHT) ? facing.getCounterClockWise() : facing.getClockWise();
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		// Losing any quarter takes the whole bed with it. Only the left HEAD quarter has a loot table,
		// so breaking any of them drops one bed
		boolean otherEnd = direction == towardOtherEnd(state);
		boolean otherSide = direction == towardOtherSide(state);
		if (otherEnd || otherSide) {
			boolean partner = neighborState.is(this)
				&& neighborState.getValue(FACING) == state.getValue(FACING)
				&& (neighborState.getValue(PART) != state.getValue(PART)) == otherEnd
				&& (neighborState.getValue(RIGHT) != state.getValue(RIGHT)) == otherSide;
			return partner ? state : Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creative, breaking another quarter shouldn't let the left head quarter drop the bed
		if (!level.isClientSide && player.isCreative() && !(state.getValue(PART) == BedPart.HEAD && !state.getValue(RIGHT))) {
			BlockPos head = corner(pos, state).relative(state.getValue(FACING));
			BlockState headState = level.getBlockState(head);
			if (headState.is(this) && headState.getValue(PART) == BedPart.HEAD && !headState.getValue(RIGHT)) {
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
