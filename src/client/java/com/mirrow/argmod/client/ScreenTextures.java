package com.mirrow.argmod.client;

import com.mirrow.argmod.ArgMod;
import com.mirrow.argmod.block.CrtComputerBlockEntity;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One dynamic texture per CRT screen. Each frame the tape picture is copied in
 * and "analog" damage is painted over it: scanlines, noise, chroma bleed,
 * tracking jitter, a rolling bright band and the VCR on-screen display.
 */
public final class ScreenTextures {
	public static final int W = 320;
	public static final int H = 240;
	private static final long FRAME_NANOS = 1_000_000_000L / 30;

	private static final class Screen {
		final Identifier id;
		final DynamicTexture texture;
		final int[] buf = new int[W * H];
		long lastUpdate;
		long lastSeen;
		boolean playing;
		Vec3 center = Vec3.ZERO;

		Screen(BlockPos pos) {
			this.id = ArgMod.id("screen/" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ());
			this.texture = new DynamicTexture(() -> "argmod screen " + pos, W, H, true);
			Minecraft.getInstance().getTextureManager().register(id, texture);
		}
	}

	private static final Map<BlockPos, Screen> SCREENS = new HashMap<>();
	private static int noiseState = 0x9E3779B9;

	private ScreenTextures() {
	}

	/** Updates (at most 30 times a second) and returns the texture for this computer. */
	public static Identifier update(CrtComputerBlockEntity be, float partialTicks) {
		BlockPos pos = be.getBlockPos().immutable();
		Screen s = SCREENS.computeIfAbsent(pos, Screen::new);
		long now = System.nanoTime();
		s.lastSeen = now;
		s.center = Vec3.atCenterOf(pos);
		s.playing = be.hasTape();
		if (now - s.lastUpdate >= FRAME_NANOS) {
			s.lastUpdate = now;
			double seconds = 0;
			if (be.getLevel() != null) {
				seconds = (be.getLevel().getGameTime() - be.startTime() + partialTicks) / 20.0;
			}
			compose(s.buf, be.tapeId(), be.hasTape(), Math.max(0, seconds), now / 1e9);
			NativeImage img = s.texture.getPixels();
			for (int y = 0; y < H; y++) {
				int row = y * W;
				for (int x = 0; x < W; x++) {
					img.setPixel(x, y, s.buf[row + x]);
				}
			}
			s.texture.upload();
		}
		return s.id;
	}

	/** 1 when the camera is right next to a playing screen, fading to 0 at ~14 blocks. */
	public static float glowNear(Vec3 camera) {
		long now = System.nanoTime();
		float best = 0;
		for (Iterator<Screen> it = SCREENS.values().iterator(); it.hasNext(); ) {
			Screen s = it.next();
			if (now - s.lastSeen > 10_000_000_000L) {
				Minecraft.getInstance().getTextureManager().release(s.id);
				it.remove();
				continue;
			}
			if (!s.playing || now - s.lastSeen > 1_000_000_000L) {
				continue;
			}
			double d = s.center.distanceTo(camera);
			best = Math.max(best, (float) Math.max(0, 1 - d / 14.0));
		}
		return best;
	}

	public static void clear() {
		for (Screen s : SCREENS.values()) {
			Minecraft.getInstance().getTextureManager().release(s.id);
		}
		SCREENS.clear();
	}

	// ------------------------------------------------------------------ painting

	private static int rnd() {
		int x = noiseState;
		x ^= x << 13;
		x ^= x >>> 17;
		x ^= x << 5;
		noiseState = x;
		return x;
	}

