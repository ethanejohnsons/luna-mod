package dev.bluevista.lunamod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemStack;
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

	/** Whatever she's carrying (usually a toy) sits in her mouth. */
	private static class MouthItemLayer extends BlockAndItemGeoLayer<LunaEntity> {

		MouthItemLayer(LunaEntityRenderer renderer) {
			super(renderer);
		}

		@Override
		protected ItemStack getStackForBone(GeoBone bone, LunaEntity luna) {
			return bone.getName().equals("mouth") && !luna.getMainHandItem().isEmpty() ? luna.getMainHandItem() : null;
		}

		@Override
		protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack, LunaEntity luna, MultiBufferSource bufferSource, float partialTick, int packedLight, int packedOverlay) {
			poseStack.mulPose(Axis.YP.rotationDegrees(90));
			poseStack.scale(0.5f, 0.5f, 0.5f);
			super.renderStackForBone(poseStack, bone, stack, luna, bufferSource, partialTick, packedLight, packedOverlay);
		}

	}

}
