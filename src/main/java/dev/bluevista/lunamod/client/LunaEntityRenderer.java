package dev.bluevista.lunamod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.goal.TugGoal;
import dev.bluevista.lunamod.registry.LunaItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/**
 * lets us see luna 🥺
 */
public class LunaEntityRenderer extends GeoEntityRenderer<LunaEntity> {

	public LunaEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new LunaModel());
		this.shadowRadius = 0.4f;
		addRenderLayer(new MouthItemLayer(this));
	}

	@Override
	public void render(LunaEntity luna, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
		super.render(luna, entityYaw, partialTick, poseStack, bufferSource, packedLight);
		Player partner = luna.getTugPartner();
		if (partner != null) {
			renderRope(luna, partner, partialTick, poseStack, bufferSource, packedLight);
		}
	}

	/** The tug of war rope, from her mouth to the player's hand. Drawn like a lead, in the rope toy's red and cream twist. */
	private static void renderRope(LunaEntity luna, Player partner, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
		float scale = luna.isBaby() ? 0.5f : 1.0f;
		float bodyYaw = Mth.lerp(partialTick, luna.yBodyRotO, luna.yBodyRot) * Mth.DEG_TO_RAD;
		Vec3 mouth = new Vec3(-Mth.sin(bodyYaw), 0, Mth.cos(bodyYaw)).scale(0.85 * scale).add(0, 0.5 * scale, 0);
		Vec3 delta = partner.getRopeHoldPosition(partialTick).subtract(luna.getPosition(partialTick).add(mouth));
		float dx = (float) delta.x, dy = (float) delta.y, dz = (float) delta.z;
		// a slack rope sags; a taut one is nearly straight
		float sag = Mth.clamp((float) (TugGoal.ROPE_LENGTH + 0.4 - delta.length()), 0, 0.6f) * 0.5f;

		poseStack.pushPose();
		poseStack.translate(mouth.x, mouth.y, mouth.z);
		VertexConsumer buffer = bufferSource.getBuffer(RenderType.leash());
		Matrix4f pose = poseStack.last().pose();
		float width = 0.035f;
		float side = Mth.invSqrt(dx * dx + dz * dz) * width / 2;
		float sx = dz * side, sz = dx * side;
		// two crossed ribbons, like vanilla leads, so it reads as a rope from any angle
		for (int i = 0; i <= 24; i++) {
			ropeVertexPair(buffer, pose, dx, dy, dz, sag, sx, sz, width, width, i, packedLight);
		}
		for (int i = 24; i >= 0; i--) {
			ropeVertexPair(buffer, pose, dx, dy, dz, sag, sx, sz, width, 0, i, packedLight);
		}
		poseStack.popPose();
	}

	private static void ropeVertexPair(VertexConsumer buffer, Matrix4f pose, float dx, float dy, float dz, float sag, float sx, float sz, float width, float lift, int index, int light) {
		float f = index / 24.0f;
		float x = dx * f;
		float y = dy * f - sag * 4 * f * (1 - f);
		float z = dz * f;
		boolean red = index % 2 == 0;
		float r = red ? 0.82f : 0.94f, g = red ? 0.2f : 0.91f, b = red ? 0.2f : 0.84f;
		buffer.addVertex(pose, x - sx, y + lift, z + sz).setColor(r, g, b, 1.0f).setLight(light);
		buffer.addVertex(pose, x + sx, y + width - lift, z - sz).setColor(r, g, b, 1.0f).setLight(light);
	}

	@Override
	public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, LunaEntity luna, BakedGeoModel model, boolean isReRender, float partialTick, int packedLight, int packedOverlay) {
		// puppies are half size (LunaModel gives them a bigger head to go with it)
		float age = luna.isBaby() ? 0.5f : 1.0f;
		super.scaleModelForRender(widthScale * age, heightScale * age, poseStack, luna, model, isReRender, partialTick, packedLight, packedOverlay);
	}

	/** Whatever she's carrying (usually a toy) sits in her mouth. */
	private static class MouthItemLayer extends BlockAndItemGeoLayer<LunaEntity> {

		MouthItemLayer(LunaEntityRenderer renderer) {
			super(renderer);
		}

		@Override
		protected ItemStack getStackForBone(GeoBone bone, LunaEntity luna) {
			if (!bone.getName().equals("mouth")) {
				return null;
			}
			if (luna.isTugging()) {
				return new ItemStack(LunaItems.ROPE_TOY.get());
			}
			return luna.getMainHandItem().isEmpty() ? null : luna.getMainHandItem();
		}

		@Override
		protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack, LunaEntity luna, MultiBufferSource bufferSource, float partialTick, int packedLight, int packedOverlay) {
			poseStack.mulPose(Axis.YP.rotationDegrees(90));
			poseStack.scale(0.5f, 0.5f, 0.5f);
			super.renderStackForBone(poseStack, bone, stack, luna, bufferSource, partialTick, packedLight, packedOverlay);
		}

	}

}
