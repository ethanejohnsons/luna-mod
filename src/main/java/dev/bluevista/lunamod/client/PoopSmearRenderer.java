package dev.bluevista.lunamod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.block.entity.PoopSmearBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Draws each smeared side of a PoopSmearBlockEntity pixel by pixel, a hair off the block it's smeared on.
 * Pixels on the edge of the smear are darker, so it reads as a raised smear rather than a flat stain.
 *
 * <p>Pixel (u, v) of a side covers: floors and ceilings x = u, z = v; north/south walls x = u, y = 15 - v;
 * west/east walls z = u, y = 15 - v (all in sixteenths of the block).
 */
public class PoopSmearRenderer implements BlockEntityRenderer<PoopSmearBlockEntity> {

	private static final ResourceLocation TEXTURE = LunaMod.id("textures/block/poop_smear.png");
	private static final float OFFSET = 0.002f;
	private static final float EDGE_SHADE = 0.7f;

	public PoopSmearRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(PoopSmearBlockEntity smear, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
		PoseStack.Pose pose = poseStack.last();
		for (Direction side : Direction.values()) {
			if (!smear.hasPaint(side)) {
				continue;
			}
			for (int v = 0; v < 16; v++) {
				// runs of pixels on this row that share a shade become one quad
				int u = 0;
				while (u < 16) {
					int shade = shade(smear, side, u, v);
					int end = u + 1;
					while (end < 16 && shade(smear, side, end, v) == shade) {
						end++;
					}
					if (shade != 0) {
						quad(buffer, pose, side, u, end, v, shade == 2 ? EDGE_SHADE : 1.0f, packedLight);
					}
					u = end;
				}
			}
		}
	}

	/** 0 for clean, 1 for smeared, 2 for the edge of a smear. */
	private static int shade(PoopSmearBlockEntity smear, Direction side, int u, int v) {
		if (!smear.isPainted(side, u, v)) {
			return 0;
		}
		boolean edge = !isPainted(smear, side, u - 1, v) || !isPainted(smear, side, u + 1, v)
			|| !isPainted(smear, side, u, v - 1) || !isPainted(smear, side, u, v + 1);
		return edge ? 2 : 1;
	}

	/** Like PoopSmearBlockEntity.isPainted, but looks into the neighbouring smear when off the edge. */
	private static boolean isPainted(PoopSmearBlockEntity smear, Direction side, int u, int v) {
		if (u >= 0 && u < 16 && v >= 0 && v < 16) {
			return smear.isPainted(side, u, v);
		}
		Level level = smear.getLevel();
		if (level == null) {
			return false;
		}
		BlockPos pos = smear.getBlockPos();
		if (u < 0 || u >= 16) {
			pos = pos.relative(side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X, u < 0 ? -1 : 1);
		} else {
			pos = side.getAxis() == Direction.Axis.Y ? pos.relative(Direction.Axis.Z, v < 0 ? -1 : 1) : pos.relative(Direction.Axis.Y, v < 0 ? 1 : -1);
		}
		return level.getBlockEntity(pos) instanceof PoopSmearBlockEntity other && other.isPainted(side, Math.floorMod(u, 16), Math.floorMod(v, 16));
	}

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Direction side, int u0, int u1, int v, float shade, int light) {
		float a0 = u0 / 16f;
		float a1 = u1 / 16f;
		float b0 = v / 16f;
		float b1 = (v + 1) / 16f;
		// the side faces the block it's smeared on, so the smear faces the other way
		Direction facing = side.getOpposite();
		float depth = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 - OFFSET : OFFSET;
		float[][] corners = { { a0, b0 }, { a0, b1 }, { a1, b1 }, { a1, b0 } };
		for (float[] c : corners) {
			float x, y, z;
			switch (side.getAxis()) {
				case Y -> { x = c[0]; y = depth; z = c[1]; }
				case Z -> { x = c[0]; y = 1 - c[1]; z = depth; }
				default -> { x = depth; y = 1 - c[1]; z = c[0]; }
			}
			buffer.addVertex(pose, x, y, z)
				.setColor(shade, shade, shade, 1.0f)
				.setUv(c[0], c[1])
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, facing.getStepX(), facing.getStepY(), facing.getStepZ());
		}
	}

}
