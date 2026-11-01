package dev.bluevista.lunamod.entity;

/**
 * One-shot things Luna does in place. Each plays the animation of the same name on the action
 * controller and holds her still for its duration.
 */
public enum LunaAction {
	SNIFF("sniff", 44),
	HEAD_TILT("head_tilt", 36),
	SNEEZE("sneeze", 20),
	TAIL_CHASE("tail_chase", 60),
	DIG("dig", 60),
	FLOP("flop", 72),
	HAPPY_WIGGLE("happy_wiggle", 28),
	YAWN("yawn", 44),
	HOWL("howl", 72),
	EAT("eat", 40),
	PLAY_BOW("play_bow", 26),
	SHAKE("shake", 26),
	STRETCH("stretch", 48),
	POOP("poop", 88);

	public final String animation;
	public final int ticks;

	LunaAction(String animation, int ticks) {
		this.animation = animation;
		this.ticks = ticks;
	}

}
