package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.hud.DeliveryScreen;
import kr.rift.net.Packets;
import kr.rift.parcel.Cargo;
import kr.rift.parcel.Delivery;
import kr.rift.parcel.Order;
import kr.rift.ride.Garage;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/** 배달: 주문을 골라 짐을 싣고, 부딪혀 보고, 제때 내려 준다. */
final class Parcels {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		server.runOnServer(s -> Garage.give(s.getPlayerList().getPlayers().getFirst(), Ride.BIKE));
		server.runCommand("weather rain");
		ctx.waitTicks(20);
		ctx.getInput().pressKey(InputConstants.KEY_H);
		ctx.waitTicks(20);
		Shots.check(ctx, "바이크가 나왔다", () -> bike() != null);
		ctx.getInput().pressKey(InputConstants.KEY_TAB);
		ctx.waitTicks(4);
		Loots.click(ctx, "tab.배달");
		ctx.waitTicks(6);
		Shots.check(ctx, "배달 화면에 주문이 네 건 있다", () -> Minecraft.getInstance().gui.screen() instanceof DeliveryScreen && ClientState.route.board.size() == Delivery.ORDERS);
		// 그림을 비교하기 좋게 성질이 다른 물건으로 맞춘다
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			var b = Delivery.of(p).board;
			Cargo[] c = {Cargo.SAMPLE, Cargo.MEDICINE, Cargo.PARTS, Cargo.CAKE};
			for (int i = 0; i < 4; i++) {
				b.set(i, new Order(c[i], b.get(i).from(), b.get(i).to()));
			}
			Delivery.sync(p);
		});
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "parcel_board");
		Loots.click(ctx, "order.3");
		Loots.click(ctx, "take");
		ctx.waitTicks(4);
		ctx.runOnClient(mc -> System.out.println("주문 상태 " + ClientState.route.now + " 실음 " + ClientState.route.loaded + " 화면 " + mc.gui.screen() + " 판 " + ClientState.route.board));
		server.runOnServer(s -> System.out.println("서버 상태 " + Delivery.of(s.getPlayerList().getPlayers().getFirst()).now));
		Shots.check(ctx, "케이크 주문을 받았다", () -> ClientState.route.now != null && ClientState.route.now.cargo() == Cargo.CAKE && !ClientState.route.loaded && Minecraft.getInstance().gui.screen() == null);
		Order o = ctx.computeOnClient(mc -> ClientState.route.now);
		server.runCommand("tp @a " + (o.from().x() + 9) + " 65 " + o.from().z() + " 90 12");
		ctx.waitTicks(100);
		Shots.snapNow(ctx, "parcel_pickup");
		server.runCommand("tp @a " + (o.from().x() + 3) + " 65 " + o.from().z() + " 90 8");
		ctx.waitTicks(4);
		Shots.check(ctx, "가까이 서면 짐을 싣는다", () -> ClientState.route.loaded);
		ctx.getInput().pressKey(InputConstants.KEY_H);
		ctx.waitTicks(16);
		Shots.check(ctx, "바이크에 짐칸이 얹혔다", () -> bike() != null && bike().load() == 1);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.startRiding(Garage.out(p));
		});
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "parcel_ride");
		ctx.runOnClient(mc -> ClientPlayNetworking.send(new Packets.Parcel(Delivery.HIT, 60)));
		ctx.waitTicks(4);
		Shots.check(ctx, "부딪히면 깨지기 쉬운 짐이 상한다", () -> ClientState.route.cond == 80);
		ctx.runOnClient(mc -> mc.gui.setScreen(new DeliveryScreen()));
		ctx.waitTicks(6);
		Shots.snapNow(ctx, "parcel_now");
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().stopRiding());
		ctx.waitTicks(3);
		long money = ctx.computeOnClient(mc -> ClientState.purse.money);
		server.runCommand("tp @a " + (o.to().x() + 2) + " 65 " + o.to().z() + " 90 8");
		ctx.waitTicks(8);
		Shots.check(ctx, "내려 주면 상한 만큼 깎인 돈을 받는다", () -> ClientState.route.now == null && ClientState.purse.money == money + o.paid(80, 0) && ClientState.route.done == 1);
		ctx.runOnClient(mc -> mc.gui.setScreen(new DeliveryScreen()));
		ctx.waitTicks(4);
		Loots.click(ctx, "tab.PAST");
		Shots.snapNow(ctx, "parcel_past");
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		server.runCommand("weather clear");
	}

	private static Vehicle bike() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level.getEntitiesOfClass(Vehicle.class, mc.player.getBoundingBox().inflate(12)).stream().findFirst().orElse(null);
	}

	private Parcels() {
	}
}
