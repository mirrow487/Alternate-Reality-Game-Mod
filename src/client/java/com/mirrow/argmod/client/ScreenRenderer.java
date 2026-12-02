package com.mirrow.argmod.client;

import com.mirrow.argmod.block.CrtComputerBlock;
import com.mirrow.argmod.block.CrtComputerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the curved CRT glass. The glass is a grid whose middle bulges out of
 * the bezel opening while the edges sit flush, so it reads as a real tube.
 */
public class ScreenRenderer implements BlockEntityRenderer<CrtComputerBlockEntity, ScreenRenderer.State> {
	// Screen opening in model units (north-facing model).
	public static final float X1 = 2.5f, X2 = 13.5f, Y1 = 5.85f, Y2 = 14.15f;
	/** Depth of the glass edge and how far the middle bulges toward the viewer. */
	public static final float Z_EDGE = 2.25f, BULGE = 0.8f;
	private static final int NX = 22, NY = 16;
	private static final int FULL_BRIGHT = 15728880;

	public static class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		@Nullable Identifier texture;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CrtComputerBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.facing = be.getBlockState().getValue(CrtComputerBlock.FACING);
		state.texture = ScreenTextures.update(be, partialTicks);
	}

	/** Same rotation the blockstate applies to the model. */
	public static float modelYRot(Direction facing) {
		return switch (facing) {
			case EAST -> 90f;
			case SOUTH -> 180f;
			case WEST -> 270f;
			default -> 0f;
		};
	}

	public static float bulge(float nx, float ny) {
		return BULGE * (1 - nx * nx) * (1 - ny * ny);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.texture == null) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5f, 0f, 0.5f);
		poseStack.rotateDegrees(Axis.YP, -modelYRot(state.facing));
		poseStack.translate(-0.5f, 0f, -0.5f);
		poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);
		collector.submitCustomGeometry(poseStack, RenderTypes.text(state.texture), (pose, buffer) -> {
			for (int j = 0; j < NY; j++) {
				for (int i = 0; i < NX; i++) {
					quad(pose, buffer, i, j);
				}
			}
		});
		poseStack.popPose();
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int i, int j) {
		// u runs left->right as seen from the front, which is +x -> -x in model space.
		float u0 = i / (float) NX, u1 = (i + 1) / (float) NX;
		float v0 = j / (float) NY, v1 = (j + 1) / (float) NY;
		// front view: counter-clockwise from bottom-left
		vertex(pose, buffer, u0, v1);
		vertex(pose, buffer, u1, v1);
		vertex(pose, buffer, u1, v0);
		vertex(pose, buffer, u0, v0);
		// and the other winding, in case the render type culls back faces
		vertex(pose, buffer, u0, v0);
		vertex(pose, buffer, u1, v0);
		vertex(pose, buffer, u1, v1);
		vertex(pose, buffer, u0, v1);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float u, float v) {
		float x = X2 - u * (X2 - X1);
		float y = Y2 - v * (Y2 - Y1);
		float nx = u * 2 - 1, ny = v * 2 - 1;
		float z = Z_EDGE - bulge(nx, ny);
		buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setLight(FULL_BRIGHT);
	}

	@Override
	public int getViewDistance() {
		return 48;
	}
}
