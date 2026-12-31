package kr.rift.test;

import java.util.List;
import java.util.function.Predicate;
import kr.rift.mob.Bulwark;
import kr.rift.mob.Colossus;
import kr.rift.mob.Crawler;
import kr.rift.mob.Dozer;
import kr.rift.mob.Dynamo;
import kr.rift.mob.LastTrain;
import kr.rift.mob.RiftMob;
import kr.rift.world.Nest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** 몬스터 겉모습 촬영과 행동 확인. 판정은 서버에서 직접 읽는다. */
final class Mobs {
	private static final AABB AREA = new AABB(-40, 60, -40, 160, 90, 90);

	static void gallery(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		server.runCommand("clear @a");
		String[][] put = {{"hound", "-2.6 65 5", "28"}, {"sentinel", "0.6 66 3", "8"}, {"bulwark", "4 65 2", "-20"}};
		for (String[] m : put) {
			server.runCommand("summon rift:" + m[0] + " " + m[1] + " {NoAI:1b,Rotation:[" + m[2] + "f,0f]}");
		}
		ctx.waitTicks(15);
		Shots.snapNow(ctx, "mobs_three");
		server.runCommand("tp @a 0.5 65 18 180 -12");
		clear(game);
		ctx.waitTicks(5);
		server.runCommand("summon rift:colossus 0.5 65 2 {NoAI:1b,Rotation:[-18f,0f]}");
		ctx.waitTicks(15);
		Shots.snapNow(ctx, "mobs_boss");
		clear(game);
	}

	/** 폐역의 셋과 막차. */
	static void below(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		server.runCommand("clear @a");
		String[][] put = {{"crawler", "-3.5 65 3", "40"}, {"dynamo", "0.8 66 0", "8"}, {"dozer", "5 65 1", "-30"}};
		for (String[] m : put) {
			server.runCommand("summon rift:" + m[0] + " " + m[1] + " {NoAI:1b,Rotation:[" + m[2] + "f,0f]}");
		}
		ctx.waitTicks(15);
		Shots.snapNow(ctx, "below_three");
		clear(game);
		server.runCommand("tp @a 0.5 65 18 180 -12");
		ctx.waitTicks(5);
		server.runCommand("summon rift:lasttrain 0.5 65 2 {NoAI:1b,Rotation:[-24f,0f]}");
		ctx.waitTicks(15);
		Shots.snapNow(ctx, "below_boss");
		clear(game);
		server.runCommand("summon rift:lasttrain 0.5 65 2 {NoAI:1b,Rotation:[155f,0f]}");
		ctx.waitTicks(15);
		Shots.snapNow(ctx, "below_back");
		clear(game);
	}

	private static void survive(ClientGameTestContext ctx, TestSingleplayerContext game, String what, int max, Predicate<ServerPlayer> ok) {
		until(ctx, game, what, max, p -> {
			boolean yes = ok.test(p);
			p.setHealth(yes ? p.getHealth() : 20);
			return yes;
		});
	}

