package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.client.hud.GearScreen;
import kr.rift.client.hud.ShopScreen;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Grade;
import kr.rift.gear.Loot;
import kr.rift.ride.Garage;
import kr.rift.ride.Ride;
import kr.rift.shop.Market;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/** 상점을 열어 직접 눌러 사고팔고, 산 물건을 써 본다. */
final class Deals {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		ctx.waitTicks(5);
		Mobs.until(ctx, game, "처음부터 진열되어 있다", 5, p -> Garage.of(p).shelf.size() == Market.SHELF * 2);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			// 시안과 견주기 좋게 등급이 고루 섞인 진열로 바꾼다
			var purse = Garage.of(p);
			var r = new java.util.Random(11);
			purse.rides.clear();     // 같은 월드에서 탈것 시험이 먼저 돌았을 수 있다
			purse.shelf.clear();
			purse.shelf.addAll(Market.stock(2, r));
			for (int i : new int[] {1, 4, 10}) {
				var g = purse.shelf.get(i);
				purse.shelf.set(i, Loot.roll(i, g.slot(), 2, Grade.EPIC, r));
			}
			var kit = Armory.of(p);
			kit.shards = 142;
			for (int i = 0; i < 14; i++) {
				kit.bag.add(Loot.roll(kit.nextId++, 2, Grade.values()[i % 5], r));
			}
			Armory.refresh(p);
			kr.rift.shop.Shop.pay(p, 6_484_000);
		});
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "shop_paid");
		in.pressKey(InputConstants.KEY_B);
		ctx.waitTicks(4);
		Shots.check(ctx, "B 로 열린다", () -> Minecraft.getInstance().gui.screen() instanceof ShopScreen);
		Loots.click(ctx, "gear.1");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "shop_weapon");
		Loots.click(ctx, "buy");
		Mobs.until(ctx, game, "블레이드를 샀다", 6, p -> Garage.of(p).sold(1) && Garage.of(p).money == 6_484_000 - Market.price(Garage.of(p).shelf.get(1)) && Armory.of(p).bag.size() == 15);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "shop_sold");
		Loots.click(ctx, "aisle.ARMOR");
		ctx.waitTicks(2);
		Loots.click(ctx, "gear.10");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "shop_armor");
		Loots.click(ctx, "wear");
		Mobs.until(ctx, game, "사서 바로 꼈다", 6, p -> Armory.of(p).worn.values().stream().anyMatch(g -> g.slot() == kr.rift.gear.Slot.VEST));
		Loots.click(ctx, "aisle.SUPPLY");
		ctx.waitTicks(2);
		Loots.click(ctx, "good.KIT");
		ctx.waitTicks(2);
		Loots.click(ctx, "more");
		ctx.waitTicks(2);
		Loots.click(ctx, "more");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "shop_supply");
		Loots.click(ctx, "buy");
		Mobs.until(ctx, game, "응급 키트 셋을 샀다", 6, p -> Garage.of(p).count(Market.Good.KIT) == 3);
		for (String g : new String[] {"good.CLIP", "good.CELL"}) {
			Loots.click(ctx, g);
			ctx.waitTicks(2);
			Loots.click(ctx, "max");
			ctx.waitTicks(2);
			Loots.click(ctx, "buy");
			ctx.waitTicks(3);
		}
		Mobs.until(ctx, game, "나머지는 한도까지 샀다", 6, p -> Garage.of(p).count(Market.Good.CLIP) == 10 && Garage.of(p).count(Market.Good.CELL) == 10);
		Loots.click(ctx, "aisle.MATERIAL");
		ctx.waitTicks(3);
		Loots.click(ctx, "buy");
		Mobs.until(ctx, game, "파편을 샀다", 6, p -> Armory.of(p).shards == 152);
		Shots.snapNow(ctx, "shop_material");
		Loots.click(ctx, "aisle.RIDE");
		ctx.waitTicks(2);
		Loots.click(ctx, "ride.sedan");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "shop_ride");
		Loots.click(ctx, "buy");
		Mobs.until(ctx, game, "세단을 샀다", 6, p -> Garage.of(p).rides.contains(Ride.SEDAN));
		Loots.click(ctx, "aisle.SELL");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "shop_sell");
		long before = server.computeOnServer(s -> Garage.of(s.getPlayerList().getPlayers().getFirst()).money);
		Loots.click(ctx, "sell");
		Mobs.until(ctx, game, "가장 싼 것을 팔았다", 6, p -> Garage.of(p).money > before);
		int had = server.computeOnServer(s -> Armory.of(s.getPlayerList().getPlayers().getFirst()).bag.size());
		Loots.click(ctx, "next");
		ctx.waitTicks(3);
		var dear = server.computeOnServer(s -> Armory.of(s.getPlayerList().getPlayers().getFirst()).bag.stream().max(java.util.Comparator.comparingInt(Market::resale)).get());
		Loots.click(ctx, "bag." + dear.id());
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "shop_sell2");
		Loots.click(ctx, "sell");
		ctx.waitTicks(4);
		Mobs.until(ctx, game, "비싼 것은 한 번 더 묻는다", 1, p -> Armory.of(p).bag.size() == had);
		Loots.click(ctx, "sell");
		Mobs.until(ctx, game, "두 번 누르면 팔린다", 6, p -> Armory.of(p).bag.size() == had - 1);
		Loots.click(ctx, "tab.장비");
		ctx.waitTicks(3);
		Shots.check(ctx, "장비 화면으로 오간다", () -> Minecraft.getInstance().gui.screen() instanceof GearScreen);
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(3);

		// 다친 채로 소모품을 쓴다
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.setHealth(p.getMaxHealth() * 0.3F);
			Combat.fighter(p).mana = 5;
			Combat.fighter(p).reserve = 10;
		});
		ctx.waitTicks(2);
		in.pressKey(InputConstants.KEY_5);
		in.pressKey(InputConstants.KEY_6);
		in.pressKey(InputConstants.KEY_7);
		Mobs.until(ctx, game, "탄약과 마나가 찬다", 5, p -> Combat.fighter(p).reserve == 58 && Combat.fighter(p).mana > 60);
		Shots.snapNow(ctx, "shop_use");
		Mobs.until(ctx, game, "3초에 걸쳐 45% 낫는다", 64, p -> p.getHealth() > p.getMaxHealth() * 0.745F);
		ctx.waitTicks(20);
		// 자연 회복이 조금 더해지지만 그 이상은 아니다
		Mobs.until(ctx, game, "그보다 많이 낫지는 않는다", 1, p -> p.getHealth() < p.getMaxHealth() * 0.88F);
		in.pressKey(InputConstants.KEY_5);
		ctx.waitTicks(4);
		Shots.check(ctx, "바로 또 쓸 수는 없다", () -> ClientState.purse.count(Market.Good.KIT) == 2 && ClientState.tip.contains("초 뒤"));
		Shots.check(ctx, "무기 칸은 그대로", () -> Minecraft.getInstance().player.getInventory().getSelectedSlot() == 0 && Sounds.PLAYED.getOrDefault("use_kit", 0) > 0);
	}

	private Deals() {
	}
}
