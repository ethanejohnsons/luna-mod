package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.registry.LunaBlockEntities;
import dev.bluevista.lunamod.registry.LunaEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = LunaMod.MODID, dist = Dist.CLIENT)
public class LunaModClient {

	public LunaModClient(IEventBus modBus) {
		modBus.addListener(this::onRegisterRenderers);
		NeoForge.EVENT_BUS.addListener(TugPullHandler::onClientTick);
	}

	private void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(LunaEntities.LUNA.get(), LunaEntityRenderer::new);
		event.registerBlockEntityRenderer(LunaBlockEntities.POOP_SMEAR.get(), PoopSmearRenderer::new);
	}

}
