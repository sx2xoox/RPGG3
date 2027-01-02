package kr.rift.test;

import java.util.Random;
import java.util.function.Consumer;
import kr.rift.client.ClientState;
import kr.rift.codex.Codex;
import kr.rift.gear.Armory;
import kr.rift.gear.Grade;
import kr.rift.mob.Alpha;
import kr.rift.mob.Boss;
import kr.rift.mob.Elite;
import kr.rift.mob.Golem;
import kr.rift.mob.Lamppost;
import kr.rift.mob.RiftMob;
import kr.rift.mob.Teller;
import kr.rift.world.Hunt;
import kr.rift.world.Roads;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 정예 변이 셋과 매표원: 겉모습, 행동마다의 판정, 출현부터 보상까지. */
final class Elites {
	private final ClientGameTestContext ctx;
	private final TestSingleplayerContext game;

	private Elites(ClientGameTestContext ctx, TestSingleplayerContext game) {
		this.ctx = ctx;
		this.game = game;
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game, String name) {
		Elites e = new Elites(ctx, game);
		game.getServer().runCommand("gamemode adventure @a");
		game.getServer().runCommand("clear @a");
		switch (name) {
			case "elite_look" -> e.look();
			case "elite_hunt" -> e.hunt();
			case "elite_teller" -> e.fight("teller", new int[][] {{Teller.RISE, 40, 20}, {Teller.SLAM, 24, 11}, {Teller.SLAM, 29, 11}, {Teller.SWIPE, 17, 12}, {Teller.HORSES, 36, 17}, {Teller.HORSES, 52, 17}, {Teller.WHEEL, 44, 19}, {Teller.FURNACE, 46, 17}, {Teller.STAGGER, 24, 16}});
			case "elite_alpha" -> e.fight("hound_elite", new int[][] {{Alpha.POUNCE, 14, 11}, {Alpha.POUNCE, 27, 13}, {Alpha.RAKE, 12, 8}, {Alpha.VOLLEY, 30, 12}, {Alpha.HOWL, 22, 10}});
			case "elite_lamp" -> e.fight("sentinel_elite", new int[][] {{Lamppost.BITE, 15, 11}, {Lamppost.SHOCK, 50, 14}, {Lamppost.SINK, 16, 11}, {Lamppost.RISE, 24, 13}});
			default -> e.fight("bulwark_elite", new int[][] {{Golem.SMASH, 24, 11}, {Golem.SMASH, 31, 11}, {Golem.SWING, 20, 10}, {Golem.RUSH, 34, 17}, {Golem.THROW, 20, 14}, {Golem.STUN, 24, 11}});
		}
		game.getServer().runOnServer(s -> Mobs.mobs(me(s)).forEach(net.minecraft.world.entity.Entity::discard));
		e.server(p -> p.setHealth(p.getMaxHealth()));
	}

	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private void server(Consumer<ServerPlayer> what) {
		game.getServer().runOnServer(s -> what.accept(me(s)));
	}

	private void alive(String what, int max, java.util.function.Predicate<ServerPlayer> ok) {
		Mobs.until(ctx, game, what, max, p -> {
			p.setHealth(p.getMaxHealth());
			return ok.test(p);
		});
	}

	private void look() {
		String[][] all = {{"hound_elite", "0.5 65 3", "-32"}, {"sentinel_elite", "0.5 65 2", "-14"}, {"bulwark_elite", "0.5 65 2", "-28"}, {"teller", "0.5 65 0", "-24"}};
		for (String[] m : all) {
			boolean big = m[0].equals("teller");
			game.getServer().runCommand("tp @a 0.5 65 " + (big ? 19 : m[0].equals("hound_elite") ? 12 : 15) + " 180 " + (big ? -13 : m[0].equals("hound_elite") ? -4 : -11));
			game.getServer().runCommand("summon rift:" + m[0] + " " + m[1] + " {NoAI:1b,Rotation:[" + m[2] + "f,0f]}");
			ctx.waitTicks(16);
			Shots.snapNow(ctx, "elite_" + m[0]);
			if (big) {
				server(p -> Mobs.mobs(p).forEach(net.minecraft.world.entity.Entity::discard));
				game.getServer().runCommand("summon rift:teller 0.5 65 0 {NoAI:1b,Rotation:[150f,0f]}");
				ctx.waitTicks(16);
				Shots.snapNow(ctx, "elite_teller_back");
			}
			server(p -> Mobs.mobs(p).forEach(net.minecraft.world.entity.Entity::discard));
			ctx.waitTicks(3);
		}
	}