	private static float hash(double a) {
		long bits = Double.doubleToLongBits(a * 12.9898 + 78.233);
		bits ^= bits >>> 33;
		bits *= 0xff51afd7ed558ccdL;
		bits ^= bits >>> 33;
		return (bits & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	private static void compose(int[] buf, @Nullable String tapeId, boolean hasTape, double t, double wall) {
		TapeLibrary.Tape tape = hasTape && tapeId != null ? TapeLibrary.get(tapeId) : null;
		TapeLibrary.Sample sample = tape != null ? TapeLibrary.sample(tape, t) : null;
		boolean snow = !hasTape || tape == null || sample.isStatic() || sample.frame() == null;

		// Tracking trouble: always right after inserting, then in short random bursts.
		double burstSlot = Math.floor(t * 3);
		boolean burst = hasTape && hash(burstSlot) < 0.07;
		float tracking = hasTape && t < 1.4 ? (float) (1.0 - t / 1.4) : burst ? 0.45f : 0f;
		double bandPos = (wall * 0.11) % 1.3 - 0.15;  // rolling bright band, 0..1 down the screen

		if (snow) {
			for (int y = 0; y < H; y++) {
				int dark = (int) (Math.sin(y * 0.045 + wall * 3.1) * 18);
				for (int x = 0; x < W; x++) {
					int v = (rnd() & 0xFF);
					v = v * v / 255 + dark;
					v = Math.max(0, Math.min(255, v));
					buf[y * W + x] = 0xFF000000 | v << 16 | v << 8 | v;
				}
			}
		} else {
			TapeLibrary.Frame f = sample.frame();
			for (int y = 0; y < H; y++) {
				int shift = 0;
				float yn = y / (float) H;
				if (tracking > 0) {
					float n = hash(Math.floor(y / 3.0) + Math.floor(wall * 24) * 131.0);
					if (n < tracking * 0.6f) {
						shift = (int) ((hash(y + wall) - 0.5f) * 40 * tracking);
					}
					// the classic noisy tracking bar near the bottom
					if (yn > 0.82f - tracking * 0.3f && yn < 0.9f) {
						shift += (int) (hash(y * 7.0 + wall) * 14 * tracking);
					}
				}
				// tiny constant wobble
				shift += (int) Math.round(Math.sin(y * 0.11 + wall * 9.0) * 0.6);
				int sy = Math.min(f.height() - 1, y * f.height() / H);
				for (int x = 0; x < W; x++) {
					int sx = (x + shift) * f.width() / W;
					int sxr = (x + shift - 2) * f.width() / W;  // red bleeds right
					sx = Math.max(0, Math.min(f.width() - 1, sx));
					sxr = Math.max(0, Math.min(f.width() - 1, sxr));
					int c = f.argb()[sy * f.width() + sx];
					int cr = f.argb()[sy * f.width() + sxr];
					int r = (cr >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
					buf[y * W + x] = 0xFF000000 | r << 16 | g << 8 | b;
				}
				if (tracking > 0.3f && yn > 0.84f && yn < 0.88f) {
					for (int x = 0; x < W; x++) {
						int v = rnd() & 0xFF;
						buf[y * W + x] = 0xFF000000 | v << 16 | v << 8 | v;
					}
				}
			}
		}

		drawOsd(buf, tape, hasTape, t, wall, snow && hasTape && tape == null);

		// Scanlines, noise, rolling band and a soft vignette.
		for (int y = 0; y < H; y++) {
			float yn = y / (float) H;
			float scan = (y & 1) == 0 ? 1.0f : 0.78f;
			float band = (float) Math.max(0, 1 - Math.abs(yn - bandPos) * 9) * 0.10f;
			float vy = (yn - 0.5f) * 2;
			for (int x = 0; x < W; x++) {
				float vx = (x / (float) W - 0.5f) * 2;
				float vig = 1 - 0.32f * (vx * vx * 0.6f + vy * vy * 0.8f);
				int c = buf[y * W + x];
				int n = ((rnd() & 0x1F) - 16);
				int add = (int) (band * 255) + n;
				int r = clamp((int) ((((c >> 16) & 0xFF) + add) * scan * vig));
				int g = clamp((int) ((((c >> 8) & 0xFF) + add) * scan * vig));
				int b = clamp((int) (((c & 0xFF) + add) * scan * vig));
				buf[y * W + x] = 0xFF000000 | r << 16 | g << 8 | b;
			}
		}
	}

	private static int clamp(int v) {
		return v < 0 ? 0 : Math.min(255, v);
	}

	private static void drawOsd(int[] buf, TapeLibrary.@Nullable Tape tape, boolean hasTape, double t, double wall, boolean unknown) {
		int white = 0xFFF2F2EE;
		int s = 2;
		if (!hasTape) {
			OsdFont.draw(buf, W, H, "CH 03", W - OsdFont.width("CH 03", s) - 14, 14, s, white);
			return;
		}
		if (unknown) {
			String msg = "NO DATA";
			OsdFont.draw(buf, W, H, msg, (W - OsdFont.width(msg, 3)) / 2, H / 2 - 10, 3, white);
			return;
		}
		if (t < 5.0) {
			String play = ((int) (wall * 2) % 2 == 0) ? "PLAY >" : "PLAY";
			OsdFont.draw(buf, W, H, play, 14, 14, s, white);
		}
		OsdFont.draw(buf, W, H, "SP", W - OsdFont.width("SP", s) - 14, 14, s, white);
		double shown = tape != null && tape.loop() ? t % tape.duration() : t;
		int total = (int) shown;
		String counter = String.format("%d:%02d:%02d", total / 3600, total / 60 % 60, total % 60);
		OsdFont.draw(buf, W, H, counter, 14, H - 14 - 7 * s, s, white);
		if (tape != null && tape.date() != null) {
			String date = tape.date();
			OsdFont.draw(buf, W, H, date, W - OsdFont.width(date, s) - 14, H - 14 - 7 * s, s, white);
		}
	}
}
