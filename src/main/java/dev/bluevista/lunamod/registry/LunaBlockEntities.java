package dev.bluevista.lunamod.registry;

import dev.bluevista.lunamod.LunaMod;
import dev.bluevista.lunamod.block.entity.PoopSmearBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class LunaBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LunaMod.MODID);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PoopSmearBlockEntity>> POOP_SMEAR = BLOCK_ENTITY_TYPES.register("poop_smear", () ->
		BlockEntityType.Builder.of(PoopSmearBlockEntity::new, LunaBlocks.POOP_SMEAR.get()).build(null));

}
