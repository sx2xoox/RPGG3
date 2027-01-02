package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.hud.OutfitScreen;
import kr.rift.gear.Armory;
import kr.rift.gear.Grade;
import kr.rift.gear.Slot;
import kr.rift.wear.Outfit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** 옷을 골라 입고, 3인칭 앞뒤와 1인칭 팔을 본다. */
final class Outfits {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @a 18 65 0.5 90 8");
		in.resizeWindow(1280, 720);
		ctx.waitTicks(20);
		in.pressKey(InputConstants.KEY_I);
		ctx.waitTicks(4);
		Loots.click(ctx, "outfit");
		ctx.waitTicks(3);
		Shots.check(ctx, "복장 화면이 열린다", () -> Minecraft.getInstance().gui.screen() instanceof OutfitScreen);
		for (Outfit o : Outfit.CLOTHES) {
			Loots.click(ctx, "wear." + o.name());
			ctx.waitTicks(3);
			Shots.snapNow(ctx, "outfit_menu_" + o.ordinal());
			if (Outfit.clothes(ctx.computeOnClient(mc -> mc.player)) != o) {
				Loots.click(ctx, "wear");
				ctx.waitTicks(5);
			}
			Shots.check(ctx, o.ko + " 을 입는다", () -> Outfit.clothes(Minecraft.getInstance().player) == o);
			Outfit there = server.computeOnServer(s -> Outfit.clothes(s.getPlayerList().getPlayers().getFirst()));
			Shots.check(ctx, "서버도 안다", () -> there == o);
			in.pressKey(InputConstants.KEY_ESCAPE);
			ctx.waitTicks(3);
			for (CameraType c : CameraType.values()) {
				ctx.runOnClient(mc -> mc.options.setCameraType(c));
				in.holdKey(InputConstants.KEY_W);
				ctx.waitTicks(c == CameraType.FIRST_PERSON ? 2 : 9);
				in.releaseKey(InputConstants.KEY_W);
				Shots.snapNow(ctx, "outfit_" + o.ordinal() + "_" + c.ordinal());
			}
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			server.runCommand("tp @a 18 65 0.5 90 8");
			ctx.runOnClient(mc -> mc.gui.setScreen(new OutfitScreen()));
			ctx.waitTicks(3);
		}
		suits(ctx, game);
		in.pressKey(InputConstants.KEY_ESCAPE);
		in.resizeWindow(256, 144);
		ctx.waitTicks(3);
	}

	/** 조끼 등급마다 전투복이 바뀌고, 감추면 고른 옷으로 돌아온다. */
	private static void suits(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		for (Grade g : new Grade[] {Grade.FINE, Grade.RARE, Grade.EPIC, Grade.LEGEND}) {
			Outfit want = Outfit.by(g);
			server.runOnServer(s -> {
				var p = s.getPlayerList().getPlayers().getFirst();
				Armory.of(p).worn.put(Slot.VEST, kr.rift.gear.Loot.roll(9000 + g.ordinal(), Slot.VEST, 4, g, new java.util.Random(7)));
				Armory.refresh(p);
			});
			ctx.waitTicks(14);
			Shots.check(ctx, want.ko + " 을 갖춘다", () -> Outfit.of(Minecraft.getInstance().player) == want);
			ctx.runOnClient(mc -> mc.gui.setScreen(new OutfitScreen()));
			ctx.waitTicks(3);
			Shots.snapNow(ctx, "suit_menu_" + want.art);
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			for (CameraType c : CameraType.values()) {
				ctx.runOnClient(mc -> mc.options.setCameraType(c));
				ctx.waitTicks(4);
				Shots.snapNow(ctx, "suit_" + want.art + "_" + c.ordinal());
			}
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new OutfitScreen()));
		ctx.waitTicks(3);
		Loots.click(ctx, "suit");
		ctx.waitTicks(6);
		Shots.check(ctx, "감추면 고른 옷이 보인다", () -> Outfit.of(Minecraft.getInstance().player) == Outfit.LEATHER);
		Loots.click(ctx, "suit");
		ctx.waitTicks(6);
		Shots.check(ctx, "다시 드러낸다", () -> Outfit.of(Minecraft.getInstance().player) == Outfit.LORD);
		server.runOnServer(s -> {
			var p = s.getPlayerList().getPlayers().getFirst();
			Armory.of(p).worn.remove(Slot.VEST);
			Armory.refresh(p);
		});
		ctx.waitTicks(14);
		Shots.check(ctx, "조끼를 벗으면 고른 옷이다", () -> Outfit.of(Minecraft.getInstance().player) == Outfit.LEATHER);
	}

	private Outfits() {
	}
}
