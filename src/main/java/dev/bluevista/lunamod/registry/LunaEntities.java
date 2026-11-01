package dev.bluevista.lunamod.registry;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class LunaEntities {

	public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, LunaMod.MODID);

	public static final DeferredHolder<EntityType<?>, EntityType<LunaEntity>> LUNA = ENTITY_TYPES.register("luna", () -> EntityType.Builder
		.of(LunaEntity::new, MobCategory.CREATURE)
		.clientTrackingRange(10)
		.sized(0.9F, 0.9F)
		.build("luna"));

}
