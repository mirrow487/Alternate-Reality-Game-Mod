package com.mirrow.argmod;

import com.mirrow.argmod.registry.ModBlockEntities;
import com.mirrow.argmod.registry.ModBlocks;
import com.mirrow.argmod.registry.ModComponents;
import com.mirrow.argmod.registry.ModCreativeTab;
import com.mirrow.argmod.registry.ModItems;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Rendering, camera and shaders live in the client source set.
 */
public class ArgMod implements ModInitializer {
	public static final String MOD_ID = "argmod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/**
	 * Set by the client entry point. Called on the client when the player uses
	 * a CRT computer with an empty hand (sit down / look at the screen).
	 */
	public static Consumer<BlockPos> clientUseComputer = pos -> {
	};

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModItems.init();
		ModCreativeTab.init();
		LOGGER.info("Alternate Reality Game Mod initialised");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
