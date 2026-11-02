package dev.bluevista.lunamod.registry;

import dev.bluevista.lunamod.LunaMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * woof, hurt and death are Luna's own recordings. The rest are CC0 clips from freesound.org, trimmed to
 * mono Ogg Vorbis (see CREDITS.md). Events with several files in sounds.json pick a variant at random,
 * so adding or swapping a recording is just a sounds.json edit.
 */
public class LunaSounds {

	public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, LunaMod.MODID);

	public static final DeferredHolder<SoundEvent, SoundEvent> WOOF = register("woof");
	public static final DeferredHolder<SoundEvent, SoundEvent> HURT = register("hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = register("death");
	public static final DeferredHolder<SoundEvent, SoundEvent> PANT = register("pant");
	public static final DeferredHolder<SoundEvent, SoundEvent> WHINE = register("whine");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROWL = register("growl");
	public static final DeferredHolder<SoundEvent, SoundEvent> HOWL = register("howl");
	public static final DeferredHolder<SoundEvent, SoundEvent> SNEEZE = register("sneeze");
	public static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = register("sniff");
	public static final DeferredHolder<SoundEvent, SoundEvent> SNORE = register("snore");
	public static final DeferredHolder<SoundEvent, SoundEvent> EAT = register("eat");
	public static final DeferredHolder<SoundEvent, SoundEvent> SHAKE = register("shake");
	public static final DeferredHolder<SoundEvent, SoundEvent> SQUEAK = register("squeak");
	public static final DeferredHolder<SoundEvent, SoundEvent> HONK = register("honk");
	public static final DeferredHolder<SoundEvent, SoundEvent> BOWL_FILL = register("bowl_fill");
	public static final DeferredHolder<SoundEvent, SoundEvent> POOP = register("poop");
	public static final DeferredHolder<SoundEvent, SoundEvent> SQUISH = register("squish");
	public static final DeferredHolder<SoundEvent, SoundEvent> STEP = register("step");
	public static final DeferredHolder<SoundEvent, SoundEvent> DIG = register("dig");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
		return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(LunaMod.id(name)));
	}

}
