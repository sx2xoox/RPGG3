package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.fx.Sounds;
import kr.rift.ride.MetroSeat;
import kr.rift.world.Metro;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** 출입구에서 걸어 내려가 지하철을 타고 다음 역에서 내린다. */
final class Transits {
	private static final Metro.Line ONE = Metro.LINES.get(0), TWO = Metro.LINES.get(1);

	private static void turn(ClientGameTestContext ctx, float yaw, float pitch) {
		ctx.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
	}

	private static void shot(ClientGameTestContext ctx, TestSingleplayerContext game, String name, double x, double y, double z, float yaw, float pitch) {
		game.getServer().runCommand("tp @p " + x + " " + y + " " + z + " " + yaw + " " + pitch);
		ctx.waitTicks(4);
		game.getConnection().waitForChunksRender(true, 1200);
		Shots.snapNow(ctx, name);
	}

	/** 게임 시각을 이 역에 열차가 들어온 뒤 u 틱으로 맞춘다. */
	private static void time(ClientGameTestContext ctx, TestSingleplayerContext game, Metro.Line l, int dir, int k, int u) {
		game.getServer().runOnServer(s -> {
			long now = s.overworld().getGameTime();
			double d = (u - Metro.since(l, dir, k, now) + Metro.HEADWAY * 2) % Metro.HEADWAY;
			s.getWorldData().overworldData().setGameTime(now + Math.round(d));
		});
		ctx.waitTicks(25);
	}

	/** 사진: 거리의 출입구, 대합실, 승강장. */
	static void look(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode spectator @a");
		shot(ctx, game, "metro_exit", 13.5, 66, 1.5, -145, 2);
		shot(ctx, game, "metro_exit2", 25, 68, 3, 160, 12);
		shot(ctx, game, "metro_hall", 28.5, 58.3, 5.5, -115, 6);
		time(ctx, game, ONE, 1, 3, 60);
		shot(ctx, game, "metro_platform", 21, 52.6, -2.5, -62, 8);
		shot(ctx, game, "metro_platform2", 55, 51.6, -1.5, 70, 2);
		shot(ctx, game, "metro_doors", 36, 51.3, 1, 0, 4);
		shot(ctx, game, "metro_escalator", 44, 51.3, 3.2, 100, -8);
		time(ctx, game, TWO, 1, 4, 60);
		shot(ctx, game, "metro_deep", 2.5, 38, -14, 150, -4);
		shot(ctx, game, "metro_deep_top", -0.5, 59, -40, 0, 30);
	}

	static void ride(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		// 출입구 1: 길 북쪽 보도, 역 가운데에서 서쪽 끝
		server.runCommand("tp @p 18.5 65 -6.5 270 0");
		ctx.waitTicks(10);
		game.getConnection().waitForChunksRender(true, 1200);
		in.holdKey(InputConstants.KEY_W);
		Mobs.until(ctx, game, "계단으로 대합실까지 걸어 내려간다", 70, p -> p.getX() > 28 && Math.abs(p.getY() - 58) < 0.1);
		in.releaseKey(InputConstants.KEY_W);
		// 개찰구를 지나 내려가는 에스컬레이터에 서 있는다
		server.runCommand("tp @p 29.5 58 0.5 270 0");
		ctx.waitTicks(5);
		in.holdKey(InputConstants.KEY_W);
		Mobs.until(ctx, game, "개찰구를 지난다", 40, p -> p.getX() > 32);
		in.releaseKey(InputConstants.KEY_W);
		server.runCommand("tp @p 32.5 58 1.5 270 0");
		ctx.waitTicks(4);
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(8);
		in.releaseKey(InputConstants.KEY_W);
		Mobs.until(ctx, game, "서 있어도 에스컬레이터가 내려다 준다", 120, p -> Math.abs(p.getY() - 51) < 0.1);
		server.runCommand("tp @p 41.5 51 -1.5 90 0");
		ctx.waitTicks(5);
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(12);
		in.releaseKey(InputConstants.KEY_W);
		Mobs.until(ctx, game, "올라가는 에스컬레이터", 140, p -> p.getY() > 57.9);

		time(ctx, game, ONE, 1, 3, Metro.HEADWAY - 130);
		server.runCommand("tp @p 36 51 2.5 0 0");
		ctx.waitTicks(5);
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "metro_wait");
		Mobs.until(ctx, game, "닫힌 문은 막혀 있다", 1, p -> p.getZ() < 4.5 && p.getVehicle() == null);
		Mobs.until(ctx, game, "문이 열리면 걸어 들어가 앉는다", 220, p -> p.getVehicle() instanceof MetroSeat);
		in.releaseKey(InputConstants.KEY_W);
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "metro_seat");
		Mobs.until(ctx, game, "열차가 달린다", 400, p -> p.getX() > 150);
		Shots.snapNow(ctx, "metro_run");
		turn(ctx, 90, 5);
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "metro_car");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		turn(ctx, 160, 10);
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "metro_sit");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		double gap = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getX()) - ctx.computeOnClient(mc -> mc.player.getX());
		Shots.check(ctx, "서버와 화면의 자리가 같다(" + gap + ")", () -> Math.abs(gap) < 2.7);
		in.holdKey(InputConstants.KEY_LSHIFT);
		ctx.waitTicks(3);
		in.releaseKey(InputConstants.KEY_LSHIFT);
		ctx.waitTicks(3);
		Shots.check(ctx, "달리는 중에는 내리기를 예약만 한다", () -> Minecraft.getInstance().player.getVehicle() instanceof MetroSeat m && m.want());
		Shots.snapNow(ctx, "metro_want");
		Mobs.until(ctx, game, "다음 역 승강장에 내린다", 700, p -> p.getVehicle() == null && Math.abs(p.getX() - 468) < 24 && Math.abs(p.getZ()) < 4 && Math.abs(p.getY() - 51) < 0.1);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "metro_off");
		Shots.check(ctx, "문 소리와 도착 소리", () -> Sounds.PLAYED.getOrDefault("train_open", 0) > 0 && Sounds.PLAYED.getOrDefault("train_in", 0) > 0);
		server.runCommand("tp @p 700 51 7");
		Mobs.until(ctx, game, "선로에 떨어지면 승강장으로 돌아온다", 10, p -> Math.abs(p.getZ()) < 4 && ONE.station(p.getX()) == 4);
	}

	private Transits() {
	}
}