	/** 행동을 하나씩 시켜 그 순간을 찍는다. acts: 행동, 찍을 틱, 떨어진 거리. */
	private void fight(String mob, int[][] acts) {
		game.getServer().runCommand("execute as @p at @s run rift spawn " + mob);
		ctx.waitTicks(3);
		for (int[] a : acts) {
			server(p -> {
				RiftMob m = Mobs.mobs(p).stream().filter(x -> x instanceof Elite || x instanceof Boss).findFirst().orElseThrow();
				m.snapTo(0.5, 65, 0.5, -90, 0);
				m.setYBodyRot(-90);
				m.setHealth(m.getMaxHealth());
				m.setTarget(p);
				p.teleportTo(0.5 + a[2], 65, 1.5);
				if (m instanceof Elite e) {
					e.perform(a[0]);
				} else {
					((Teller) m).perform(a[0]);
				}
			});
			alive("행동 " + a[0], 120, p -> Mobs.mobs(p).stream().anyMatch(m -> m.action() == a[0] && m.actionTime >= a[1]));
			ctx.runOnClient(mc -> mc.level.getEntitiesOfClass(RiftMob.class, mc.player.getBoundingBox().inflate(40), m -> m instanceof Elite || m instanceof Boss).stream().findFirst()
				.ifPresent(m -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.position().add(0, Math.min(5, m.getBbHeight() * 0.5), 0))));
			Shots.snapNow(ctx, "elite_" + mob + "_" + a[0] + "_" + a[1]);
		}
		server(p -> Mobs.mobs(p).forEach(m -> {
			if (m instanceof Elite e) {
				e.perform(0);
			}
		}));
		alive("맨몸으로 서 있으면 맞는다", 900, p -> p.hurtTime > 0);
		if (mob.equals("teller")) {
			server(p -> Mobs.mobs(p).forEach(m -> m.setHealth(m.getMaxHealth() * 0.49F)));
			alive("절반에서 폭풍이 시작된다", 60, p -> Mobs.mobs(p).stream().anyMatch(m -> m.action() == Boss.BREAK && m.actionTime > Teller.BREAK_HIT));
			Shots.snapNow(ctx, "elite_teller_break");
		}
		server(p -> Mobs.mobs(p).forEach(m -> m.hurtServer(p.level(), p.damageSources().genericKill(), 1000000)));
		server(p -> Mobs.mobs(p).forEach(m -> m.hurtServer(p.level(), p.damageSources().genericKill(), 1000000)));
		alive("쓰러지고 사라진다", 200, p -> {
			Mobs.mobs(p).forEach(m -> m.hurtServer(p.level(), p.damageSources().genericKill(), 1000000));
			return Mobs.mobs(p).isEmpty();
		});
	}

	/** 출현 → 표시 → 가까이 가면 나타남 → 떠나면 거둠 → 쓰러뜨리면 보상. */
	private void hunt() {
		server(p -> {
			Armory.of(p).stage = 3;
			Hunt.stop();
			if (!Hunt.start(p.level(), p.position(), 0) || Hunt.start(p.level(), p.position(), 1)) {
				throw new AssertionError("하나만 나와야 한다");
			}
		});
		ctx.waitTicks(25);
		Shots.check(ctx, "지도에 뜬다", () -> ClientState.hunt.kind() == 0 && ClientState.hunt.left() > 500);
		Vec3 at = game.getServer().computeOnServer(s -> Hunt.center());
		server(p -> {
			int i = Roads.near(at.x, true), j = Roads.near(at.z, false);
			if (!Roads.blocked(i, j, 0) || Hunt.elite() != null) {
				throw new AssertionError("길이 막히고 아직 나오지 않아야 한다");
			}
		});
		ctx.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at.add(0, 7, 0)));
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "elite_hunt_mark");
		server(p -> p.teleportTo(at.x + 14, at.y, at.z + 2));
		alive("다가가면 나타난다", 200, p -> Hunt.elite() != null && Hunt.elite().isAlive() && Hunt.elite().stage == 3);
		ctx.waitTicks(20);
		ctx.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at.add(0, 2, 0)));
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "elite_hunt_street");
		int had = game.getServer().computeOnServer(s -> Armory.of(me(s)).shards);
		int seen = game.getServer().computeOnServer(s -> Codex.of(me(s)).of("hunt"));
		server(p -> Hunt.elite().hurtServer(p.level(), p.damageSources().genericKill(), 1000000));
		alive("보상과 기록이 남는다", 100, p -> Armory.of(p).shards >= had + 14 && Codex.of(p).of("hunt") == seen + 1);
		alive("끝나면 길이 열린다", 200, p -> Hunt.elite() == null && !Roads.blocked(Roads.near(at.x, true), Roads.near(at.z, false), 0));
		ctx.waitTicks(20);
		Shots.check(ctx, "표시가 사라진다", () -> ClientState.hunt.kind() < 0);
		server(p -> {
			var r = new Random(4);
			for (int k = 0; k < 200; k++) {
				var got = kr.rift.gear.Loot.drop(Armory.of(p), "hound_elite", 3, r);
				if (got.size() != 1 || got.getFirst().grade() == Grade.COMMON) {
					throw new AssertionError("정예는 고급 이상을 하나 준다");
				}
			}
		});
	}
}
