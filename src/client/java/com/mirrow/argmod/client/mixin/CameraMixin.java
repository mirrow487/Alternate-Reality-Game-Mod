package com.mirrow.argmod.client.mixin;

import com.mirrow.argmod.client.ViewController;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@Shadow
	public abstract Vec3 position();

	@Shadow
	public abstract float xRot();

	@Shadow
	public abstract float yRot();

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void argmod$sitAtComputer(float partialTicks, CallbackInfo ci) {
		if (ViewController.isActive()) {
			ViewController.applyCamera(position(), yRot(), xRot(), (x, y, z, yaw, pitch) -> {
				setRotation(yaw, pitch);
				setPosition(x, y, z);
			});
		}
	}

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void argmod$zoomFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
		if (ViewController.isActive()) {
			cir.setReturnValue(ViewController.modifyFov(cir.getReturnValueF()));
		}
	}
}
