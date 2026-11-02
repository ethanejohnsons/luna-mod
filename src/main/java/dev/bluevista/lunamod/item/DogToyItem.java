package dev.bluevista.lunamod.item;

import dev.bluevista.lunamod.entity.LunaEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Use to throw it for Luna to fetch. Sneak-use to squeak it instead and get every Luna's attention.
 */
public class DogToyItem extends Item {

	private final float throwPower;
	@Nullable
	private final Supplier<SoundEvent> squeak;

	public DogToyItem(float throwPower, @Nullable Supplier<SoundEvent> squeak, Properties properties) {
		super(properties);
		this.throwPower = throwPower;
		this.squeak = squeak;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (squeak != null) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), squeak.get(), SoundSource.PLAYERS, 0.8f, 0.85f + level.random.nextFloat() * 0.3f);
		}

		if (player.isSecondaryUseActive()) {
			if (!level.isClientSide) {
				for (LunaEntity luna : level.getEntitiesOfClass(LunaEntity.class, player.getBoundingBox().inflate(16))) {
					luna.hearSqueak(player);
				}
			}
			player.getCooldowns().addCooldown(this, 10);
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}

		if (!level.isClientSide) {
			ItemEntity toy = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), stack.copyWithCount(1));
			toy.setDeltaMovement(player.getLookAngle().scale(throwPower).add(0, 0.15, 0));
			toy.setPickUpDelay(30);
			toy.setThrower(player);
			level.addFreshEntity(toy);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		player.getCooldowns().addCooldown(this, 10);
		stack.consume(1, player);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

}
