package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.entity.LunaEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class LunaModel extends DefaultedEntityGeoModel<LunaEntity> {

	public LunaModel() {
		super(LunaMod.id("luna"), true);
	}

	@Override
	public void setCustomAnimations(LunaEntity luna, long instanceId, AnimationState<LunaEntity> state) {
		// no looking around in her sleep
		if (luna.getRestState() != LunaEntity.RestState.SLEEP) {
			super.setCustomAnimations(luna, instanceId, state);
		}
	}

}
