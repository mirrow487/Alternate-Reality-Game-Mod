package com.mirrow.argmod.client;

import com.mirrow.argmod.block.CrtComputerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * "Sitting at the computer": takes over the camera, puts it in front of the
 * screen and, with the zoom key, glides into the middle of the glass until the
 * tape fills the whole view.
 */
public final class ViewController {
	/** Field of view used when fully zoomed in (keeps the curved glass from looking stretched). */
	private static final float ZOOM_FOV = 50f;
	/** Camera distance from the glass when just sitting in front of it. */
	private static final double SEAT_DISTANCE = 1.05;

	private static @Nullable BlockPos target;
	private static Direction facing = Direction.NORTH;
	private static boolean leaving;
	private static boolean zoomWanted;
	/** 0 = player's own eyes, 1 = seated in front of the screen. */
	private static float seat;
	/** 0 = seated, 1 = fully zoomed into the screen. */
	private static float zoom;
	private static long lastNanos;
	private static Vec3 enterPos = Vec3.ZERO;
	private static float enterYaw, enterPitch;
	private static float baseFov = 70f;

	private ViewController() {
	}

	public static boolean isActive() {
		return target != null;
	}

	/** Eased zoom amount, used by the post shader. */
	public static float zoomAmount() {
		return isActive() ? smooth(zoom) * smooth(seat) : 0f;
	}

	public static void enter(BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		BlockState state = mc.level == null ? null : mc.level.getBlockState(pos);
		if (state == null || !(state.getBlock() instanceof CrtComputerBlock)) {
			return;
		}
		if (target == null) {
			seat = 0;
			zoom = 0;
			lastNanos = System.nanoTime();
		}
		target = pos.immutable();
		facing = state.getValue(CrtComputerBlock.FACING);
		leaving = false;
		zoomWanted = false;
		TapeLibrary.clear();
		mc.gameRenderer.setRenderBlockOutline(false);
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.translatable("message.argmod.view_hint",
					ArgModClient.ZOOM_KEY.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage()), true);
		}
	}

	public static void leave() {
		if (target != null) {
			leaving = true;
			zoomWanted = false;
		}
	}

	private static void finishLeaving() {
		target = null;
		leaving = false;
		seat = 0;
		zoom = 0;
		Minecraft.getInstance().gameRenderer.setRenderBlockOutline(true);
	}

	public static void toggleZoom() {
		if (target != null && !leaving) {
			zoomWanted = !zoomWanted;
		}
	}

	/** Client tick: keep the player still and watch for "stand up". */
	public static void tick(Minecraft mc) {
		if (target == null) {
			return;
		}
		if (mc.player == null || mc.level == null
				|| !(mc.level.getBlockState(target).getBlock() instanceof CrtComputerBlock)
				|| mc.player.position().distanceTo(Vec3.atCenterOf(target)) > 5.0) {
			finishLeaving();
			return;
		}
		facing = mc.level.getBlockState(target).getValue(CrtComputerBlock.FACING);
		if (mc.options.keyShift.isDown()) {
			leave();
		}
		mc.options.keyUp.setDown(false);
		mc.options.keyDown.setDown(false);
		mc.options.keyLeft.setDown(false);
		mc.options.keyRight.setDown(false);
		mc.options.keyJump.setDown(false);
	}

	private static float smooth(float x) {
		x = Mth.clamp(x, 0f, 1f);
		return x * x * (3 - 2 * x);
	}

	/** Advances the animations by real time, so they stay smooth at any frame rate. */
	private static void animate() {
		long now = System.nanoTime();
		float dt = Mth.clamp((now - lastNanos) / 1e9f, 0f, 0.1f);
		lastNanos = now;
		float seatGoal = leaving ? 0f : 1f;
		float zoomGoal = zoomWanted ? 1f : 0f;
		// zoom out first when leaving, then stand up
		if (leaving && zoom > 0.001f) {
			seatGoal = 1f;
		}
		seat = approach(seat, seatGoal, dt / 0.6f);
		zoom = approach(zoom, zoomGoal, dt / 0.9f);
		if (leaving && seat <= 0f && zoom <= 0f) {
			finishLeaving();
		}
	}

	private static float approach(float v, float goal, float step) {
		return v < goal ? Math.min(goal, v + step) : Math.max(goal, v - step);
	}

	/** Rotates a point given in block units of the north-facing model. */
	private static Vec3 local(double x, double y, double z) {
		return switch (facing) {
			case EAST -> new Vec3(1 - z, y, x);
			case SOUTH -> new Vec3(1 - x, y, 1 - z);
			case WEST -> new Vec3(z, y, 1 - x);
			default -> new Vec3(x, y, z);
		};
	}

	public interface CameraSink {
		void set(double x, double y, double z, float yRot, float xRot);
	}

	/**
	 * Called right after the camera has been placed at the player's eyes.
	 * Moves it to the screen when the player is sitting at a computer.
	 */
	public static void applyCamera(Vec3 eyePos, float eyeYaw, float eyePitch, CameraSink sink) {
		if (target == null) {
			return;
		}
		animate();
		if (target == null) {
			return;
		}
		if (seat <= 0f && !leaving) {
			enterPos = eyePos;
			enterYaw = eyeYaw;
			enterPitch = eyePitch;
		}
		Minecraft mc = Minecraft.getInstance();
		Vec3 origin = Vec3.atLowerCornerOf(target);
		// Screen centre on the glass edge plane, and the direction the screen faces.
		double cy = (ScreenRenderer.Y1 + ScreenRenderer.Y2) / 2 / 16.0;
		Vec3 edgeCentre = origin.add(local(0.5, cy, ScreenRenderer.Z_EDGE / 16.0));
		Vec3 out = local(0.5, 0, -1).subtract(local(0.5, 0, 0)).normalize();

		Vec3 seatPos = edgeCentre.add(out.scale(SEAT_DISTANCE));
		float aspect = mc.getWindow().getWidth() / (float) Math.max(1, mc.getWindow().getHeight());
		double halfW = (ScreenRenderer.X2 - ScreenRenderer.X1) / 32.0;
		double halfH = (ScreenRenderer.Y2 - ScreenRenderer.Y1) / 32.0;
		double tanV = Math.tan(Math.toRadians(ZOOM_FOV / 2));
		double fill = Math.min(halfW / (tanV * aspect), halfH / tanV) * 0.94;
		Vec3 zoomPos = edgeCentre.add(out.scale(fill));

		float yaw = (float) Math.toDegrees(Math.atan2(out.x, -out.z));  // looking back along -out
		float s = smooth(seat);
		float z = smooth(zoom);
		Vec3 screenPos = seatPos.lerp(zoomPos, z);
		Vec3 pos = enterPos.lerp(screenPos, s);
		float finalYaw = enterYaw + Mth.wrapDegrees(yaw - enterYaw) * s;
		float finalPitch = Mth.lerp(s, enterPitch, 0f);
		sink.set(pos.x, pos.y, pos.z, finalYaw, finalPitch);
	}

	public static float modifyFov(float fov) {
		if (target == null) {
			return fov;
		}
		baseFov = fov;
		float s = smooth(seat);
		float z = smooth(zoom);
		return Mth.lerp(z * s, fov, Math.min(fov, ZOOM_FOV));
	}
}
