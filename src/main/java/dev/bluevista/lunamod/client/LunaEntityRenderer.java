package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * lets us see luna 🥺
 */
public class LunaEntityRenderer extends GeoEntityRenderer<LunaEntity> {

	public LunaEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(LunaMod.id("luna"), true));
	}

}
