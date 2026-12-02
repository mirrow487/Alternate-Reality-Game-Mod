package com.mirrow.argmod.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModItems {
	public static final String DEFAULT_TAPE = "argmod:demo";

	public static final Item CRT_COMPUTER = registerBlockItem(ModBlocks.CRT_COMPUTER, new Item.Properties());

	public static final Item VHS_TAPE = registerBlockItem(ModBlocks.VHS_TAPE,
			new Item.Properties().stacksTo(1).component(ModComponents.TAPE, DEFAULT_TAPE));

	private ModItems() {
	}

	private static Item registerBlockItem(Block block, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new BlockItem(block, properties.setId(key).useBlockDescriptionPrefix()));
	}

	public static void init() {
	}
}
