package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * lets us see luna 🥺
 */
public class LunaEntityRenderer extends GeoEntityRenderer<LunaEntity> {

	public LunaEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new LunaModel());
		this.shadowRadius = 0.4f;
	}

}
