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
	private static final float STRIDE_RATE = 0.42f;
	private static final float STRIDE_ANGLE = 1.3f;
	private static final float MAX_STRIDE_ANGLE = 0.85f;

	public LunaModel() {
		super(LunaMod.id("luna"), true);
	}

	@Override
	public void setCustomAnimations(LunaEntity luna, long instanceId, AnimationState<LunaEntity> state) {
		// no looking around in her sleep
		if (luna.getRestState() != LunaEntity.RestState.SLEEP) {
			super.setCustomAnimations(luna, instanceId, state);
		}

		// legs follow the vanilla quadruped walk cycle, so they always keep pace with her speed. Vanilla's
		// cadence (0.6662) looks frantic on her short legs, so she takes slower, slightly shallower strides
		float amount = Math.min(state.getLimbSwingAmount() * STRIDE_ANGLE, MAX_STRIDE_ANGLE);
		if (luna.usesWalkCycle() && amount > 0.01f) {
			float swing = state.getLimbSwing() * STRIDE_RATE;
			if (luna.isBaby()) {
				// GeckoLib already triples a baby's limb swing; that's too much patter even for a puppy
				swing /= 1.5f;
			}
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
