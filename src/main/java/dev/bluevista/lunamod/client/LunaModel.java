package dev.bluevista.lunamod.client;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class LunaModel extends DefaultedEntityGeoModel<LunaEntity> {

	// leg0/leg3 and leg1/leg2 are diagonal pairs, like the vanilla quadruped model
	private static final String[] LEGS = { "leg0", "leg1", "leg2", "leg3" };
	private static final float[] LEG_PHASE = { 0, Mth.PI, Mth.PI, 0 };

	public LunaModel() {
		super(LunaMod.id("luna"), true);
	}

	@Override
	public void setCustomAnimations(LunaEntity luna, long instanceId, AnimationState<LunaEntity> state) {
		// no looking around in her sleep
		if (luna.getRestState() != LunaEntity.RestState.SLEEP) {
			super.setCustomAnimations(luna, instanceId, state);
		}

		// legs follow the same walk cycle as vanilla pigs and cows, so they always match her speed
		float amount = Math.min(state.getLimbSwingAmount(), 1.0f) * 1.4f;
		if (luna.usesWalkCycle() && amount > 0.01f) {
			float swing = state.getLimbSwing() * 0.6662f;
			for (int i = 0; i < LEGS.length; i++) {
				GeoBone leg = getAnimationProcessor().getBone(LEGS[i]);
				if (leg != null) {
					leg.setRotX(leg.getRotX() + Mth.cos(swing + LEG_PHASE[i]) * amount);
				}
			}
		}

		// puppies get big heads
		if (luna.isBaby()) {
			GeoBone head = getAnimationProcessor().getBone("head");
			if (head != null) {
				head.updateScale(1.4f, 1.4f, 1.4f);
			}
		}
	}

}
