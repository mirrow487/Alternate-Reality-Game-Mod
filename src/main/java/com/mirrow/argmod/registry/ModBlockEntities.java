package com.mirrow.argmod.registry;

import com.mirrow.argmod.ArgMod;
import com.mirrow.argmod.block.CrtComputerBlockEntity;
import com.mirrow.argmod.block.VhsTapeBlockEntity;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<CrtComputerBlockEntity> CRT_COMPUTER = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ArgMod.id("crt_computer"),
			new BlockEntityType<>(CrtComputerBlockEntity::new, Set.of(ModBlocks.CRT_COMPUTER)));

	public static final BlockEntityType<VhsTapeBlockEntity> VHS_TAPE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ArgMod.id("vhs_tape"),
			new BlockEntityType<>(VhsTapeBlockEntity::new, Set.of(ModBlocks.VHS_TAPE)));

	private ModBlockEntities() {
	}

	public static void init() {
	}
}
