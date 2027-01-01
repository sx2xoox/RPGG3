package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.hud.OutfitScreen;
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
		for (Outfit o : Outfit.values()) {
			Loots.click(ctx, "wear." + o.name());
			ctx.waitTicks(3);
			Shots.snapNow(ctx, "outfit_menu_" + o.ordinal());
			if (Outfit.of(ctx.computeOnClient(mc -> mc.player)) != o) {
				Loots.click(ctx, "wear");
				ctx.waitTicks(5);
			}
			Shots.check(ctx, o.ko + " 을 입는다", () -> Outfit.of(Minecraft.getInstance().player) == o);
			Outfit there = server.computeOnServer(s -> Outfit.of(s.getPlayerList().getPlayers().getFirst()));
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
		in.pressKey(InputConstants.KEY_ESCAPE);
		in.resizeWindow(256, 144);
		ctx.waitTicks(3);
	}

	private Outfits() {
	}
}
