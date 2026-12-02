package com.mirrow.argmod.block;

import com.mirrow.argmod.registry.ModBlockEntities;
import com.mirrow.argmod.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class CrtComputerBlockEntity extends BlockEntity {
	private ItemStack tape = ItemStack.EMPTY;
	/** Game time when the tape was inserted. Playback position is derived from it, so every player sees the same frame. */
	private long startTime;

	public CrtComputerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRT_COMPUTER, pos, state);
	}

	public boolean hasTape() {
		return !tape.isEmpty();
	}

	public @Nullable String tapeId() {
		return tape.isEmpty() ? null : tape.get(ModComponents.TAPE);
	}

	public long startTime() {
		return startTime;
	}

	public void insertTape(ItemStack stack, long gameTime) {
		tape = stack;
		startTime = gameTime;
		setChanged();
	}

	public ItemStack ejectTape() {
		ItemStack out = tape;
		tape = ItemStack.EMPTY;
		setChanged();
		return out;
	}

	public void sync() {
		if (level != null && !level.isClientSide()) {
			BlockState state = level.getBlockState(worldPosition);
			level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		tape = input.read("tape", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		startTime = input.getLongOr("start_time", 0L);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("tape", ItemStack.OPTIONAL_CODEC, tape);
		output.putLong("start_time", startTime);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null && !tape.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tape);
			tape = ItemStack.EMPTY;
		}
	}
}
