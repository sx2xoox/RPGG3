package kr.rift.test;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import kr.rift.client.ClientState;
import kr.rift.client.hud.OutcomeScreen;
import kr.rift.gear.Armory;
import kr.rift.gear.Grade;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.ride.Garage;
import kr.rift.run.Find;
import kr.rift.run.Haul;
import kr.rift.run.Raid;
import kr.rift.run.Relic;
import kr.rift.world.Ruin;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 폐역에 들어가 뒤지고, 나오거나 못 나오는 모든 길을 지나 본다. */
final class Raids {
	private final ClientGameTestContext ctx;
	private final TestSingleplayerContext game;

	private Raids(ClientGameTestContext ctx, TestSingleplayerContext game) {
		this.ctx = ctx;
		this.game = game;
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game, String name) {
		game.getServer().runCommand("gamemode adventure @a");
		Raids r = new Raids(ctx, game);
		switch (name) {
			case "raid_out" -> r.out();
			case "raid_boss" -> r.boss();
			default -> r.fail();
		}
	}

	private void until(String what, int max, Predicate<ServerPlayer> ok) {
		Mobs.until(ctx, game, what, max, p -> {
			if (p.isAlive()) {
				p.setHealth(p.getMaxHealth());
			}
			return ok.test(p);
		});
	}

	private void server(Consumer<ServerPlayer> f) {
		game.getServer().runOnServer(s -> f.accept(s.getPlayerList().getPlayers().getFirst()));
	}

	private void go(Vec3 at, float yaw, float pitch) {
		server(p -> p.teleportTo(p.level(), at.x, at.y, at.z, Set.of(), yaw, pitch, true));
	}

	private void quiet() {
		server(Raids::quiet);
	}

	private static void quiet(ServerPlayer p) {
		new java.util.ArrayList<>(Raid.mobs()).forEach(net.minecraft.world.entity.Entity::discard);
	}

	private void enter() {
		until("문이 다시 열린다", 140, p -> Raid.left() < 0);
		ctx.waitTicks(105);
		go(Ruin.DOOR, -90, 0);
		until("셔터 앞에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(4);
	}

	private static String id(BlockState s) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	private void load(int n) {
		server(p -> {
			var r = new java.util.Random(5);
			Relic[] all = Relic.values();
			for (int i = 0; i < n; i++) {
				Raid.found(p, i % 5 == 2 ? Find.of(Loot.roll(Armory.of(p).nextId++, Slot.values()[i / 5 % 6], 1, Grade.values()[i / 5 % 4 + 1], r)) : Find.of(all[i * 3 % 7], 1));
			}
		});
		ctx.waitTicks(4);
	}

	private void out() {
		go(Ruin.DOOR, -90, 0);
		ctx.waitTicks(14);
		Shots.snapNow(ctx, "raid_door");
		until("셔터 앞에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(10);
		Shots.check(ctx, "남은 시간이 보인다", () -> ClientState.raid.in() && ClientState.raid.left() > 700 && Integer.bitCount(ClientState.raid.exits()) == 1);
		Shots.snapNow(ctx, "raid_start");
		Ruin.Box b = Ruin.BOXES.get(4);
		go(new Vec3(b.x() + 1.9, b.y(), Ruin.Z + b.s() + 0.5), 90, 25);
		ctx.waitTicks(12);
		quiet();
		Shots.snapNow(ctx, "raid_search");
		until("금고에서 둘을 챙긴다", 40, p -> Raid.of(p).items.size() == 2 && id(p.level().getBlockState(b.pos())).equals("safe_open"));
		ctx.waitTicks(8);
		Shots.snapNow(ctx, "raid_found");
		load(24);
		Shots.check(ctx, "스물까지만 든다", () -> ClientState.raid.count() == Haul.MAX);
		go(new Vec3(330.5, 51, Ruin.Z + 0.5), 90, 0);
		until("다가가면 몬스터가 나온다", 20, p -> Raid.mobs().size() >= 2);
		ctx.waitTicks(14);
		Shots.snapNow(ctx, "raid_mobs");
		quiet();
		int e = game.getServer().computeOnServer(s -> Raid.opened(0) ? 0 : 1);
		Ruin.Exit x = Ruin.EXITS.get(e), shut = Ruin.EXITS.get(1 - e);
		go(e == 0 ? new Vec3(350.5, 58, Ruin.Z + 6.5) : new Vec3(314.5, 51, Ruin.Z - 0.5), e == 0 ? -90 : 90, 0);
		ctx.waitTicks(12);
		quiet();
		Shots.snapNow(ctx, "raid_exit");
		until("다른 출구는 닫혀 있다", 1, p -> !Raid.opened(1 - e) && !p.level().getBlockState(shut.seal()).isAir());
		long[] had = game.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return new long[] {Garage.of(p).money, Armory.of(p).bag.size(), Raid.of(p).items.stream().filter(f -> f.relic() != null).mapToLong(Find::value).sum(), Raid.of(p).items.stream().filter(f -> f.gear() != null).count()};
		});
		go(x.at(), e == 0 ? -90 : 90, 0);
		ctx.waitTicks(40);
		Shots.snapNow(ctx, "raid_leaving");
		until("출구에 서 있으면 나온다", 80, p -> !Raid.carrying(p) && p.getY() > 64 && p.position().distanceTo(x.out()) < 2);
		until("돈과 장비가 들어왔다", 1, p -> Garage.of(p).money == had[0] + had[2] && Armory.of(p).bag.size() == had[1] + had[3]);
		until("판이 닫히고 상자가 되돌아간다", 5, p -> Raid.left() < 0 && id(p.level().getBlockState(b.pos())).equals("safe"));
		ctx.waitTicks(30);
		Shots.check(ctx, "결과 화면이 뜬다", () -> Minecraft.getInstance().gui.screen() instanceof OutcomeScreen);
		Shots.snapNow(ctx, "raid_result_ok");
		Loots.click(ctx, "close");
		ctx.waitTicks(3);
		Shots.check(ctx, "단추로 닫는다", () -> Minecraft.getInstance().gui.screen() == null);
		Shots.snapNow(ctx, "raid_outside");
	}

