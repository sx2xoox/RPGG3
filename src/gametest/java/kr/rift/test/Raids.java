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
			case "mall_look" -> r.look();
			case "mall_run" -> r.mall();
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

	/** 백화점을 둘러보며, 모든 상자와 배전반과 출구까지 걸어서 갈 수 있는지 잰다. */
	private void look() {
		game.getServer().runCommand("gamemode spectator @a");
		double[][] at = {{237, 66.5, 232, 222, -6}, {262, 72, 214, 62, 14}, {240, 84, 233, 228, 28}, {234, 60, 230, 222, -14}, {236, 77.5, 215, 285, 4}, {229.5, 66, 219, 180, 0}, {252, 69, 180, 0, -8}, {300, 78, 180, 48, 4}, {252, 66, 262, 180, -14}};
		for (int i = 0; i < at.length; i++) {
			go(new Vec3(at[i][0], at[i][1], at[i][2]), (float) at[i][3], (float) at[i][4]);
			ctx.waitTicks(10);
			game.getConnection().waitForChunksRender(true, 1200);
			Shots.snapNow(ctx, "mall_look_" + i);
		}
		String bad = game.getServer().computeOnServer(s -> unreachable(s.overworld()));
		Shots.check(ctx, "모든 자리에 걸어서 간다: " + bad, bad::isEmpty);
	}

	/** 반 칸 높이까지 나눈 칸을 넓혀 가며 걸어서 닿지 못하는 곳을 적는다. 한 칸 조금 넘게 뛰어오르고 세 칸까지 내려선다. */
	private static String unreachable(net.minecraft.server.level.ServerLevel l) {
		var site = kr.rift.world.Mall.SITE;
		java.util.Set<Long> seen = new java.util.HashSet<>();
		java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
		q.add(new int[] {251, 130, 205});
		while (!q.isEmpty()) {
			int[] c = q.poll();
			if (!seen.add(net.minecraft.core.BlockPos.asLong(c[0], c[1], c[2])) || !site.inside().contains(c[0] + 0.5, c[1] / 2.0, c[2] + 0.5)) {
				continue;
			}
			for (int d = 0; d < 4; d++) {
				int x = c[0] + (d == 0 ? 1 : d == 1 ? -1 : 0), z = c[2] + (d == 2 ? 1 : d == 3 ? -1 : 0);
				for (int y = c[1] + 2; y >= c[1] - 6; y--) {
					if (!stands(l, x, y, z)) {
						continue;
					}
					// 오르거나 내리는 동안 머리와 몸이 걸리지 않아야 한다
					int top = Math.max(y, c[1]);
					if (free(l, x, top, z) && free(l, c[0], top, c[2])) {
						q.add(new int[] {x, y, z});
					}
					break;
				}
			}
		}
		StringBuilder out = new StringBuilder();
		java.util.function.BiConsumer<String, Vec3> want = (what, v) -> {
			if (seen.stream().map(net.minecraft.core.BlockPos::of).noneMatch(b -> new Vec3(b.getX() + 0.5, b.getY() / 2.0, b.getZ() + 0.5).distanceTo(v) < 2)) {
				out.append(what).append(v).append(' ');
			}
		};
		site.boxes().forEach(b -> want.accept("상자", Vec3.atBottomCenterOf(b.pos())));
		site.breakers().forEach(b -> want.accept("배전반", Vec3.atBottomCenterOf(b.pos())));
		site.breakers().forEach(b -> want.accept("습격", b.from()));
		site.lairs().forEach(b -> want.accept("무리", b.at()));
		site.exits().forEach(e -> want.accept(e.name(), Vec3.atCenterOf(e.seal()).add(e.facing().getStepX() * 1.5, -1.5, e.facing().getStepZ() * 1.5)));
		System.out.println("[백화점] 닿는 칸 " + seen.size() + " 못 닿는 곳 " + out);
		return out.toString();
	}

	private static boolean free(net.minecraft.server.level.ServerLevel l, int x, int y2, int z) {
		return l.noCollision(new net.minecraft.world.phys.AABB(x + 0.2, y2 / 2.0 + 0.02, z + 0.2, x + 0.8, y2 / 2.0 + 1.8, z + 0.8));
	}

	private static boolean stands(net.minecraft.server.level.ServerLevel l, int x, int y2, int z) {
		return free(l, x, y2, z) && !l.noCollision(new net.minecraft.world.phys.AABB(x + 0.2, y2 / 2.0 - 0.45, z + 0.2, x + 0.8, y2 / 2.0 - 0.02, z + 0.8));
	}

	private void mall() {
		var site = kr.rift.world.Mall.SITE;
		go(site.door(), 0, 0);
		ctx.waitTicks(14);
		Shots.snapNow(ctx, "mall_door");
		until("정문 앞에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "mall_start");
		for (int i = 0; i < 3; i++) {
			int n = i;
			var b = site.breakers().get(i);
			Vec3 at = Vec3.atBottomCenterOf(b.pos().relative(b.facing()));
			go(at, b.facing().toYRot() + 180, 10);
			ctx.waitTicks(25);
			quiet();
			if (i == 1) {
				Shots.snapNow(ctx, "mall_power");
			}
			until("배전반을 올린다 " + (i + 1), 60, p -> id(p.level().getBlockState(b.pos())).equals("mall_power_on"));
			until("소리를 듣고 무리가 온다 " + (i + 1), 3, p -> Raid.mobs().size() >= b.mobs().length && Raid.opened(2) == (n == 2));
			ctx.waitTicks(4);
			if (i == 1) {
				Shots.snapNow(ctx, "mall_wave");
			}
			quiet();
		}
		until("결정심을 얻는다", 2, p -> Raid.of(p).items.stream().anyMatch(f -> f.relic() == Relic.HEART));
		go(new Vec3(268.5, 83, 223.5), -90, 0);
		ctx.waitTicks(15);
		quiet();
		Shots.snapNow(ctx, "mall_lift");
		go(site.exits().get(2).at(), -90, 0);
		until("승강기로 나온다", 120, p -> !Raid.carrying(p) && p.position().distanceTo(site.exits().get(2).out()) < 2);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "mall_result");
		Loots.click(ctx, "close");
		go(new Vec3(251.5, 71, 210), 0, 0);
		until("들어오지 않은 사람은 밖으로 나온다", 5, p -> p.position().distanceTo(site.mouth()) < 2);
	}

	private void out() {
		go(Ruin.DOOR, -90, 0);
		ctx.waitTicks(14);
		Shots.snapNow(ctx, "raid_door");
		until("셔터 앞에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(10);
		Shots.check(ctx, "남은 시간이 보인다", () -> ClientState.raid.in() && ClientState.raid.left() > 700 && Integer.bitCount(ClientState.raid.exits()) == 1);
		Shots.snapNow(ctx, "raid_start");
		kr.rift.world.Site.Box b = Ruin.BOXES.get(4);
		go(new Vec3(b.pos().getX() + 1.9, b.pos().getY(), b.pos().getZ() + 0.5), 90, 25);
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
		kr.rift.world.Site.Exit x = Ruin.EXITS.get(e), shut = Ruin.EXITS.get(1 - e);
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
