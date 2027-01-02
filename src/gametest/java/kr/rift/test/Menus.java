package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.Keys;
import kr.rift.client.Prefs;
import kr.rift.client.hud.PauseMenu;
import kr.rift.client.hud.Screens;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** 일시정지와 설정을 마우스와 키로 다뤄 본다. */
final class Menus {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var in = ctx.getInput();
		game.getServer().runCommand("gamemode adventure @a");
		ctx.waitTicks(5);
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(4);
		Shots.check(ctx, "Esc 로 전용 화면이 열린다", () -> Minecraft.getInstance().gui.screen() instanceof PauseMenu);
		Shots.snapNow(ctx, "menu_settings");
		// 음량 막대를 끌어 반으로
		ctx.waitTicks(3);
		double[] bar = ctx.computeOnClient(mc -> Screens.locate(mc.gui.screen(), "master"));
		double unit = ctx.computeOnClient(mc -> mc.getWindow().getWidth() / 1344.0);
		in.setCursorPos(bar[0] + 90 * unit, bar[1]);
		ctx.waitTicks(1);
		in.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		in.setCursorPos(bar[0], bar[1]);
		ctx.waitTicks(2);
		in.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(1);
		Shots.check(ctx, "막대를 끌면 음량이 바뀐다", () -> Math.abs(Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER) - 0.5) < 0.02);
		in.setCursorPos(bar[0] + 60 * unit, bar[1]);
		ctx.waitTicks(2);
		Shots.check(ctx, "놓으면 따라오지 않는다", () -> Math.abs(Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER) - 0.5) < 0.02);
		Loots.click(ctx, "hud");
		Shots.check(ctx, "HUD 진하기", () -> Math.abs(Prefs.get().hud - 0.65) < 0.02);
		Loots.click(ctx, "bob.0");
		Shots.check(ctx, "고르는 단추", () -> !Minecraft.getInstance().options.bobView().get());
		in.pressKey(InputConstants.KEY_R);
		ctx.waitTicks(2);
		Shots.check(ctx, "R 로 기본값", () -> Prefs.get().hud == 1 && Minecraft.getInstance().options.bobView().get() && Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER) == 1);
		Loots.click(ctx, "tab.KEYS");
		Loots.click(ctx, "key.key.rift.ride");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "menu_keys");
		in.pressKey(InputConstants.KEY_J);
		ctx.waitTicks(2);
		Shots.check(ctx, "새 키로 바뀐다", () -> Keys.RIDE.getTranslatedKeyMessage().getString().equals("J"));
		in.pressKey(InputConstants.KEY_R);
		ctx.waitTicks(2);
		Shots.check(ctx, "키도 기본값으로", () -> Keys.RIDE.isDefault());
		Loots.click(ctx, "tab.AUDIO");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "menu_audio");
		Loots.click(ctx, "tab.VIDEO");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "menu_video");
		Loots.click(ctx, "exit");
		Shots.check(ctx, "나가기는 한 번 더 묻는다", () -> Minecraft.getInstance().gui.screen() instanceof PauseMenu);
		Loots.click(ctx, "home");
		ctx.waitTicks(2);
		Shots.check(ctx, "닫힌다", () -> Minecraft.getInstance().gui.screen() == null);
		Mobs.until(ctx, game, "시작 지점으로 간다", 40, p -> Math.hypot(p.getX() - 18, p.getZ() - 0.5) > 2);
	}

	private Menus() {
	}
}
