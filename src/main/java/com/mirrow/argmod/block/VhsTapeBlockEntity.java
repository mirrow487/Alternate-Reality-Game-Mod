package com.mirrow.argmod.block;

import com.mirrow.argmod.registry.ModBlockEntities;
import com.mirrow.argmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class VhsTapeBlockEntity extends BlockEntity {
	private ItemStack stack = ItemStack.EMPTY;

	public VhsTapeBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.VHS_TAPE, pos, state);
	}

	public void setStack(ItemStack stack) {
		this.stack = stack;
		setChanged();
	}

	/** Removes and returns the tape item (a default tape if none was stored). */
	public ItemStack takeStack() {
		ItemStack out = stack.isEmpty() ? new ItemStack(ModItems.VHS_TAPE) : stack;
		stack = ItemStack.EMPTY;
		setChanged();
		return out;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		stack = input.read("tape", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("tape", ItemStack.OPTIONAL_CODEC, stack);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null && !stack.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, stack);
			stack = ItemStack.EMPTY;
		}
	}
}
