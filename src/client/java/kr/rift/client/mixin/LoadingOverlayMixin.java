package kr.rift.client.mixin;

import kr.rift.client.hud.Arrival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 게임이 켜지는 동안의 화면. 글꼴도 그림도 아직 없어서 네모만으로 그린다. */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	@Final
	private boolean fadeIn;
	@Shadow
	private float currentProgress;

	@Shadow
	private float fadeOutAnim() {
		throw new AssertionError();
	}

	@Shadow
	private float fadeInAnim() {
		throw new AssertionError();
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void rift$boot(GuiGraphicsExtractor g, CallbackInfo ci) {
		float out = fadeOutAnim(), in = fadeIn ? Math.clamp(fadeInAnim(), 0.15F, 1) : 1, alpha = out >= 1 ? 1 - Math.clamp(out - 1, 0, 1) : in;
		if (out >= 1 || fadeIn) {
			var screen = minecraft.gui.screen();
			if (screen != null) {
				g.extractWithoutMouse(() -> screen.extractRenderStateWithTooltipAndSubtitles(g));
			} else {
				minecraft.gui.hud.extractDeferredSubtitles();
			}
			g.nextStratum();
		}
		Arrival.boot(g, currentProgress, alpha);
		ci.cancel();
	}
}
