package kr.rift.test;

import kr.rift.client.fx.Rain;
import kr.rift.street.Person;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** 비 오는 밤: 젖은 길에 번지는 불빛, 웅덩이, 우산 쓴 사람들. */
final class Rains {
	private static void at(ClientGameTestContext ctx, TestSingleplayerContext game, String name, double x, double y, double z, float yaw, float pitch) {
		game.getServer().runOnServer(s -> {
			var p = s.getPlayerList().getPlayers().getFirst();
			p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			p.teleportTo(p.level(), x, y, z, java.util.Set.of(), yaw, pitch, true);
		});
		ctx.waitTicks(50);
		ctx.runOnClient(mc -> mc.player.forceSetRotation(yaw, false, pitch, false));
		ctx.waitTicks(2);
		Shots.snapNow(ctx, name);
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode creative @a");
		ctx.runOnClient(mc -> {
			kr.rift.street.Street.on = true;
		});
		game.getServer().runOnServer(v -> {
			var p = v.getPlayerList().getPlayers().getFirst();
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
		game.getServer().runCommand("weather rain 1d");
		ctx.waitTicks(260);
		System.out.println("[비] " + ctx.computeOnClient(mc -> Rain.state()));
		at(ctx, game, "rain_corner", 7.6, 65.2, 7.6, 135, 2);
		System.out.println("[비] " + ctx.computeOnClient(mc -> Rain.state()));
		at(ctx, game, "rain_wide", 7.6, 67.6, 7.6, 135, 12);
		at(ctx, game, "rain_street", 2, 66.6, 20, 180, 3);
		at(ctx, game, "rain_walk", -6, 66, 24, 180, 4);
		// 가까이 지나가는 시민. 비를 맞는 자리면 우산을 편다
		Shots.check(ctx, "시민이 비를 맞는 자리에 있다", () -> !near().isEmpty());
		double[] c = ctx.computeOnClient(mc -> {
			Person p = near().getFirst();
			return new double[] {p.getX(), p.getY(), p.getZ(), p.getYRot()};
		});
		double a = Math.toRadians(c[3] + 25);
		game.getServer().runOnServer(s -> {
			var p = s.getPlayerList().getPlayers().getFirst();
			p.teleportTo(p.level(), c[0] - Math.sin(a) * 4.2, c[1] + 0.2, c[2] + Math.cos(a) * 4.2, java.util.Set.of(), (float) c[3] + 205, 2, true);
		});
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "rain_people");
		Shots.check(ctx, "젖은 길에 불빛이 비친다", () -> Rain.glints() > 5);
		game.getServer().runCommand("time set 5000");
		ctx.waitTicks(80);
		at(ctx, game, "rain_day", 7.6, 67.6, 7.6, 135, 12);
		game.getServer().runCommand("weather clear");
		ctx.waitTicks(150);
		Shots.check(ctx, "비가 그치면 젖은 바닥도 사라진다", () -> Rain.now() < 0.01F);
	}

	private static java.util.List<Person> near() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		return mc.level.getEntitiesOfClass(Person.class, mc.player.getBoundingBox().inflate(70), p -> Rain.wet(mc.level, p.getX(), p.getY(), p.getZ())).stream()
			.sorted(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(mc.player))).toList();
	}

	private Rains() {
	}
}
