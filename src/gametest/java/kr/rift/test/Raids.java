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
			case "tunnel_look" -> r.tunnelLook();
			case "sky_look" -> r.skyLook();
			case "sky_run" -> r.sky();
			case "tunnel_run" -> r.tunnel();
			case "park_look" -> r.parkLook();
			case "park_run" -> r.park();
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
		String bad = game.getServer().computeOnServer(s -> unreachable(s.overworld(), kr.rift.world.Mall.SITE, new int[] {251, 130, 205}));
		Shots.check(ctx, "모든 자리에 걸어서 간다: " + bad, bad::isEmpty);
	}

	/** 반 칸 높이까지 나눈 칸을 넓혀 가며 걸어서 닿지 못하는 곳을 적는다. 한 칸 조금 넘게 뛰어오르고 세 칸까지 내려선다. */
	private static String unreachable(net.minecraft.server.level.ServerLevel l, kr.rift.world.Site site, int[] from) {
		java.util.Set<Long> seen = new java.util.HashSet<>();
		java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
		q.add(from);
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
		System.out.println("[" + site.ko() + "] 닿는 칸 " + seen.size() + " 못 닿는 곳 " + out);
		return out.toString();
	}

	/** 하늘 교차로를 안팎에서 둘러본다. */
	private void skyLook() {
		game.getServer().runCommand("gamemode spectator @a");
		Vec3 c = kr.rift.world.Sky.ARENA;
		double[][] at = {{-1578, 67, -1656, 125, -22}, {c.x, c.y + 3, c.z + 27, 180, -4}, {c.x - 22, c.y + 12, c.z + 24, -138, 18}, {c.x + 2, c.y + 1, c.z + 12, 170, 6}, {c.x + 34, c.y - 14, c.z + 30, 130, -14}, {c.x, c.y + 50, c.z + 62, 180, 36}};
		for (int i = 0; i < at.length; i++) {
			go(new Vec3(at[i][0], at[i][1], at[i][2]), (float) at[i][3], (float) at[i][4]);
			ctx.waitTicks(60);
			game.getConnection().waitForChunksRender(true, 1200);
			Shots.snapNow(ctx, "sky_look_" + i);
		}
	}

	/** 석판을 타고 올라가 군주와 싸우고 내려온다. */
	private void sky() {
		var site = kr.rift.world.Sky.SITE;
		Vec3 c = site.arena();
		go(site.door(), 135, -10);
		ctx.waitTicks(70);
		Shots.snapNow(ctx, "sky_door");
		boolean early = game.getServer().computeOnServer(s -> Raid.carrying(s.getPlayerList().getPlayers().getFirst()));
		Shots.check(ctx, "단계가 모자라면 올라가지 못한다", () -> !early);
		server(p -> Armory.of(p).stage = kr.rift.world.Sky.STAGE);
		until("석판에 서 있으면 올라간다", 60, Raid::carrying);
		ctx.waitTicks(40);
		game.getConnection().waitForChunksRender(true, 1200);
		Shots.snapNow(ctx, "sky_start");
		go(new Vec3(c.x + 30, c.y - 4, c.z + 3), 90, 0);
		until("떨어지면 처음 자리로 돌아온다", 60, p -> p.position().distanceTo(site.start()) < 2 && Raid.carrying(p));
		go(c.add(0, 0, 13), 180, -14);
		until("가운데로 가면 군주가 내려온다", 20, p -> Raid.boss() instanceof kr.rift.mob.Archon);
		for (int t : new int[] {40, 34, 12}) {
			ctx.waitTicks(t);
			Shots.snapNow(ctx, "archon_rise_" + t);
		}
		ctx.waitTicks(20);
		go(c.add(0, 0, 21), 180, -12);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "archon_idle");
		int[][] acts = {{kr.rift.mob.Archon.PALM, 24, 32}, {kr.rift.mob.Archon.FEATHERS, 40, 62}, {kr.rift.mob.Archon.BEAM, 28, 60}, {kr.rift.mob.Archon.DIVE, 46, 62}, {kr.rift.mob.Archon.HALO, 20, 40}, {kr.rift.mob.Archon.STAGGER, 20, 40}};
		String[] names = {"palm", "feathers", "beam", "dive", "halo", "stagger"};
		for (int i = 0; i < acts.length; i++) {
			int[] a = acts[i];
			go(c.add(1, 0, i == 0 ? 8 : 13), 180, i == 3 ? -20 : -12);
			server(p -> {
				var m = (kr.rift.mob.Archon) Raid.boss();
				m.snapTo(c.x, c.y + 1.2, c.z - 4, 0, 0);
				m.setYBodyRot(0);
				m.perform(a[0]);
				p.setHealth(p.getMaxHealth());
			});
			ctx.waitTicks(a[1]);
			Shots.snapNow(ctx, "archon_" + names[i] + "_a");
			server(p -> p.setHealth(p.getMaxHealth()));
			ctx.waitTicks(a[2] - a[1]);
			Shots.snapNow(ctx, "archon_" + names[i] + "_b");
			server(p -> p.setHealth(p.getMaxHealth()));
			ctx.waitTicks(20);
		}
		server(p -> {
			p.setHealth(p.getMaxHealth());
			Raid.boss().setHealth(Raid.boss().getMaxHealth() * 0.45F);
		});
		until("절반이 되면 하늘이 더 갈라진다", 160, p -> Raid.boss().phase() == 2);
		ctx.waitTicks(46);
		Shots.snapNow(ctx, "archon_break");
		until("정신을 차린다", 80, p -> Raid.boss().action() != kr.rift.mob.Boss.BREAK);
		// 이백 틱 동안 스스로 싸우게 두고, 길 밖으로 나가거나 멈추지 않는지 본다
		until("스스로 여러 공격을 잇는다", 400, new Predicate<>() {
			final java.util.Set<Integer> seen = new java.util.HashSet<>();

			@Override
			public boolean test(ServerPlayer p) {
				seen.add(Raid.boss().action());
				return seen.size() >= 5 && Raid.boss().position().distanceTo(c) < 40;
			}
		});
		server(p -> Raid.boss().kill(p.level()));
		until("쓰러지면 석판이 움직인다", 5, p -> Raid.opened(2));
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "archon_fall");
		until("결정심과 다음 단계를 얻는다", 2, p -> Raid.of(p).items.stream().anyMatch(f -> f.relic() == Relic.HEART) && Armory.of(p).stage == kr.rift.world.Sky.STAGE + 1);
		go(site.exits().get(2).at(), 180, 0);
		until("석판으로 내려온다", 120, p -> !Raid.carrying(p) && p.position().distanceTo(site.mouth()) < 2);
		ctx.waitTicks(20);
		Loots.click(ctx, "close");
	}

	/** 터널을 둘러보고, 모든 자리에 걸어서 닿는지 잰다. */
	private void tunnelLook() {
		game.getServer().runCommand("gamemode spectator @a");
		double[][] at = {{2172, 68, -189, -90, 2}, {2206, 68, -186, -84, -4}, {2160, 84, -214, -62, 16}, {2242, 67.5, -189, -90, 0}, {2290, 68, -186, -100, 14}, {2331, 58, -190, 75, -12}, {2304, 54, -205, -55, -18},
			{2345, 67.5, -190, -88, 0}, {2260, 67, -171.5, -90, 0}, {2304.5, 67, -161, 180, 5}, {2288, 102, -214, -50, 28}, {2366, 101, -190, -60, 8}};
		for (int i = 0; i < at.length; i++) {
			go(new Vec3(at[i][0], at[i][1], at[i][2]), (float) at[i][3], (float) at[i][4]);
			ctx.waitTicks(10);
			game.getConnection().waitForChunksRender(true, 1200);
			Shots.snapNow(ctx, "tunnel_look_" + i);
		}
		go(new Vec3(2314, 72, -192), -90, 0);
		ctx.waitTicks(30);
		String bad = game.getServer().computeOnServer(s -> unreachable(s.overworld(), kr.rift.world.Tunnel.SITE, new int[] {2234, 130, -192}));
		Shots.check(ctx, "모든 자리에 걸어서 간다: " + bad, bad::isEmpty);
	}

	/** 놀이공원을 둘러보고, 모든 자리에 걸어서 닿는지 잰다. */
	private void parkLook() {
		go(new Vec3(684.5, 65, -700), 180, -12);
		ctx.waitTicks(40);
		game.getConnection().waitForChunksRender(true, 2400);
		Shots.snapNow(ctx, "park_gate");
		go(kr.rift.world.Park.DOOR, 180, 0);
		until("정문에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(80);
		double[][] at = {{684.5, 65, -721.5, 180, -6}, {677, 66, -726, 190, -4}, {694, 67, -732, 215, 2}, {664, 65, -760, 160, -14}, {690, 66, -770, 230, -6}, {722, 65, -762, 120, 0}, {745, 65, -748, 250, -4}, {690, 65, -800, 90, -10}, {740, 65, -800, 120, -12},
			{762, 67, -750, 180, 0}, {606, 65, -745, 200, -10}, {690, 100, -700, 180, 28}};
		for (int i = 0; i < at.length; i++) {
			if (i == at.length - 1) {
				game.getServer().runCommand("gamemode spectator @a");
			}
			go(new Vec3(at[i][0], at[i][1], at[i][2]), (float) at[i][3], (float) at[i][4]);
			quiet();
			ctx.waitTicks(12);
			quiet();
			game.getConnection().waitForChunksRender(true, 1200);
			Shots.snapNow(ctx, "park_look_" + i);
		}
		String bad = game.getServer().computeOnServer(s -> unreachable(s.overworld(), kr.rift.world.Park.SITE, new int[] {684, 130, -721}));
		Shots.check(ctx, "모든 자리에 걸어서 간다: " + bad, bad::isEmpty);
	}

	/** 배전반 셋을 올리면 매표원이 일어서고, 쓰러뜨리면 직원 통로로 나온다. */
	private void park() {
		var site = kr.rift.world.Park.SITE;
		go(site.door(), 180, 0);
		until("정문에 서 있으면 들어간다", 60, Raid::carrying);
		until("개찰구 안쪽에서 시작한다", 5, p -> p.position().distanceTo(site.start()) < 2);
		for (int i = 0; i < 3; i++) {
			var b = site.breakers().get(i);
			go(Vec3.atBottomCenterOf(b.pos().relative(b.facing())), b.facing().toYRot() + 180, 10);
			ctx.waitTicks(25);
			quiet();
			until("배전반을 올린다 " + (i + 1), 60, p -> id(p.level().getBlockState(b.pos())).equals("mall_power_on"));
			until("소리를 듣고 무리가 온다 " + (i + 1), 3, p -> Raid.mobs().size() >= b.mobs().length);
			ctx.waitTicks(4);
			Shots.snapNow(ctx, "park_wave_" + i);
			quiet();
		}
		until("광장 가로등이 켜진다", 3, p -> id(p.level().getBlockState(new net.minecraft.core.BlockPos(672, 65, -784))).equals("park_lantern"));
		Shots.check(ctx, "아직 직원 통로는 닫혀 있다", () -> (kr.rift.client.ClientState.raid.exits() & 4) == 0);
		go(site.arena().add(-2, 0, 15), 185, -8);
		until("매표원이 일어선다", 20, p -> Raid.boss() instanceof kr.rift.mob.Teller t && t.action() == kr.rift.mob.Teller.RISE);
		ctx.waitTicks(40);
		Shots.snapNow(ctx, "park_boss_rise");
		until("스스로 여러 공격을 잇는다", 700, new Predicate<>() {
			final java.util.Set<Integer> seen = new java.util.HashSet<>();

			@Override
			public boolean test(ServerPlayer p) {
				seen.add(Raid.boss().action());
				if (p.position().distanceTo(site.arena()) > 17) {
					p.teleportTo(site.arena().x, site.arena().y, site.arena().z + 9);
				}
				return seen.size() >= 5 && Raid.boss().position().distanceTo(site.arena()) < 34;
			}
		});
		Shots.snapNow(ctx, "park_boss_fight");
		server(p -> Raid.boss().kill(p.level()));
		until("쓰러지면 직원 통로가 열린다", 5, p -> Raid.opened(2));
		until("결정심을 얻는다", 2, p -> Raid.of(p).items.stream().anyMatch(f -> f.relic() == Relic.HEART));
		go(site.exits().get(2).at(), 0, 0);
		until("직원 통로로 나온다", 120, p -> !Raid.carrying(p) && p.position().distanceTo(site.exits().get(2).out()) < 2);
		ctx.waitTicks(20);
		Loots.click(ctx, "close");
		go(new Vec3(690.5, 65, -770), 0, 0);
		until("들어오지 않은 사람은 밖으로 나온다", 5, p -> p.position().distanceTo(site.mouth()) < 2);
	}

	/** 걸어 들어가 배전반 셋을 올리고 승강기로 나온다. */
	private void tunnel() {
		var site = kr.rift.world.Tunnel.SITE;
		go(site.door(), -90, 0);
		until("입구에 서 있으면 들어간다", 60, Raid::carrying);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "tunnel_start");
		for (int i = 0; i < 3; i++) {
			var b = site.breakers().get(i);
			go(Vec3.atBottomCenterOf(b.pos().relative(b.facing())), b.facing().toYRot() + 180, 10);
			ctx.waitTicks(25);
			quiet();
			until("배전반을 올린다 " + (i + 1), 60, p -> id(p.level().getBlockState(b.pos())).equals("mall_power_on"));
			until("소리를 듣고 무리가 온다 " + (i + 1), 3, p -> Raid.mobs().size() >= b.mobs().length);
			ctx.waitTicks(4);
			Shots.snapNow(ctx, "tunnel_wave_" + i);
			quiet();
		}
		until("모두 올리면 승강기가 움직인다", 5, p -> Raid.opened(2));
		until("결정심을 얻는다", 2, p -> Raid.of(p).items.stream().anyMatch(f -> f.relic() == Relic.HEART));
		until("제트팬이 돈다", 2, p -> id(p.level().getBlockState(new net.minecraft.core.BlockPos(2351, 73, -196))).equals("jet_fan_on"));
		go(new Vec3(2343.5, 65, -189.5), -90, -6);
		ctx.waitTicks(20);
		quiet();
		Shots.snapNow(ctx, "tunnel_power");
		go(site.exits().get(2).at(), -90, 0);
		until("승강기로 나온다", 120, p -> !Raid.carrying(p) && p.position().distanceTo(site.exits().get(2).out()) < 2);
		ctx.waitTicks(30);
		Loots.click(ctx, "close");
		ctx.waitTicks(5);
		Shots.snapNow(ctx, "tunnel_vent");
		go(new Vec3(2260.5, 65, -192), 0, 0);
		until("들어오지 않은 사람은 밖으로 나온다", 5, p -> p.position().distanceTo(site.mouth()) < 2);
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
			until("소리를 듣고 무리가 온다 " + (i + 1), 3, p -> Raid.mobs().size() >= b.mobs().length && !Raid.opened(2) && Raid.boss() == null);
			ctx.waitTicks(4);
			if (i == 1) {
				Shots.snapNow(ctx, "mall_wave");
			}
			quiet();
		}
		go(kr.rift.world.Mall.ARENA.add(-9, 0, 1), -90, -6);
		until("행사장에 지배인이 내려온다", 20, p -> Raid.boss() instanceof kr.rift.mob.Manager);
		ctx.waitTicks(16);
		Shots.snapNow(ctx, "manager_rise");
		ctx.waitTicks(34);
		Shots.snapNow(ctx, "manager_roar");
		int[][] acts = {{kr.rift.mob.Manager.CLAW, 20, 27}, {kr.rift.mob.Manager.SWEEP, 16, 21}, {kr.rift.mob.Manager.LAMPS, 40, 66}, {kr.rift.mob.Manager.LEAP, 30, 46}};
		String[] names = {"claw", "sweep", "lamps", "leap"};
		for (int i = 0; i < acts.length; i++) {
			int[] a = acts[i];
			server(p -> {
				var m = (kr.rift.mob.Manager) Raid.boss();
				m.snapTo(kr.rift.world.Mall.ARENA.x, kr.rift.world.Mall.ARENA.y, kr.rift.world.Mall.ARENA.z, 90, 0);
				m.setYBodyRot(90);
				m.perform(a[0]);
				p.setHealth(p.getMaxHealth());
			});
			go(kr.rift.world.Mall.ARENA.add(-10, 0, 1.5), -92, -8);
			ctx.waitTicks(a[1]);
			Shots.snapNow(ctx, "manager_" + names[i] + "_a");
			ctx.waitTicks(a[2] - a[1]);
			Shots.snapNow(ctx, "manager_" + names[i] + "_b");
			ctx.waitTicks(20);
		}
		server(p -> {
			p.setHealth(p.getMaxHealth());
			Raid.boss().setHealth(Raid.boss().getMaxHealth() * 0.45F);
		});
		until("절반이 되면 달아오른다", 120, p -> Raid.boss().phase() == 2);
		ctx.waitTicks(46);
		Shots.snapNow(ctx, "manager_break");
		until("달아오르기를 마친다", 60, p -> Raid.boss().action() != kr.rift.mob.Boss.BREAK);
		server(p -> Raid.boss().kill(p.level()));
		until("쓰러지면 승강기가 움직인다", 5, p -> Raid.opened(2));
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "manager_fall");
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
