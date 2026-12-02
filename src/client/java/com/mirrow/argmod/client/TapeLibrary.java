package com.mirrow.argmod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mirrow.argmod.ArgMod;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jspecify.annotations.Nullable;

/**
 * Loads tape recordings from resource packs.
 *
 * <p>A tape with id {@code ns:name} is described by {@code assets/ns/tapes/name.json}
 * and its pictures live in {@code assets/ns/textures/tape/name/}. See README for the format.
 */
public final class TapeLibrary {
	/** One decoded picture, ARGB pixels. */
	public record Frame(int width, int height, int[] argb) {
	}

	public sealed interface Clip permits ImageClip, SequenceClip, StaticClip {
		double duration();
	}

	public record ImageClip(String image, double duration) implements Clip {
	}

	public record SequenceClip(String prefix, int count, double fps) implements Clip {
		@Override
		public double duration() {
			return count / fps;
		}
	}

	public record StaticClip(double duration) implements Clip {
	}

	public record Tape(Identifier id, List<Clip> clips, double duration, boolean loop, @Nullable String date, String label) {
	}

	/** What the screen should show at a moment of the tape. */
	public record Sample(@Nullable Frame frame, boolean isStatic, boolean ended) {
	}

	private static final Map<String, Optional<Tape>> TAPES = new HashMap<>();
	private static final int MAX_FRAMES = 96;
	private static final LinkedHashMap<Identifier, Optional<Frame>> FRAMES = new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Identifier, Optional<Frame>> eldest) {
			return size() > MAX_FRAMES;
		}
	};

	private TapeLibrary() {
	}

	/** Forget everything, so edited tapes/pictures are read again. */
	public static void clear() {
		TAPES.clear();
		FRAMES.clear();
	}

	public static @Nullable Tape get(String tapeId) {
		return TAPES.computeIfAbsent(tapeId, TapeLibrary::load).orElse(null);
	}

	private static Optional<Tape> load(String tapeId) {
		Identifier id = Identifier.tryParse(tapeId);
		if (id == null) {
			return Optional.empty();
		}
		Identifier file = Identifier.fromNamespaceAndPath(id.getNamespace(), "tapes/" + id.getPath() + ".json");
		Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(file);
		if (res.isEmpty()) {
			ArgMod.LOGGER.warn("Tape {} not found ({})", tapeId, file);
			return Optional.empty();
		}
		try (InputStream in = res.get().open()) {
			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<Clip> clips = new ArrayList<>();
			JsonArray arr = json.getAsJsonArray("clips");
			double total = 0;
			for (JsonElement el : arr) {
				JsonObject c = el.getAsJsonObject();
				Clip clip;
				if (c.has("sequence")) {
					clip = new SequenceClip(c.get("sequence").getAsString(), c.get("count").getAsInt(),
							c.has("fps") ? c.get("fps").getAsDouble() : 12.0);
				} else if (c.has("image")) {
					clip = new ImageClip(c.get("image").getAsString(), c.has("duration") ? c.get("duration").getAsDouble() : 1.0);
				} else {
					clip = new StaticClip(c.has("duration") ? c.get("duration").getAsDouble() : 1.0);
				}
				clips.add(clip);
				total += clip.duration();
			}
			boolean loop = !json.has("loop") || json.get("loop").getAsBoolean();
			String date = json.has("date") ? json.get("date").getAsString() : null;
			String label = json.has("label") ? json.get("label").getAsString() : id.getPath();
			return Optional.of(new Tape(id, clips, Math.max(total, 0.05), loop, date, label));
		} catch (Exception e) {
			ArgMod.LOGGER.error("Could not read tape {}", tapeId, e);
			return Optional.empty();
		}
	}

	/** Finds the picture for playback time {@code t} (seconds). */
	public static Sample sample(Tape tape, double t) {
		boolean ended = false;
		if (tape.loop()) {
			t = t % tape.duration();
		} else if (t >= tape.duration()) {
			return new Sample(null, true, true);
		}
		for (Clip clip : tape.clips()) {
			if (t < clip.duration()) {
				return switch (clip) {
					case StaticClip s -> new Sample(null, true, false);
					case ImageClip img -> new Sample(frame(tape, img.image()), false, false);
					case SequenceClip seq -> {
						int index = Math.min(seq.count() - 1, (int) (t * seq.fps()));
						yield new Sample(frame(tape, seq.prefix() + String.format("%04d", index)), false, false);
					}
				};
			}
			t -= clip.duration();
		}
		return new Sample(null, true, ended);
	}

	private static @Nullable Frame frame(Tape tape, String image) {
		Identifier id = Identifier.fromNamespaceAndPath(tape.id().getNamespace(),
				"textures/tape/" + tape.id().getPath() + "/" + image + ".png");
		Optional<Frame> cached = FRAMES.get(id);
		if (cached != null) {
			return cached.orElse(null);
		}
		Optional<Frame> loaded = Optional.empty();
		Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
		if (res.isPresent()) {
			try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
				loaded = Optional.of(new Frame(img.getWidth(), img.getHeight(), img.getPixels()));
			} catch (Exception e) {
				ArgMod.LOGGER.error("Could not read tape picture {}", id, e);
			}
		} else {
			ArgMod.LOGGER.warn("Tape picture {} not found", id);
		}
		FRAMES.put(id, loaded);
		return loaded.orElse(null);
	}
}