	private static net.minecraft.world.phys.Vec3 ahead(RiftMob m, double d) {
		return m.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, m.yBodyRot).scale(d));
	}

	/** 폐역 몬스터 하나를 불러 예고, 판정, 약점을 확인한다. */
	static void below(ClientGameTestContext ctx, TestSingleplayerContext game, String name) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		String mob = name.substring(6);
		server.runCommand("execute as @p at @s run rift spawn " + mob);
		ctx.waitTicks(3);
		switch (mob) {
			case "crawler" -> {
				until(ctx, game, "머리는 단단하고 몸통 끝도 맞는다", 5, p -> mobs(p).stream().anyMatch(m -> m.taken(ahead(m, 5)) < 1 && m.parts().size() == 9 && RiftMob.nearSqr(m, ahead(m, -4.4).add(0, 0.9, 0)) < 0.5));
				until(ctx, game, "돌진하거나 문다", 300, p -> doing(p, Crawler.RUSH, 12) || doing(p, Crawler.BITE, 12));
				Shots.snapNow(ctx, "below_crawler_rush");
				survive(ctx, game, "몸을 세우면 배가 약점", 500, p -> mobs(p).stream().anyMatch(m -> m.action() == Crawler.BITE && m.actionTime >= 14 && m.actionTime < 20 && m.taken(ahead(m, 5)) > 1));
				look(ctx, -1);
				Shots.snapNow(ctx, "below_crawler_bite");
				until(ctx, game, "맞으면 다친다", 300, p -> p.getHealth() < 20);
			}
			case "dynamo" -> {
				until(ctx, game, "발밑에 표시하고", 300, p -> doing(p, Dynamo.BOLTS, 24) || doing(p, Dynamo.NOVA, 20));
				look(ctx, -1);
				Shots.snapNow(ctx, "below_dynamo_mark");
				until(ctx, game, "가만히 있으면 맞는다", 300, p -> p.getHealth() < 20);
				heal(game);
				until(ctx, game, "방전한 뒤 심이 드러난다", 200, p -> mobs(p).stream().anyMatch(m -> m.action() == Dynamo.OPEN && m.actionTime >= 14 && m.taken(p.position()) > 1));
				look(ctx, -1);
				Shots.snapNow(ctx, "below_dynamo_open");
			}
			case "dozer" -> {
				until(ctx, game, "앞은 막히고 뒤가 약점", 5, p -> mobs(p).stream().anyMatch(m -> m.taken(ahead(m, 5)) < 0.5F && m.taken(ahead(m, -5)) == 2));
				survive(ctx, game, "곧장 돌진한다", 400, p -> doing(p, Dozer.CHARGE, Dozer.CHARGE_GO + 4));
				Shots.snapNow(ctx, "below_dozer_charge");
				survive(ctx, game, "맞으면 다친다", 500, p -> p.getHealth() < 20);
			}
			default -> {
				look(ctx, -1);
				ctx.waitTicks(15);
				Shots.snapNow(ctx, "below_boss_1");
				Shots.check(ctx, "보스 이름과 체력 막대", () -> net.minecraft.client.Minecraft.getInstance().level.getEntitiesOfClass(kr.rift.mob.Boss.class, AREA).size() == 1);
				until(ctx, game, "막차가 공격한다", 400, p -> mobs(p).getFirst().action() >= 4);
				survive(ctx, game, "맞으면 다친다", 600, p -> p.getHealth() < 20);
				int[][] moves = {{LastTrain.CHARGE, 34}, {LastTrain.BREATH, 50}, {LastTrain.THROW, 40}, {LastTrain.PUNCH, 22}};
				for (int[] m : moves) {
					server.runOnServer(s -> {
						ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
						RiftMob b = mobs(p).getFirst();
						b.snapTo(0.5, 65, 0.5, -90, 0);
						b.setYBodyRot(-90);
						double d = m[0] == LastTrain.PUNCH ? 7 : 14;
						p.teleportTo(0.5 + d, 65, 0.5);
						p.setHealth(20);
						((LastTrain) b).perform(m[0]);
					});
					survive(ctx, game, "행동 " + m[0], 120, p -> doing(p, m[0], m[1]));
					look(ctx, -1);
					Shots.snapNow(ctx, "below_boss_" + m[0]);
				}
				server.runOnServer(s -> mobs(s.getPlayerList().getPlayers().getFirst()).getFirst().setHealth(100));
				survive(ctx, game, "절반에서 달아오른다", 40, p -> mobs(p).getFirst().phase() == 2 && mobs(p).getFirst().action() == LastTrain.BREAK);
				survive(ctx, game, "변신 중", 60, p -> doing(p, LastTrain.BREAK, 38));
				look(ctx, -1);
				Shots.snapNow(ctx, "below_boss_2");
				server.runOnServer(s -> {
					ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					mobs(p).getFirst().hurtServer(p.level(), p.damageSources().genericKill(), 10000);
				});
				survive(ctx, game, "변신 중에는 무적", 1, p -> !mobs(p).isEmpty() && mobs(p).getFirst().isAlive());
				survive(ctx, game, "변신이 끝나면", 90, p -> mobs(p).getFirst().action() != LastTrain.BREAK);
				server.runOnServer(s -> {
					ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					mobs(p).getFirst().hurtServer(p.level(), p.damageSources().genericKill(), 10000);
				});
				until(ctx, game, "쓰러지고 사라진다", 90, p -> mobs(p).isEmpty());
			}
		}
		clear(game);
		heal(game);
	}

	/** 다음 촬영이나 확인에 섞이지 않게 바로 없앤다. */
	private static void clear(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> mobs(s.getPlayerList().getPlayers().getFirst()).forEach(net.minecraft.world.entity.Entity::discard));
	}

	static List<RiftMob> mobs(ServerPlayer p) {
		return p.level().getEntitiesOfClass(RiftMob.class, AREA);
	}

	/** 조건이 될 때까지 기다리며 플레이어는 죽지 않게 둔다. */
	static void until(ClientGameTestContext ctx, TestSingleplayerContext game, String what, int max, Predicate<ServerPlayer> ok) {
		for (int i = 0; i < max; i++) {
			if (game.getServer().computeOnServer(s -> ok.test(s.getPlayerList().getPlayers().getFirst()))) {
				System.out.println("[확인] 통과 " + what + " (" + i + "틱)");
				return;
			}
			ctx.waitTick();
		}
		String state = game.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return p.getHealth() + " " + p.position() + " " + mobs(p).stream().map(m -> m.getType() + " 행동 " + m.action() + " " + m.actionTime + " " + m.position() + " hp " + m.getHealth()).toList();
		});
		System.out.println("[확인] 실패 " + what + " " + state);
		throw new AssertionError(what + " " + state);
	}

	private static void heal(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setHealth(20));
	}

	private static boolean doing(ServerPlayer p, int action, int time) {
		return mobs(p).stream().anyMatch(m -> m.action() == action && m.actionTime >= time);
	}

	static void hunt(ClientGameTestContext ctx, TestSingleplayerContext game, String name) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		String mob = name.equals("boss") ? "colossus" : name.substring(5);
		server.runCommand("execute as @p at @s run rift spawn " + mob + (mob.equals("hound") ? " 3" : ""));
		ctx.waitTicks(3);
		switch (mob) {
			case "hound" -> {
				until(ctx, game, "사냥개가 몸을 낮춘다", 200, p -> doing(p, RiftMob.WINDUP, 9));
				look(ctx, RiftMob.WINDUP);
				Shots.snapNow(ctx, name + "_crouch");
				until(ctx, game, "사냥개가 문다", 200, p -> p.getHealth() < 20);
				until(ctx, game, "한꺼번에 덮치는 건 둘까지", 1, p -> mobs(p).stream().filter(m -> m.action() == 1 || m.action() == 2).count() <= 2);
			}
			case "sentinel" -> {
				until(ctx, game, "가로등이 힘을 모은다", 200, p -> doing(p, RiftMob.WINDUP, 20));
				look(ctx, RiftMob.WINDUP);
				Shots.snapNow(ctx, name + "_charge");
				until(ctx, game, "가만히 있으면 광선에 맞는다", 60, p -> p.getHealth() < 20);
				Shots.snapNow(ctx, name + "_ray");
				heal(game);
				until(ctx, game, "다시 조준이 굳는다", 200, p -> doing(p, RiftMob.WINDUP, 28));
				game.getServer().runCommand("tp @p ~ ~ ~4");
				until(ctx, game, "발사 끝", 30, p -> doing(p, RiftMob.RECOVER, 1));
				until(ctx, game, "조준이 굳은 뒤 비키면 안 맞는다", 1, p -> p.getHealth() == 20);
			}
			case "bulwark" -> {
				until(ctx, game, "정면은 막히고 등은 약점", 5, p -> mobs(p).stream().anyMatch(m -> m instanceof Bulwark b
					&& b.taken(b.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, b.yBodyRot).scale(5))) < 1 && b.taken(b.position().subtract(net.minecraft.world.phys.Vec3.directionFromRotation(0, b.yBodyRot).scale(5))) > 1));
				until(ctx, game, "방벽 거인이 다가와 친다", 300, p -> doing(p, Bulwark.BASH, 12) || doing(p, Bulwark.SLAM, 18));
				Shots.snapNow(ctx, name + "_windup");
				until(ctx, game, "맞으면 다친다", 60, p -> p.getHealth() < 20);
			}
			default -> {
				look(ctx, -1);
				ctx.waitTicks(15);
				Shots.snapNow(ctx, "boss_1");
				until(ctx, game, "거인이 공격한다", 300, p -> mobs(p).getFirst().action() >= 4);
				until(ctx, game, "맞으면 다친다", 200, p -> p.getHealth() < 20);
				heal(game);
				server.runOnServer(s -> mobs(s.getPlayerList().getPlayers().getFirst()).getFirst().setHealth(80));
				until(ctx, game, "체력 절반에서 껍질이 터진다", 20, p -> ((Colossus) mobs(p).getFirst()).phase() == 2 && mobs(p).getFirst().action() == Colossus.BREAK);
				server.runCommand("tp @p 20 65 0.5 90 -10");
				until(ctx, game, "변신 중", 60, p -> doing(p, Colossus.BREAK, 33));
				look(ctx, -1);
				Shots.snapNow(ctx, "boss_2");
				heal(game);
				until(ctx, game, "결정 가시", 500, p -> {
					p.setHealth(20);
					return doing(p, Colossus.SPIKES, Colossus.SPIKES_HIT + 9);
				});
				look(ctx, -1);
				Shots.snapNow(ctx, "boss_spikes");
				until(ctx, game, "빨간불", 900, p -> {
					p.setHealth(20);
					return doing(p, Colossus.SIGNAL, Colossus.AMBER + 8);
				});
				look(ctx, -1);
				Shots.snapNow(ctx, "boss_signal");
				// 길이 막혀 다가오지 못하면 뛰어서 덮친다
				heal(game);
				server.runCommand("tp @p 30 65 0.5 90 -10");
				server.runOnServer(s -> {
					var b = mobs(s.getPlayerList().getPlayers().getFirst()).getFirst();
					b.snapTo(0.5, 65, 0.5, -90, 0);
					b.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
				});
				until(ctx, game, "멀리서 버티면 뛰어온다", 400, p -> {
					p.setHealth(20);
					return doing(p, Colossus.STOMP, 21) && mobs(p).getFirst().getY() > 66;
				});
				Shots.snapNow(ctx, "boss_leap");
				until(ctx, game, "가까이 내려선다", 60, p -> {
					p.setHealth(20);
					return mobs(p).getFirst().onGround() && mobs(p).getFirst().distanceTo(p) < 14;
				});
				server.runOnServer(s -> {
					ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					mobs(p).getFirst().hurtServer(p.level(), p.damageSources().genericKill(), 1000);
				});
				until(ctx, game, "쓰러지고 사라진다", 90, p -> mobs(p).isEmpty());
			}
		}
		clear(game);
		heal(game);
	}

	/** 침식 거리에 들어가 무리를 차례로 잡고 거인까지 끝낸다. */
	static void nest(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("clear @a");
		server.runCommand("gamemode adventure @a");
		until(ctx, game, "들어가면 첫 무리가 온다", 200, p -> Nest.alive().size() == 3);
		until(ctx, game, "맨손이면 무기를 받는다", 1, p -> p.getInventory().getItem(0).is(kr.rift.item.RiftItems.get("mana_rifle")));
		heal(game);
		ctx.waitTicks(12);
		look(ctx, -1);
		Shots.snapNow(ctx, "nest_wave1");
		Shots.check(ctx, "목표 표시", () -> kr.rift.client.ClientState.now.goalKind() == Nest.KILL && kr.rift.client.ClientState.now.goalMax() == 3);
		server.runCommand("tp @p 0.5 65 0.5");
		until(ctx, game, "떠나면 균열이 가라앉는다", 460, p -> Nest.wave() < 0 && Nest.alive().isEmpty());
		ctx.waitTicks(3);
		Shots.check(ctx, "거리 안내", () -> kr.rift.client.ClientState.now.goalKind() == Nest.GO && kr.rift.client.ClientState.now.goal() > 80);
		server.runCommand("tp @p 84 65 71 245 0");
		int[] sizes = {3, 3, 3, 1};
		for (int w = 0; w < 4; w++) {
			int n = w;
			until(ctx, game, (w + 1) + "번째 무리", 300, p -> {
				p.setHealth(20);
				return Nest.wave() == n && Nest.alive().size() == sizes[n];
			});
			if (w == 2 || w == 3) {
				ctx.waitTicks(10);
				look(ctx, -1);
				Shots.snapNow(ctx, "nest_wave" + (w + 1));
			}
			server.runOnServer(s -> List.copyOf(Nest.alive()).forEach(m -> m.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 10000)));
		}
		until(ctx, game, "다 잡으면 끝난다", 200, p -> Nest.wave() < 0);
		ctx.waitTicks(3);
		Shots.check(ctx, "되찾았다", () -> kr.rift.client.ClientState.now.goalKind() == Nest.CLEARED);
		until(ctx, game, "다음 단계가 열리고 전리품이 남는다", 1, p -> kr.rift.gear.Armory.of(p).stage == 2 && kr.rift.gear.Armory.of(p).shards >= 25);
		ctx.waitTicks(120);
		until(ctx, game, "바로 다시 나오지 않는다", 1, p -> Nest.wave() < 0 && Nest.alive().isEmpty());
	}

	/** 그 행동을 하는 몬스터(-1 은 아무나)를 바라본다. */
	private static void look(ClientGameTestContext ctx, int action) {
		ctx.runOnClient(mc -> mc.level.getEntitiesOfClass(RiftMob.class, AREA, m -> action < 0 || m.action() == action).stream().findFirst()
			.ifPresent(m -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.position().add(0, m.getBbHeight() * 0.55, 0))));
	}
}
