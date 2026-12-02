package com.mirrow.argmod.registry;

import com.mirrow.argmod.ArgMod;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {
	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
			ArgMod.id("main"),
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.argmod"))
					.icon(() -> new ItemStack(ModItems.CRT_COMPUTER))
					.displayItems((params, output) -> {
						output.accept(ModItems.CRT_COMPUTER);
						output.accept(ModItems.VHS_TAPE);
					})
					.build());

	private ModCreativeTab() {
	}

	public static void init() {
	}
}
