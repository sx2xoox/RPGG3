package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.hud.CraftScreen;
import kr.rift.craft.Mat;
import kr.rift.craft.Recipe;
import kr.rift.craft.Workshop;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.ride.Garage;
import kr.rift.world.CityPlan;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** 시장 골목 공방: 모루를 눌러 열고, 마우스로 골라 만든다. */
final class Crafts {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		BlockPos at = CityPlan.anvil(-550, 20);
		Shots.snapNow(ctx, "craft_street");
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @a " + (at.getX() + 0.5) + " 65 " + (at.getZ() - 2.6) + " 0 12");
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			Armory.of(p).stage = 5;
			Armory.of(p).shards = 900;
			Armory.refresh(p);
			Garage.of(p).money = 2_500_000;
			Garage.sync(p);
			for (Mat m : Mat.values()) {
				Workshop.of(p).add(m, 40);
			}
			Workshop.learn(p, Unique.WIRE);
			Workshop.learn(p, Unique.BREAKER);
			Workshop.sync(p);
		});
		ctx.waitTicks(80);
		Shots.snapNow(ctx, "craft_prompt");
		// 캡처할 때만 창을 늘리면 잘라 그리는 목록이 비어 보인다. 창 자체를 키워 둔다
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitTicks(3);
		ctx.getInput().pressKey(o -> o.keyUse);
		ctx.waitTicks(4);
		Shots.check(ctx, "모루를 누르면 제작 화면이 열린다", () -> Minecraft.getInstance().gui.screen() instanceof CraftScreen);
		Recipe rare = Recipe.ALL.stream().filter(r -> r.slot == Slot.GAUNTLET && r.grade == Grade.RARE).findFirst().orElseThrow();
		Loots.click(ctx, "filter.4");
		Loots.click(ctx, "recipe." + rare.id);
		Loots.click(ctx, "affix.COOL");
		Shots.snapNow(ctx, "craft_weapon");
		int alloy = ctx.computeOnClient(mc -> ClientState.bench.count(Mat.ALLOY));
		int[] bag = {ctx.computeOnClient(mc -> ClientState.kit.bag.size())};
		Loots.click(ctx, "make");
		ctx.waitTicks(1);
		Shots.snapNow(ctx, "craft_made");
		Shots.check(ctx, "재료가 줄고 장비가 가방에 들어왔다", () -> ClientState.bench.count(Mat.ALLOY) == alloy - rare.needs.get(Mat.ALLOY) && ClientState.kit.bag.size() == bag[0] + 1);
		Gear g = ctx.computeOnClient(mc -> ClientState.kit.bag.getLast());
		Shots.check(ctx, "고른 대로 만들어졌다", () -> g.slot() == Slot.GAUNTLET && g.grade() == Grade.RARE && g.level() == 5 && g.lines().getFirst().affix().name().equals("COOL"));
		Loots.click(ctx, "tab.ARMOR");
		Loots.click(ctx, "filter.4");
		Shots.snapNow(ctx, "craft_legend");
		Loots.click(ctx, "tab.MATERIAL");
		Loots.click(ctx, "more");
		Loots.click(ctx, "more");
		Shots.snapNow(ctx, "craft_material");
		int kits = ctx.computeOnClient(mc -> ClientState.purse.count(kr.rift.shop.Market.Good.KIT));
		Loots.click(ctx, "make");
		Shots.check(ctx, "소모품 세 개를 한 번에", () -> ClientState.purse.count(kr.rift.shop.Market.Good.KIT) == kits + 3);
		Loots.click(ctx, "tab.BOOK");
		Shots.snapNow(ctx, "craft_book");
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.getInput().resizeWindow(256, 144);
		ctx.waitTicks(3);
		// 멀리서 보낸 요청은 받지 않는다
		server.runCommand("tp @a " + (at.getX() + 0.5) + " 65 " + (at.getZ() - 9) + " 0 0");
		ctx.waitTicks(3);
		int made = ctx.computeOnClient(mc -> ClientState.bench.made);
		server.runOnServer(s -> Workshop.make(s.getPlayerList().getPlayers().getFirst(), rare.id, 0, 1));
		ctx.waitTicks(3);
		Shots.check(ctx, "모루에서 멀면 만들 수 없다", () -> ClientState.bench.made == made);
	}

	private Crafts() {
	}
}
