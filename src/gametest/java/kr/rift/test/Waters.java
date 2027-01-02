package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import kr.rift.client.ClientState;
import kr.rift.ride.FerrySeat;
import kr.rift.ride.Garage;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import kr.rift.world.Ferry;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 선착장에서 제트스키를 부르고 달리고, 유람선을 타고 다음 선착장에 내린다. */
final class Waters {
	private final ClientGameTestContext ctx;
	private final TestSingleplayerContext game;

	Waters(ClientGameTestContext ctx, TestSingleplayerContext game) {
		this.ctx = ctx;
		this.game = game;
	}

	private static ServerPlayer me(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private void go(Vec3 at, float yaw, float pitch) {
		game.getServer().runOnServer(s -> me(s).teleportTo(s.overworld(), at.x, at.y, at.z, Set.of(), yaw, pitch, true));
	}

	private void turn(float yaw, float pitch) {
		ctx.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
		ctx.waitTicks(3);
	}

	/** 이 선착장에 배가 막 닿은 때로 시각을 옮긴다. */
	private void dock(int pier, int dir) {
		game.getServer().runOnServer(s -> {
			long t = s.overworld().getGameTime();
			double wait = Ferry.wait(pier, dir, t);
			long skip = (long) (wait > 40 ? wait - 30 : wait + Ferry.LAP / Ferry.BOATS - 30);
			((net.minecraft.world.level.storage.ServerLevelData) s.overworld().getLevelData()).setGameTime(t + skip);
		});
	}

	/** 타고 있는 것을 사람째 북쪽을 보게 옮긴다. */
	private void place(double x, double z) {
		game.getServer().runOnServer(s -> me(s).getVehicle().teleportTo(s.overworld(), x, Ferry.SURFACE - 0.24, z, Set.of(), 180, 0, true));
		ctx.waitTicks(8);
		ctx.runOnClient(mc -> {
			Vehicle v = Vehicle.driven(mc.player);
			v.speed = 0;
			v.setYRot(180);
			mc.player.setYRot(180);
		});
	}

	void ski() {
		var in = ctx.getInput();
		Ferry.Pier p = Ferry.PIERS.get(2);
		game.getServer().runCommand("gamemode adventure @a");
		go(new Vec3(p.x() + 30, 74, p.edge() + 26), 125, 22);
		ctx.waitTicks(20);
		game.getServer().runCommand("gamemode spectator @a");
		go(new Vec3(p.x() + 30, 70, p.edge() + 20), 132, 14);
		ctx.waitTicks(20);
		game.getConnection().waitForChunksRender(true, 2400);
		Shots.snapNow(ctx, "water_pier");
		go(new Vec3(p.x() - 30, 66, p.edge() + 12), 245, 8);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "water_pier_b");
		game.getServer().runCommand("gamemode adventure @a");
		game.getServer().runOnServer(s -> {
			Garage.give(me(s), Ride.BIKE);
			Garage.give(me(s), Ride.JETSKI);
		});
		go(new Vec3(p.x() - 30.5, 65, p.edge() - 50), 0, 10);
		ctx.waitTicks(10);
		in.pressKey(InputConstants.KEY_H);
		Mobs.until(ctx, game, "뭍에서는 바이크를 부른다", 8, q -> Garage.out(q) != null && Garage.out(q).ride == Ride.BIKE);
		go(new Vec3(p.x() + 19.5, 62.1, p.edge() - 2.5), 0, 20);
		ctx.waitTicks(12);
		in.pressKey(InputConstants.KEY_H);
		Mobs.until(ctx, game, "물가에서는 제트스키를 부른다", 8, q -> Garage.out(q) != null && Garage.out(q).ride == Ride.JETSKI);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "water_called");
		Mobs.until(ctx, game, "물 위에 떠 있다", 5, q -> Math.abs(Garage.out(q).getY() - (Ferry.SURFACE - 0.24)) < 0.15);
		Vec3 at = game.getServer().computeOnServer(s -> Garage.out(me(s)).position());
		ctx.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0, 0.7, 0)));
		ctx.waitTicks(2);
		in.pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		Mobs.until(ctx, game, "오른쪽 클릭으로 탄다", 10, q -> Vehicle.driven(q) != null);
		ctx.waitTicks(5);
		ctx.runOnClient(mc -> {
			Vehicle v = Vehicle.driven(mc.player);
			v.setYRot(285);
			v.setPos(p.x() - 20, v.getY(), p.edge() + 34);
			mc.player.setYRot(285);
			mc.player.setXRot(12);
		});
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(36);
		Shots.snapNow(ctx, "water_run");
		Shots.check(ctx, "속도가 붙는다", () -> Vehicle.driven(net.minecraft.client.Minecraft.getInstance().player).speed > 1);
		turn(50, 8);
		ctx.waitTicks(8);
		Shots.snapNow(ctx, "water_side");
		turn(140, 12);
		Shots.snapNow(ctx, "water_front");
		in.pressKey(InputConstants.KEY_Q);
		in.holdKey(InputConstants.KEY_D);
		turn(0, 30);
		ctx.waitTicks(14);
		Shots.snapNow(ctx, "water_turn");
		in.releaseKey(InputConstants.KEY_D);
		Mobs.until(ctx, game, "계속 물 위에 있다", 3, q -> Vehicle.driven(q) != null && Math.abs(Vehicle.driven(q).getY() - Ferry.SURFACE) < 0.8);
		in.releaseKey(InputConstants.KEY_W);
		in.holdKey(InputConstants.KEY_SPACE);
		ctx.waitTicks(80);
		in.releaseKey(InputConstants.KEY_SPACE);
		// 부두를 들이받아도 뚫고 들어가지 않는다
		place(p.x() - 6, p.edge() + 24);
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(45);
		in.releaseKey(InputConstants.KEY_W);
		Mobs.until(ctx, game, "부두 앞에서 멈춘다", 5, q -> q.getZ() > p.edge() + 1 && Vehicle.driven(q) != null);
		place(p.x() - 6, p.edge() + 3);
		ctx.waitTicks(20);
		in.holdKey(InputConstants.KEY_LSHIFT);
		Mobs.until(ctx, game, "부두 위로 내린다", 8, q -> !q.isPassenger() && q.getY() > 61.4);
		in.releaseKey(InputConstants.KEY_LSHIFT);
		in.pressKey(InputConstants.KEY_H);
		Mobs.until(ctx, game, "옆에서 H 를 누르면 돌려보낸다", 8, q -> Garage.out(q) == null);
	}

	void ferry() {
		var in = ctx.getInput();
		Ferry.Pier p = Ferry.PIERS.get(2);
		game.getServer().runCommand("gamemode spectator @a");
		go(new Vec3(p.x() + 34, 68, p.edge() + 24), 128, 8);
		ctx.waitTicks(10);
		dock(2, 1);
		ctx.waitTicks(60);
		game.getConnection().waitForChunksRender(true, 2400);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "water_ferry");
		go(new Vec3(p.x() - 16, 63.5, p.edge() - 8), 300, 4);
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "water_docked");
		game.getServer().runCommand("gamemode adventure @a");
		go(p.quay(), 0, 0);
		ctx.waitTicks(6);
		game.getServer().runOnServer(s -> {
			Garage.of(me(s)).money = 1000;
			Garage.sync(me(s));
		});
		dock(2, 1);
		go(p.gangway(), 0, 0);
		ctx.waitTicks(70);
		Shots.check(ctx, "뱃삯이 모자라면 못 탄다", () -> ClientState.tip.contains("뱃삯") && !net.minecraft.client.Minecraft.getInstance().player.isPassenger());
		game.getServer().runOnServer(s -> {
			Garage.of(me(s)).money = 50_000;
			Garage.sync(me(s));
		});
		Mobs.until(ctx, game, "배다리에서 배에 오른다", 10, q -> q.getVehicle() instanceof FerrySeat);
		Shots.check(ctx, "뱃삯을 낸다", () -> true);
		Mobs.until(ctx, game, "48,000원이 남는다", 3, q -> Garage.of(q).money == 48_000);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "water_seat");
		Mobs.until(ctx, game, "배가 떠난다", 260, q -> q.getX() > p.x() + 40);
		ctx.waitTicks(60);
		turn(60, 12);
		Shots.snapNow(ctx, "water_sail");
		in.holdKeyFor(InputConstants.KEY_LSHIFT, 4);
		Mobs.until(ctx, game, "내리겠다고 알린다", 4, q -> ((FerrySeat) q.getVehicle()).want());
		dock(3, 1);
		Mobs.until(ctx, game, "다음 선착장에 내린다", 140, q -> !q.isPassenger() && q.position().distanceTo(Ferry.PIERS.get(3).quay()) < 2);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "water_arrive");
	}
}
