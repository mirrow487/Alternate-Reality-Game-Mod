package com.mirrow.argmod.registry;

import com.mirrow.argmod.ArgMod;
import com.mirrow.argmod.block.CrtComputerBlock;
import com.mirrow.argmod.block.VhsTapeBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final Block CRT_COMPUTER = register("crt_computer", CrtComputerBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.SAND)
					.strength(1.5f)
					.sound(SoundType.METAL)
					.noOcclusion()
					.lightLevel(state -> state.getValue(CrtComputerBlock.HAS_TAPE) ? 9 : 4));

	public static final Block VHS_TAPE = register("vhs_tape", VhsTapeBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.instabreak()
					.sound(SoundType.WOOD)
					.noOcclusion());

	private ModBlocks() {
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ArgMod.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
	}
}
