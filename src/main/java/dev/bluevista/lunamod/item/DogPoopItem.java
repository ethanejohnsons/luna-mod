package dev.bluevista.lunamod.item;

import dev.bluevista.lunamod.block.PoopSmearBlock;
import dev.bluevista.lunamod.block.entity.PoopSmearBlockEntity;
import dev.bluevista.lunamod.registry.LunaBlocks;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hold use and drag across floors, walls and ceilings to smear it on them in whatever shape you like,
 * pixel by pixel (the smear is a PoopSmearBlock). Each poop is good for a few strokes. Sneak to set the
 * pile back down instead.
 */
public class DogPoopItem extends DescribedBlockItem {

	/** How many pixels of smear one poop covers. */
	private static final int PIXELS_PER_POOP = 512;
	private static final double BRUSH_RADIUS = 1.6;

	/** Each player's stroke so far, so a fast drag draws a line rather than dots. Server side only. */
	private static final Map<UUID, Stroke> STROKES = new HashMap<>();

	public DogPoopItem(Block pile, Properties properties) {
		super(pile, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() != null && context.getPlayer().isSecondaryUseActive()) {
			return super.useOn(context);
		}
		// falls through to use(), which starts the smearing
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BRUSH;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
		if (level.isClientSide() || !(entity instanceof Player player)) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
		// smears have no collision, so the ray goes through them to the block they're on
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Stroke stroke = STROKES.computeIfAbsent(player.getUUID(), id -> new Stroke());
		long now = level.getGameTime();
		boolean continuing = now - stroke.lastTick <= 2;
		stroke.lastTick = now;
		if (hit.getType() != HitResult.Type.BLOCK) {
			stroke.side = null;
			return;
		}

		Direction side = hit.getDirection().getOpposite();
		BlockPos smearPos = hit.getBlockPos().relative(hit.getDirection());
		int layer = smearPos.get(side.getAxis());
		double u = planeU(side, hit.getLocation()) * 16;
		double v = planeV(side, hit.getLocation()) * 16;

		Painter painter = new Painter(level, player, stack, stroke, side, layer);
		if (continuing && stroke.side == side && stroke.layer == layer) {
			// fill in from where the brush was last tick
			double du = u - stroke.u;
			double dv = v - stroke.v;
			int steps = Math.min(64, Mth.ceil(Math.sqrt(du * du + dv * dv) * 2));
			for (int i = 1; i <= steps; i++) {
				painter.dab(stroke.u + du * i / steps, stroke.v + dv * i / steps);
			}
		} else {
			painter.dab(u, v);
		}
		painter.finish();
		stroke.side = side;
		stroke.layer = layer;
		stroke.u = u;
		stroke.v = v;
	}

	/** Position across the plane a side lies in, in blocks. Matches the u of PoopSmearRenderer. */
	private static double planeU(Direction side, Vec3 pos) {
		return side.getAxis() == Direction.Axis.X ? pos.z : pos.x;
	}

	/** Position down the plane, in blocks: z for floors and ceilings, downwards for walls. */
	private static double planeV(Direction side, Vec3 pos) {
		return side.getAxis() == Direction.Axis.Y ? pos.z : -pos.y;
	}

	private static class Stroke {
		long lastTick = Long.MIN_VALUE;
		Direction side;
		int layer;
		double u, v;
		/** Pixels left from the poop already used up. */
		int paintLeft;
	}

	/** One tick's worth of painting, so each smear block is only sent to players once. */
	private static class Painter {

		private final Level level;
		private final Player player;
		private final ItemStack stack;
		private final Stroke stroke;
		private final Direction side;
		private final int layer;
		private final Set<PoopSmearBlockEntity> changed = new HashSet<>();

		Painter(Level level, Player player, ItemStack stack, Stroke stroke, Direction side, int layer) {
			this.level = level;
			this.player = player;
			this.stack = stack;
			this.stroke = stroke;
			this.side = side;
			this.layer = layer;
		}

		void dab(double u, double v) {
			int r = Mth.ceil(BRUSH_RADIUS);
			for (int pu = Mth.floor(u) - r; pu <= Mth.floor(u) + r; pu++) {
				for (int pv = Mth.floor(v) - r; pv <= Mth.floor(v) + r; pv++) {
					double du = pu + 0.5 - u;
					double dv = pv + 0.5 - v;
					if (du * du + dv * dv <= BRUSH_RADIUS * BRUSH_RADIUS) {
						paintPixel(pu, pv);
					}
				}
			}
		}

		private void paintPixel(int pu, int pv) {
			int blockU = Math.floorDiv(pu, 16);
			int blockV = Math.floorDiv(pv, 16);
			int u = Math.floorMod(pu, 16);
			int v = Math.floorMod(pv, 16);
			BlockPos pos = switch (side.getAxis()) {
				case Y -> new BlockPos(blockU, layer, blockV);
				// v runs downwards on walls, so pixel row v of block row blockV is height -(pv + 1)
				case Z -> new BlockPos(blockU, Math.floorDiv(-pv - 1, 16), layer);
				case X -> new BlockPos(layer, Math.floorDiv(-pv - 1, 16), blockU);
			};
			if (side.getAxis() != Direction.Axis.Y) {
				v = 15 - Math.floorMod(-pv - 1, 16);
			}
			boolean outOfPoop = stroke.paintLeft <= 0 && stack.isEmpty();
			if (outOfPoop || !PoopSmearBlock.canSmearOn(level, pos.relative(side), side.getOpposite()) || !player.mayInteract(level, pos)) {
				return;
			}
			BlockState state = level.getBlockState(pos);
			if (!state.is(LunaBlocks.POOP_SMEAR.get())) {
				if (!state.isAir()) {
					return;
				}
				level.setBlock(pos, LunaBlocks.POOP_SMEAR.get().defaultBlockState(), Block.UPDATE_ALL);
			}
			if (!(level.getBlockEntity(pos) instanceof PoopSmearBlockEntity smear) || smear.isPainted(side, u, v)) {
				return;
			}
			if (stroke.paintLeft <= 0) {
				stack.consume(1, player);
				stroke.paintLeft = PIXELS_PER_POOP;
			}
			smear.paint(side, u, v);
			stroke.paintLeft--;
			changed.add(smear);
		}

		void finish() {
			changed.forEach(PoopSmearBlockEntity::sync);
			if (!changed.isEmpty() && level.getGameTime() % 5 == 0) {
				Vec3 at = player.getEyePosition().add(player.getViewVector(1).scale(2));
				level.playSound(null, at.x, at.y, at.z, LunaSounds.SQUISH.get(), SoundSource.PLAYERS, 0.4f, 0.8f + level.getRandom().nextFloat() * 0.4f);
			}
		}

	}

}
