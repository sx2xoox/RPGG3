package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.Prefs;
import kr.rift.client.hud.PauseMenu;
import kr.rift.client.hud.StartScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.level.GameType;

/** 첫 화면에서 도시를 만들어 들어가고, 나왔다가 이어서 하고, 지운다. */
final class Titles {
	static void run(ClientGameTestContext ctx) {
		var in = ctx.getInput();
		ctx.runOnClient(mc -> Prefs.get().server = "");
		ctx.waitTicks(5);
		in.setCursorPos(600, 40);
		Shots.check(ctx, "전용 첫 화면", () -> Minecraft.getInstance().gui.screen() instanceof StartScreen);
		Shots.snapNow(ctx, "title");
		Loots.click(ctx, "settings");
		ctx.waitTicks(3);
		Shots.check(ctx, "설정이 열린다", () -> Minecraft.getInstance().gui.screen() instanceof PauseMenu);
		Shots.snapNow(ctx, "title_settings");
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(3);
		Loots.click(ctx, "start");
		ctx.waitTicks(3);
		Loots.click(ctx, "address");
		in.typeChars("127.0.0.1:1");
		ctx.waitTicks(3);
		Shots.check(ctx, "주소를 적는다", () -> Prefs.get().server.equals("127.0.0.1:1"));
		Shots.snapNow(ctx, "title_play");
		Loots.click(ctx, "connect");
		ctx.waitFor(mc -> mc.gui.screen() instanceof StartScreen, 400);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "title_failed");
		Loots.click(ctx, "close");
		ctx.runOnClient(mc -> Prefs.get().server = "");
		Loots.click(ctx, "start");
		ctx.waitTicks(3);
		Loots.click(ctx, "create");
		ctx.waitFor(mc -> mc.gui.screen() instanceof LevelLoadingScreen, 1200);
		Shots.snapNow(ctx, "title_loading");
		ctx.waitFor(mc -> mc.player != null && mc.gui.screen() == null, 4000);
		ctx.waitTicks(110);
		Shots.check(ctx, "모험 방식으로 시작한다", () -> Minecraft.getInstance().gameMode.getPlayerMode() == GameType.ADVENTURE);
		Shots.check(ctx, "도시에 들어왔다", () -> !Prefs.get().zone.isEmpty() && !Prefs.get().online);
		leave(ctx);
		Shots.check(ctx, "나오면 첫 화면", () -> Minecraft.getInstance().gui.screen() instanceof StartScreen);
		Loots.click(ctx, "continue");
		ctx.waitFor(mc -> mc.player != null && mc.gui.screen() == null, 4000);
		ctx.waitTicks(10);
		leave(ctx);
		Loots.click(ctx, "start");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "title_cities");
		Loots.click(ctx, "delete.0");
		ctx.waitTicks(2);
		Shots.check(ctx, "한 번 더 묻는다", () -> Minecraft.getInstance().getLevelSource().levelExists("rift_1"));
		Loots.click(ctx, "delete.0");
		ctx.waitTicks(5);
		Shots.check(ctx, "도시를 지운다", () -> !Minecraft.getInstance().getLevelSource().levelExists("rift_1"));
		Loots.click(ctx, "back");
		ctx.waitTicks(2);
	}

	private static void leave(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(4);
		Loots.click(ctx, "exit");
		ctx.waitTicks(2);
		Loots.click(ctx, "exit");
		// 시험 도구가 접속 종료를 한 박자 미뤄서, 게임이 띄운 첫 화면이 저장 화면에 덮인다. 게임이 하던 일을 다시 해 준다
		ctx.waitFor(mc -> mc.level == null && !mc.hasSingleplayerServer(), 2000);
		ctx.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		ctx.waitTicks(10);
	}

	private Titles() {
	}
}
