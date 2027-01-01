package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.Prefs;
import kr.rift.client.hud.MapScreen;
import kr.rift.ride.Garage;
import kr.rift.ride.Travel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/** 전체 지도를 끌고 당기고, 목적지를 찍고, 가 본 역으로 바로 간다. */
final class Maps {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static double[] place(ClientGameTestContext ctx, double x, double z) {
		return ctx.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).place(x, z));
	}

	private static void press(ClientGameTestContext ctx, double x, double z, int button) {
		ctx.waitTicks(3);
		double[] at = place(ctx, x, z);
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
		ctx.getInput().pressMouse(button);
		ctx.waitTicks(3);
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		ctx.runOnClient(mc -> Prefs.get().map = 0);
		in.resizeWindow(1280, 720);      // 잘라 그리는 영역은 창 크기를 따라간다
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @a 30.5 65 0.5 90 0");
		ctx.waitTicks(30);
		int here = Travel.all().stream().min(java.util.Comparator.comparingDouble(i -> Math.hypot(Travel.x(i) - 30, Travel.z(i)))).orElseThrow();
		Shots.check(ctx, "가까이 간 역을 기억한다", () -> ClientState.stations.contains(here));
		server.runOnServer(s -> {
			Travel.learn(me(s), 2);
			Travel.learn(me(s), 104);
			Garage.of(me(s)).money = 5000;
			Garage.sync(me(s));
		});
		in.pressKey(InputConstants.KEY_M);
		ctx.waitTicks(5);
		Shots.check(ctx, "M 으로 지도", () -> Minecraft.getInstance().gui.screen() instanceof MapScreen);
		in.setCursorPos(2, 2);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "map_open");
		Loots.click(ctx, "far");
		Loots.click(ctx, "far");
		Loots.click(ctx, "far");
		in.setCursorPos(2, 2);
		Shots.snapNow(ctx, "map_all");
		Loots.click(ctx, "near");
		press(ctx, -2060, 20, InputConstants.MOUSE_BUTTON_LEFT);
		Shots.snapNow(ctx, "map_port");
		Loots.click(ctx, "pin");
		Shots.check(ctx, "목적지를 정한다", () -> ClientState.pin != null);
		Loots.click(ctx, "pin");
		Shots.check(ctx, "목적지를 지운다", () -> ClientState.pin == null);
		Loots.click(ctx, "show.BOSS");
		Loots.click(ctx, "name.METRO");
		Shots.check(ctx, "표시를 끈다", () -> Prefs.get().map == (1 << 3 | 1 << 9));
		ctx.runOnClient(mc -> Prefs.get().map = 0);
		// 끌면 누른 땅이 커서를 따라온다
		double[] a = place(ctx, 400, 400);
		in.setCursorPos(a[0], a[1]);
		ctx.waitTicks(2);
		in.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(1);
		for (int i = 1; i <= 4; i++) {
			in.setCursorPos(a[0] + i * 6, a[1] - i * 3);
			ctx.waitTicks(1);
		}
		in.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		double[] b = place(ctx, 400, 400);
		Shots.check(ctx, "끌어서 옮긴다", () -> Math.abs(b[0] - a[0] - 24) < 3 && Math.abs(b[1] - a[1] + 12) < 3);
		Loots.click(ctx, "me");
		for (int i = 0; i < 3; i++) {
			Loots.click(ctx, "near");
		}
		press(ctx, Travel.x(2), Travel.z(2), InputConstants.MOUSE_BUTTON_LEFT);
		Shots.snapNow(ctx, "map_station");
		Loots.click(ctx, "go");
		ctx.waitTicks(20);
		server.runCommand("tp @a ~3 ~ ~");
		ctx.waitTicks(10);
		Shots.check(ctx, "움직이면 가지 않는다", () -> ClientState.purse.money == 5000 && Math.abs(Minecraft.getInstance().player.getX()) < 60);
		in.pressKey(InputConstants.KEY_M);
		ctx.waitTicks(4);
		press(ctx, Travel.x(2), Travel.z(2), InputConstants.MOUSE_BUTTON_LEFT);
		Loots.click(ctx, "go");
		ctx.waitTicks(Travel.WAIT + 30);
		Shots.check(ctx, "역 앞에 내린다", () -> ClientState.purse.money == 5000 - Travel.FARE && Math.hypot(Minecraft.getInstance().player.getX() - Travel.x(2), Minecraft.getInstance().player.getZ() - Travel.z(2)) < 70);
		game.getConnection().waitForChunksRender(true, 1200);
		Shots.snapNow(ctx, "map_arrive");
		// 오른쪽 단추로 목적지를 찍으면 길에서도 보인다
		in.pressKey(InputConstants.KEY_M);
		ctx.waitTicks(4);
		press(ctx, Travel.x(2) + 200, 3, InputConstants.MOUSE_BUTTON_RIGHT);
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(3);
		ctx.runOnClient(mc -> mc.player.setYRot(-90));
		ctx.waitTicks(3);
		Shots.check(ctx, "오른쪽 단추로 목적지", () -> ClientState.pin != null);
		Shots.snapNow(ctx, "map_pin");
		server.runOnServer(s -> me(s).teleportTo(Travel.x(2) + 200, 65, 3));
		ctx.waitTicks(8);
		Shots.check(ctx, "닿으면 사라진다", () -> ClientState.pin == null);
		in.resizeWindow(256, 144);
	}

	private Maps() {
	}
}
