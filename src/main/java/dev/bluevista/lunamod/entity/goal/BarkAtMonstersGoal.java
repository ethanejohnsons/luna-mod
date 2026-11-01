package dev.bluevista.lunamod.entity.goal;

import dev.bluevista.lunamod.entity.LunaEntity;
import dev.bluevista.lunamod.entity.LunaPersonality;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Brave Lunas stare down and bark at monsters that get too close. A handy early warning.
 */
public class BarkAtMonstersGoal extends Goal {

	private static final TargetingConditions SPOTTABLE = TargetingConditions.forNonCombat().range(10);

	private final LunaEntity luna;
	@Nullable
	private Monster monster;
	private int ticks;
	private int cooldown;

	public BarkAtMonstersGoal(LunaEntity luna) {
		this.luna = luna;
		this.setFlags(EnumSet.of(Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (cooldown > 0) {
			cooldown--;
			return false;
		}
		if (luna.getPersonality() != LunaPersonality.BRAVE || luna.isBusy() || luna.getRestState() == LunaEntity.RestState.SLEEP) {
			return false;
		}
		monster = luna.level().getNearestEntity(Monster.class, SPOTTABLE, luna, luna.getX(), luna.getEyeY(), luna.getZ(), luna.getBoundingBox().inflate(10));
		return monster != null;
	}

	@Override
	public boolean canContinueToUse() {
		return monster != null && monster.isAlive() && luna.distanceToSqr(monster) < 14 * 14 && ticks < 160 && !luna.isBusy();
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void tick() {
		luna.getLookControl().setLookAt(monster, 30, 30);
		if (ticks++ % 30 == 0) {
			luna.playSound(luna.getRandom().nextBoolean() ? LunaSounds.GROWL.get() : LunaSounds.WOOF.get(), 1.2f, luna.getVoicePitch());
			luna.triggerAnim(LunaEntity.ACTION_CONTROLLER, "bark");
		}
	}

	@Override
	public void stop() {
		monster = null;
		cooldown = 200;
	}

}
