package dev.bluevista.lunamod.block;

import com.mojang.serialization.MapCodec;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What Luna leaves behind. Step in it and you'll know (sneak past to avoid it). Left alone it
 * breaks down after a while and fertilizes the ground under it; picked up, it works like bone meal.
 */
public class DogPoopBlock extends Block {

	public static final MapCodec<DogPoopBlock> CODEC = simpleCodec(DogPoopBlock::new);
	private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 4, 11);
	private static final String STEPPED_IN_KEY = "lunamod:stepped_in_poop";
	private static final ColorParticleOption STINK = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.45f, 0.5f, 0.15f);

	public DogPoopBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (level.isClientSide || !(entity instanceof Player player) || player.isShiftKeyDown() || player.isSpectator()) {
			return;
		}
		// once per visit, not every tick spent standing in it
		long now = level.getGameTime();
		long last = player.getPersistentData().getLong(STEPPED_IN_KEY);
		player.getPersistentData().putLong(STEPPED_IN_KEY, now);
		if (now - last < 20) {
			return;
		}
		level.playSound(null, pos, LunaSounds.SQUISH.get(), SoundSource.BLOCKS, 1.0f, 0.8f + level.random.nextFloat() * 0.3f);
		((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 8, 0.2, 0.05, 0.2, 0.0);
		player.displayClientMessage(Component.translatable("message.lunamod.stepped_in_it"), true);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(3) == 0) {
			level.addParticle(STINK, pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + 0.3, pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		// lasts about ten minutes, then feeds whatever it's sitting on
		if (random.nextInt(8) != 0) {
			return;
		}
		level.removeBlock(pos, false);
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		if (ground.getBlock() instanceof BonemealableBlock fertilizable && fertilizable.isValidBonemealTarget(level, below, ground)) {
			fertilizable.performBonemeal(level, random, below, ground);
			level.levelEvent(1505, below, 15);
		}
	}

}
