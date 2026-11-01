package dev.bluevista.lunamod.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;

/** Fertilizes anything bone meal would; otherwise you put it back down. */
public class DogPoopItem extends BlockItem {

	public DogPoopItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (BoneMealItem.applyBonemeal(context.getItemInHand(), level, pos, context.getPlayer())) {
			if (!level.isClientSide) {
				if (context.getPlayer() != null) {
					context.getPlayer().gameEvent(GameEvent.ITEM_INTERACT_FINISH);
				}
				level.levelEvent(1505, pos, 15);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return super.useOn(context);
	}

}
