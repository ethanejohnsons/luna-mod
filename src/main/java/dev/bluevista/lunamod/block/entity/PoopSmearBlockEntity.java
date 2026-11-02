package dev.bluevista.lunamod.block.entity;

import dev.bluevista.lunamod.registry.LunaBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which pixels are smeared on each side of the block, as a 16x16 mask per side. A side is the face of
 * this (otherwise empty) block that touches the block the smear is stuck to. See PoopSmearRenderer for
 * how a side's (u, v) pixels map onto it.
 */
public class PoopSmearBlockEntity extends BlockEntity {

	private final long[][] masks = new long[6][4];

	public PoopSmearBlockEntity(BlockPos pos, BlockState state) {
		super(LunaBlockEntities.POOP_SMEAR.get(), pos, state);
	}

	public boolean isPainted(Direction side, int u, int v) {
		int i = v * 16 + u;
		return (masks[side.get3DDataValue()][i >> 6] & (1L << (i & 63))) != 0;
	}

	/** Returns whether the pixel was clean before. */
	public boolean paint(Direction side, int u, int v) {
		int i = v * 16 + u;
		long[] mask = masks[side.get3DDataValue()];
		long bit = 1L << (i & 63);
		if ((mask[i >> 6] & bit) != 0) {
			return false;
		}
		mask[i >> 6] |= bit;
		return true;
	}

	public boolean hasPaint(Direction side) {
		for (long bits : masks[side.get3DDataValue()]) {
			if (bits != 0) {
				return true;
			}
		}
		return false;
	}

	public boolean isEmpty() {
		for (Direction side : Direction.values()) {
			if (hasPaint(side)) {
				return false;
			}
		}
		return true;
	}

	public void clear(Direction side) {
		masks[side.get3DDataValue()] = new long[4];
	}

	/** Saves and sends the new smear to nearby players. */
	public void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		for (Direction side : Direction.values()) {
			if (hasPaint(side)) {
				tag.putLongArray(side.getName(), masks[side.get3DDataValue()]);
			}
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		for (Direction side : Direction.values()) {
			long[] saved = tag.getLongArray(side.getName());
			masks[side.get3DDataValue()] = saved.length == 4 ? saved : new long[4];
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

}
