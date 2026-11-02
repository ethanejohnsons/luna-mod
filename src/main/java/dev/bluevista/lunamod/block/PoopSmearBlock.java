package dev.bluevista.lunamod.block;

import com.mojang.serialization.MapCodec;
import dev.bluevista.lunamod.block.entity.PoopSmearBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Dog poop smeared onto the sides of the blocks around this one, in whatever shape it was painted
 * (see DogPoopItem). The shape lives in PoopSmearBlockEntity. Rain or water washes it off, and it comes
 * away with whatever it was smeared on.
 */
public class PoopSmearBlock extends BaseEntityBlock {

	public static final MapCodec<PoopSmearBlock> CODEC = simpleCodec(PoopSmearBlock::new);
	private static final ColorParticleOption STINK = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.45f, 0.5f, 0.15f);
	/** A thin plate against each smeared side, indexed by a bitmask of the smeared sides, so you can aim at it to wipe it off. */
	private static final VoxelShape[] SHAPES = new VoxelShape[64];

	static {
		VoxelShape[] plates = {
			Block.box(0, 0, 0, 16, 0.5, 16), Block.box(0, 15.5, 0, 16, 16, 16),
			Block.box(0, 0, 0, 16, 16, 0.5), Block.box(0, 0, 15.5, 16, 16, 16),
			Block.box(0, 0, 0, 0.5, 16, 16), Block.box(15.5, 0, 0, 16, 16, 16),
		};
		for (int bits = 0; bits < 64; bits++) {
			VoxelShape shape = Shapes.empty();
			for (Direction side : Direction.values()) {
				if ((bits & (1 << side.get3DDataValue())) != 0) {
					shape = Shapes.or(shape, plates[side.get3DDataValue()]);
				}
			}
			SHAPES[bits] = shape;
		}
	}

	public PoopSmearBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	@Nullable
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PoopSmearBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	/** Whether poop sticks to this face of the block at pos. */
	public static boolean canSmearOn(BlockGetter level, BlockPos pos, Direction face) {
		return level.getBlockState(pos).isFaceSturdy(level, pos, face);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (!(level.getBlockEntity(pos) instanceof PoopSmearBlockEntity smear)) {
			return Shapes.empty();
		}
		int bits = 0;
		for (Direction side : Direction.values()) {
			if (smear.hasPaint(side)) {
				bits |= 1 << side.get3DDataValue();
			}
		}
		return SHAPES[bits];
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof PoopSmearBlockEntity smear) || !smear.hasPaint(direction)) {
			return state;
		}
		// it comes off with whatever it was smeared on
		if (!canSmearOn(level, neighborPos, direction.getOpposite())) {
			smear.clear(direction);
			if (smear.isEmpty()) {
				return Blocks.AIR.defaultBlockState();
			}
			smear.sync();
		}
		return state;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(10) == 0) {
			level.addParticle(STINK, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.isRainingAt(pos) || level.isRainingAt(pos.above()) || touchesWater(level, pos)) {
			level.removeBlock(pos, false);
		}
	}

	private static boolean touchesWater(Level level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			FluidState fluid = level.getFluidState(pos.relative(direction));
			if (!fluid.isEmpty() && fluid.is(net.minecraft.tags.FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

}
