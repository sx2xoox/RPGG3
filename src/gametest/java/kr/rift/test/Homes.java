package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.hud.DoorScreen;
import kr.rift.client.hud.HomeScreen;
import kr.rift.client.hud.MapScreen;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;
import kr.rift.home.Den;
import kr.rift.home.Home;
import kr.rift.ride.Garage;
import kr.rift.ride.Travel;
import kr.rift.world.Flats;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/** 공동 현관에서 집에 들어가, 장비를 보관하고 걸고, 쉬고, 나온다. */
final class Homes {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void face(ClientGameTestContext ctx, BlockPos b) {
		ctx.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(b)));
		ctx.waitTicks(4);
	}

	private static void stand(ClientGameTestContext ctx, TestSingleplayerContext game, Flats.Flat f, int a, int d) {
		Vec3 v = Vec3.atBottomCenterOf(f.at(a, d, 0));
		game.getServer().runCommand("tp @a " + v.x + " " + v.y + " " + v.z);
		ctx.waitTicks(8);
	}

	private static int shown() {
		var mc = Minecraft.getInstance();
		return mc.level.getEntitiesOfClass(Display.ItemDisplay.class, mc.player.getBoundingBox().inflate(12)).size();
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		in.resizeWindow(1280, 720);
		server.runCommand("gamemode adventure @a");
		server.runOnServer(s -> {
			ServerPlayer p = me(s);
			Loadout l = Armory.of(p);
			for (int i = 0; i < 12; i++) {
				l.add(new Gear(l.nextId++, Slot.values()[i % 6], 3 + i % 3, Grade.values()[1 + i % 4], 0.5F, List.of(), null, i % 4, false));
			}
			Armory.refresh(p);
			Garage.of(p).money = 300_000;
			Garage.sync(p);
			Home.sync(p);
		});
		ctx.waitTicks(5);
		int id = ctx.computeOnClient(mc -> ClientState.den.flat);
		Shots.check(ctx, "집이 생긴다", () -> id >= 0);
		Flats.Flat f = Flats.all().get(id);
		System.out.println("[집] " + Flats.all().size() + "채, " + f);
		server.runCommand("tp @a " + f.street().x + " 65 " + f.street().z + " 0 0");
		ctx.waitTicks(40);
		game.getConnection().waitForChunksRender(true, 1200);
		BlockPos phone = BlockPos.containing(f.doorX() - 2, 66, f.doorZ() + 2.6);
		face(ctx, phone);
		Shots.snapNow(ctx, "home_street");
		in.pressKey(o -> o.keyUse);
		ctx.waitTicks(8);
		Shots.check(ctx, "인터폰이 열린다", () -> Minecraft.getInstance().gui.screen() instanceof DoorScreen);
		in.setCursorPos(2, 2);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "home_doors");
		Loots.click(ctx, "enter." + id);
		ctx.waitTicks(15);
		Shots.check(ctx, "집 안에 선다", () -> Flats.at(Minecraft.getInstance().player.position()) == id && ClientState.den.seen);
		game.getConnection().waitForChunksRender(true, 1200);
		// 보관하고, 걸고, 내리고, 꺼낸다
		stand(ctx, game, f, 2, 5);
		face(ctx, f.at(0, 5, 1));
		Shots.snapNow(ctx, "home_rack_empty");
		in.pressKey(o -> o.keyUse);
		ctx.waitTicks(4);
		Shots.check(ctx, "진열대를 누르면 보관 화면", () -> Minecraft.getInstance().gui.screen() instanceof HomeScreen);
		int[] ids = ctx.computeOnClient(mc -> ClientState.kit.bag.stream().mapToInt(Gear::id).toArray());
		Loots.click(ctx, "bag." + ids[0]);
		Loots.click(ctx, "move");
		ctx.waitTicks(3);
		Shots.check(ctx, "보관함에 들어갔다", () -> ClientState.den.chest.size() == 1 && ClientState.kit.bag.size() == ids.length - 1);
		Loots.click(ctx, "move");
		ctx.waitTicks(3);
		Shots.check(ctx, "가방으로 돌아왔다", () -> ClientState.den.chest.isEmpty() && ClientState.kit.bag.size() == ids.length);
		for (int i = 0; i < 6; i++) {
			Loots.click(ctx, "bag." + ids[i]);
			Loots.click(ctx, "show");
			ctx.waitTicks(3);
		}
		Shots.check(ctx, "여섯 자리에 걸렸다", () -> ClientState.den.shown.size() == 6);
		Loots.click(ctx, "bag." + ids[7]);
		Loots.click(ctx, "move");
		Loots.click(ctx, "bag." + ids[9]);
		Loots.click(ctx, "move");
		Loots.click(ctx, "grow");
		ctx.waitTicks(4);
		Shots.check(ctx, "돈을 내고 늘린다", () -> ClientState.den.size == Den.START + Den.STEP && ClientState.purse.money == 240_000);
		Loots.click(ctx, "door.2");
		ctx.waitTicks(4);
		Shots.check(ctx, "문을 모두에게 연다", () -> ClientState.den.door == Den.ANYONE);
		in.setCursorPos(2, 2);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "home_store");
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(12);
		Shots.check(ctx, "벽에 여섯 점이 걸려 있다", () -> shown() == 6);
		Shots.snapNow(ctx, "home_rack");
		// 쉬면 체력이 차고 일어날 곳이 바뀐다
		server.runOnServer(s -> me(s).setHealth(5));
		stand(ctx, game, f, 4, 2);
		face(ctx, f.at(5, 1, 0));
		in.pressKey(o -> o.keyUse);
		ctx.waitTicks(6);
		Shots.check(ctx, "쉬면 체력이 찬다", () -> ClientState.den.wake && Minecraft.getInstance().player.getHealth() > 15);
		// 방 전체
		in.pressKey(InputConstants.KEY_F1);
		stand(ctx, game, f, 6, 7);
		stand(ctx, game, f, 5, 7);
		ctx.runOnClient(mc -> {
			mc.player.setYRot(f.look());
			mc.player.setXRot(6);
		});
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "home_room");
		stand(ctx, game, f, 4, 6);
		ctx.runOnClient(mc -> {
			mc.player.setYRot(0);
			mc.player.setXRot(2);
		});
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "home_window");
		stand(ctx, game, f, 2, 2);
		face(ctx, f.at(6, 7, 1));
		Shots.snapNow(ctx, "home_back");
		in.pressKey(InputConstants.KEY_F1);
		// 나가면 진열품은 치워지고, 쓰러지면 집에서 일어난다
		stand(ctx, game, f, 5, 6);
		face(ctx, f.at(6, 6, 0));
		in.pressKey(o -> o.keyUse);
		ctx.waitTicks(12);
		Shots.check(ctx, "길로 나온다", () -> Minecraft.getInstance().player.position().distanceTo(f.street()) < 2);
		Shots.check(ctx, "빈집에는 진열품을 두지 않는다", () -> game.getServer() != null && shown() == 0);
		server.runCommand("tp @a 30.5 65 0.5 90 0");
		ctx.waitTicks(20);
		in.pressKey(InputConstants.KEY_M);
		ctx.waitTicks(4);
		double[] at = ctx.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).place(f.doorX(), f.doorZ()));
		in.setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
		in.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "home_map");
		Loots.click(ctx, "go");
		ctx.waitTicks(Travel.WAIT + 25);
		Shots.check(ctx, "지도에서 집으로", () -> Flats.at(Minecraft.getInstance().player.position()) == id);
		// 밖에서 본 동
		server.runCommand("gamemode spectator @a");
		server.runCommand("tp @a " + (f.x0() + 3) + " " + (f.y() + 4) + " " + (f.z0() + 24) + " 180 12");
		in.pressKey(InputConstants.KEY_F1);
		ctx.waitTicks(30);
		game.getConnection().waitForChunksRender(true, 1200);
		Shots.snapNow(ctx, "home_outside");
		in.pressKey(InputConstants.KEY_F1);
		in.resizeWindow(256, 144);
	}

	private Homes() {
	}
}
