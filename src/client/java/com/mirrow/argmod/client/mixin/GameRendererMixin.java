package com.mirrow.argmod.client.mixin;

import com.mirrow.argmod.client.PostFx;
import com.mirrow.argmod.client.ViewController;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Shadow
	@Final
	private List<Identifier> requestedPostEffects;

	@Inject(method = "update", at = @At("TAIL"))
	private void argmod$addVhsEffect(DeltaTracker deltaTracker, CallbackInfo ci) {
		PostFx.onUpdate(requestedPostEffects);
	}

	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void argmod$hideHand(CallbackInfo ci) {
		if (ViewController.isActive()) {
			ci.cancel();
		}
	}
}
