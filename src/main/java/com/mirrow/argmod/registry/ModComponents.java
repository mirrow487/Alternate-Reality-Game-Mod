package com.mirrow.argmod.registry;

import com.mirrow.argmod.ArgMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModComponents {
	/** Which recording is on a tape. Points to assets/<namespace>/tapes/<path>.json on the client. */
	public static final DataComponentType<String> TAPE = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE, ArgMod.id("tape"),
			new DataComponentType.Builder<String>()
					.persistent(Codec.STRING)
					.networkSynchronized(ByteBufCodecs.STRING_UTF8)
					.build());

	private ModComponents() {
	}

	public static void init() {
	}
}
