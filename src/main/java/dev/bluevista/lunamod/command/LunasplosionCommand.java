package dev.bluevista.lunamod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.bluevista.lunamod.registry.LunaEntities;
import dev.bluevista.lunamod.registry.LunaSounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;

import static net.minecraft.commands.Commands.*;

public class LunasplosionCommand {

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(literal("lunasplosion")
			.then(argument("amount", IntegerArgumentType.integer(1))
			.executes(ctx -> {
				int amount = IntegerArgumentType.getInteger(ctx, "amount");
				var pos = ctx.getSource().getPosition();
				var level = ctx.getSource().getLevel();
				var random = level.random;
				for (int i = 0; i < amount; i++) {
					var luna = LunaEntities.LUNA.get().create(level);

					// minimal amount of spacing
					luna.setPos(
						pos.x + (random.nextDouble() - 0.5) * amount * 0.02,
						pos.y,
						pos.z + (random.nextDouble() - 0.5) * amount * 0.02
					);
					// ...and then fling them everywhere
					double angle = random.nextDouble() * Math.PI * 2;
					double power = 0.2 + random.nextDouble() * 0.4;
					luna.setDeltaMovement(Math.cos(angle) * power, 0.5 + random.nextDouble() * 0.5, Math.sin(angle) * power);
					luna.startZoomies(80 + random.nextInt(80));
					level.addFreshEntity(luna);
				}
				level.sendParticles(ParticleTypes.FIREWORK, pos.x, pos.y + 0.5, pos.z, 40 + amount * 2, 0.4, 0.4, 0.4, 0.25);
				level.sendParticles(ParticleTypes.NOTE, pos.x, pos.y + 1.0, pos.z, 12, 1.0, 0.5, 1.0, 1.0);
				level.playSound(null, pos.x, pos.y, pos.z, LunaSounds.WOOF.get(), SoundSource.NEUTRAL, 2.0f, 1.0f);
				return amount;
			}))
		);
	}

}
