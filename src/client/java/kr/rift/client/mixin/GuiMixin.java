package kr.rift.client.mixin;

import kr.rift.client.hud.FallenScreen;
import kr.rift.client.hud.PauseMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 쓰러졌을 때와 일시정지에서 원래 화면 대신 직접 그린 화면을 띄운다. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen rift$fallen(Screen to) {
		Minecraft mc = Minecraft.getInstance();
		boolean dead = mc.level != null && mc.player != null && mc.player.isDeadOrDying() && mc.player.shouldShowDeathScreen();
		if (to instanceof PauseScreen p && p.showsPauseMenu()) {
			return new PauseMenu();
		}
		return to instanceof DeathScreen || to == null && dead ? new FallenScreen() : to;
	}
}
