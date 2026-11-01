package dev.bluevista.lunamod.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.Locale;

/**
 * Every Luna gets one at birth; it changes how she spends her time.
 */
public enum LunaPersonality {
	/** Fetches even before she's tamed, gets the zoomies a lot. */
	PLAYFUL,
	/** Naps constantly, always falls asleep, yawns. */
	SLEEPY,
	/** Chases her tail, sneezes, flops over for belly rubs. */
	GOOFY,
	/** Barks at monsters, defends her owner once tamed. */
	BRAVE,
	/** Steals food off the ground, digs for snacks, eats from the bowl whenever she can. */
	FOODIE,
	/** Sticks close to her owner and whines when they wander off. */
	CLINGY;

	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component getDisplayName() {
		return Component.translatable("personality.lunamod." + getSerializedName());
	}

	public static LunaPersonality random(RandomSource random) {
		return values()[random.nextInt(values().length)];
	}

	public static LunaPersonality byName(String name) {
		for (LunaPersonality personality : values()) {
			if (personality.getSerializedName().equals(name)) {
				return personality;
			}
		}
		return PLAYFUL;
	}

}
