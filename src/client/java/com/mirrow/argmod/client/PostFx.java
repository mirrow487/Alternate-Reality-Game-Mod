package com.mirrow.argmod.client;

import com.mirrow.argmod.ArgMod;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Drives the full-screen "VHS" post effect (assets/argmod/post_effect/vhs.json).
 *
 * <p>Post effect uniforms are fixed in JSON, so the values that change every
 * frame are handed to the shader through a tiny 4x1 texture that the effect
 * samples as "Params".
 */
public final class PostFx {
	public static final Identifier EFFECT = ArgMod.id("vhs");
	/** Must match the "location" of the Params input in vhs.json (textures/effect/ is added by the game). */
	public static final Identifier PARAMS = ArgMod.id("textures/effect/crt_params.png");

	public enum Mode {
		AUTO, ALWAYS, OFF
	}

	private static Mode mode = Mode.AUTO;
	private static @Nullable DynamicTexture params;
	private static float atmosphere;
	private static int frame;

	private PostFx() {
	}

	public static void init() {
		params = new DynamicTexture(() -> "argmod post params", 4, 1, true);
		Minecraft.getInstance().getTextureManager().register(PARAMS, params);
	}

	public static void cycleMode(Minecraft mc) {
		mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.translatable("message.argmod.atmosphere." + mode.name().toLowerCase()), true);
		}
	}

	/** Called every frame from GameRenderer.update, right after vanilla filled the list. */
	public static void onUpdate(List<Identifier> requested) {
		Minecraft mc = Minecraft.getInstance();
		if (params == null || mc.level == null) {
			return;
		}
		Vec3 cam = mc.gameRenderer.mainCamera().position();
		float glow = ScreenTextures.glowNear(cam);
		float goal = switch (mode) {
			case AUTO -> glow;
			case ALWAYS -> Math.max(0.75f, glow);
			case OFF -> 0f;
		};
		// ease in/out so walking toward a screen doesn't pop
		atmosphere += (goal - atmosphere) * 0.05f;
		float crt = ViewController.zoomAmount();
		if (ViewController.isActive()) {
			atmosphere = Math.max(atmosphere, mode == Mode.OFF ? 0f : 0.6f);
		}
		if (atmosphere < 0.01f && crt < 0.01f) {
			return;
		}
		frame++;
		params.getPixels().setPixel(0, 0, argb(atmosphere, crt, (frame * 37 & 0xFF) / 255f));
		params.getPixels().setPixel(1, 0, argb(glow, ViewController.isActive() ? 1f : 0f, 0f));
		params.getPixels().setPixel(2, 0, 0xFF000000);
		params.getPixels().setPixel(3, 0, 0xFF000000);
		params.upload();
		requested.add(EFFECT);
	}

	private static int argb(float r, float g, float b) {
		int ir = Math.round(Math.max(0, Math.min(1, r)) * 255);
		int ig = Math.round(Math.max(0, Math.min(1, g)) * 255);
		int ib = Math.round(Math.max(0, Math.min(1, b)) * 255);
		return 0xFF000000 | ir << 16 | ig << 8 | ib;
	}
}
