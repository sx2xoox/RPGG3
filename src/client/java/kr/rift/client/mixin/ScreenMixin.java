package kr.rift.client.mixin;

import kr.rift.client.hud.Arrival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 도시에 들어가는 동안 거치는 여러 화면을 한 장의 로딩 화면으로 이어 보인다. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
	private void rift$arrive(GuiGraphicsExtractor g, CallbackInfo ci) {
		Object me = this;
		if (me instanceof LevelLoadingScreen) {
			var t = ((LevelLoadingAccess) me).rift$tracker();
			Arrival.draw(g, t.hasProgress() ? 0.2F + 0.75F * t.serverProgress() : 0.9F, Minecraft.getInstance().level == null ? "도시를 짓는 중" : "주변을 불러오는 중");
		} else if (me instanceof ConnectScreen) {
			Arrival.draw(g, 0.15F, "서버에 접속하는 중 · ESC 를 누르면 취소합니다");
		} else if (me instanceof GenericMessageScreen || me instanceof ProgressScreen) {
			Arrival.message(g, ((Screen) me).getTitle());
		} else {
			Arrival.idle();
			return;
		}
		ci.cancel();
	}
}