	private void boss() {
		enter();
		go(Ruin.ARENA.add(-22, 0, 0), -90, -8);
		until("막차는 가까이 가야 나온다", 1, p -> Raid.boss() == null);
		go(Ruin.ARENA.add(-15, 0, 0), -90, -8);
		until("깊은 곳에 막차가 있다", 20, p -> Raid.boss() != null);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "raid_boss");
		server(p -> Raid.boss().hurtServer(p.level(), p.damageSources().genericKill(), 100000));
		until("쓰러뜨리면 승강기가 움직이고 결정심을 얻는다", 20, p -> Raid.opened(2) && Raid.of(p).items.stream().anyMatch(f -> f.relic() == Relic.HEART) && id(p.level().getBlockState(Ruin.EXITS.get(2).seal())).equals("old_lift_on"));
		until("다음 침식 단계가 열린다", 1, p -> Armory.of(p).stage == 2);
		go(new Vec3(458.5, 51, Ruin.Z + 21), -90, 0);
		ctx.waitTicks(12);
		quiet();
		Shots.snapNow(ctx, "raid_lift");
		go(Ruin.EXITS.get(2).at(), -90, 0);
		until("승강기로 나온다", 120, p -> !Raid.carrying(p) && p.position().distanceTo(Ruin.EXITS.get(2).out()) < 2);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "raid_result_boss");
		Loots.click(ctx, "close");
	}

	private void fail() {
		enter();
		load(11);
		long[] had = game.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return new long[] {Garage.of(p).money + Raid.of(p).sorted().subList(0, 2).stream().filter(f -> f.relic() != null).mapToLong(Find::value).sum()};
		});
		server(p -> Raid.hurry(Raid.LAST + 1));
		until("2분 남으면 출구가 다 열린다", 5, p -> Raid.opened(0) && Raid.opened(1));
		ctx.waitTicks(6);
		Shots.snapNow(ctx, "raid_late");
		// 두 출구를 다 찍어 둔다. 어느 쪽이 먼저 열릴지는 판마다 다르다
		go(new Vec3(350.5, 58, Ruin.Z + 6.5), -90, 0);
		ctx.waitTicks(10);
		quiet();
		Shots.snapNow(ctx, "raid_exit_2");
		go(new Vec3(314.5, 51, Ruin.Z - 0.5), 90, 0);
		ctx.waitTicks(10);
		quiet();
		Shots.snapNow(ctx, "raid_exit_4");
		server(p -> Raid.hurry(5));
		until("시간이 다 되면 밖으로 끌려 나온다", 12, p -> !Raid.carrying(p) && p.position().distanceTo(Ruin.MOUTH) < 2);
		until("둘만 남는다", 1, p -> Garage.of(p).money == had[0]);
		ctx.waitTicks(30);
		Shots.check(ctx, "실패 화면이 뜬다", () -> Minecraft.getInstance().gui.screen() instanceof OutcomeScreen);
		Shots.snapNow(ctx, "raid_result_time");
		Loots.click(ctx, "close");
		enter();
		load(3);
		go(new Vec3(330.5, 51, Ruin.Z + 0.5), 90, 0);
		until("몬스터를 만난다", 20, p -> !Raid.mobs().isEmpty());
		server(p -> {
			p.hurtServer(p.level(), p.damageSources().mobAttack(Raid.mobs().getFirst()), 1000);
			quiet(p);
		});
		until("쓰러지면 잃는다", 5, p -> !Raid.carrying(p));
		ctx.waitTicks(25);
		Shots.snapNow(ctx, "raid_dead");
		Loots.click(ctx, "rise");
		until("역 앞에서 일어난다", 40, p -> p.isAlive() && p.position().distanceTo(Ruin.MOUTH) < 2);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "raid_result_dead");
		Loots.click(ctx, "close");
	}
}
