package kr.rift.test;

import java.util.function.Predicate;
import kr.rift.client.fx.Sounds;
import kr.rift.mob.Boss;
import kr.rift.mob.Wreck;
import kr.rift.world.Dock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 항만: 경적을 울려 좌초선을 깨우고, 기술마다 피하는 법이 통하는지 본다. */
final class Docks {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		Vec3 c = Dock.CENTER;
		int seen = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
		ctx.runOnClient(mc -> mc.options.renderDistance().set(9));
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @a " + (Dock.HORN.getX() - 1.6) + " 65 " + (Dock.HORN.getZ() + 0.5) + " 270 24");
		ctx.waitTicks(200);
		Shots.snapNow(ctx, "dock_horn");
		ctx.getInput().pressKey(o -> o.keyUse);
		ctx.waitTicks(8);
		Shots.check(ctx, "경적을 울리면 좌초선이 깨어난다", () -> Minecraft.getInstance().level.getEntitiesOfClass(Wreck.class, new AABB(c, c).inflate(40)).stream().anyMatch(b -> b.action() == Wreck.RISE) && Sounds.PLAYED.getOrDefault("horn", 0) > 0);
		server.runCommand("tp @a " + (c.x - 24) + " 65 " + (c.z - 6) + " -104 -10");
		until(ctx, game, "일어서는 중", 60, b -> b.actionTime > 38);
		Shots.snapNow(ctx, "dock_rise");
		until(ctx, game, "다 일어섰다", 90, b -> b.action() != Wreck.RISE);
		// 시안과 같은 자리: 안벽 쪽 위에서 비스듬히
		server.runCommand("gamemode spectator @a");
		server.runOnServer(s -> Dock.boss().setNoAi(true));
		server.runOnServer(s -> Dock.boss().perform(0));
		server.runOnServer(s -> Dock.boss().setYBodyRot(112));
		server.runCommand("tp @a " + (c.x - 27) + " 79 " + (c.z + 21) + " -128 14");
		ctx.waitTicks(40);
		Shots.snapNow(ctx, "dock_wide");
		server.runCommand("tp @a " + (c.x + 22) + " 74 " + (c.z - 17) + " 52 4");
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "dock_back");
		server.runCommand("gamemode adventure @a");
		server.runOnServer(s -> Dock.boss().setNoAi(false));
		// 기술마다 한 장
		int[][] moves = {{Wreck.SWIPE, 21, 9}, {Wreck.STOMP, 24, 12}, {Wreck.WHIP, 41, 13}, {Wreck.GRAB, 46, 16}, {Wreck.VOLLEY, 44, 17}, {Wreck.BREATH, 60, 13}, {Wreck.RUSH, 41, 20}};
		for (int[] m : moves) {
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				p.setHealth(p.getMaxHealth());
				Wreck b = Dock.boss();
				b.snapTo(c.x, 65, c.z, 90, 0);
				b.setYBodyRot(90);
				p.connection.teleport(c.x - m[2], 65, c.z + 2, -97, -16);
				b.setTarget(p);
				b.perform(m[0]);
			});
			ctx.waitTicks(3);
			until(ctx, game, "기술 " + m[0], 120, b -> b.action() == m[0] && b.actionTime >= m[1]);
			Shots.snapNow(ctx, "dock_move" + m[0]);
		}
		// 사슬: 서 있으면 맞고, 지나갈 때 뛰면 맞지 않는다
		float stand = whip(ctx, game, c, false), jump = whip(ctx, game, c, true);
		System.out.println("사슬 피해 서 있을 때 " + stand + " 뛰었을 때 " + jump);
		Shots.check(ctx, "사슬은 뛰어넘을 수 있다", () -> stand > 0 && jump == 0);
		server.runOnServer(s -> Dock.boss().setHealth(Dock.boss().getMaxHealth() * 0.49F));
		until(ctx, game, "절반에서 달아오른다", 200, b -> b.action() == Boss.BREAK && b.actionTime >= 40);
		Shots.snapNow(ctx, "dock_break");
		until(ctx, game, "두 번째 모습", 90, b -> b.action() != Boss.BREAK && b.phase() == 2);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.setHealth(p.getMaxHealth());
			Dock.boss().perform(Wreck.STOMP);
		});
		until(ctx, game, "결정이 솟는다", 90, b -> b.action() == Wreck.STOMP && b.actionTime >= Wreck.STOMP_HIT + 16);
		Shots.snapNow(ctx, "dock_spikes");
		long money = ctx.computeOnClient(mc -> kr.rift.client.ClientState.purse.money);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.setHealth(p.getMaxHealth());
			Dock.boss().hurtServer(s.overworld(), p.damageSources().genericKill(), 99999);
		});
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "dock_fall");
		Shots.check(ctx, "쓰러뜨리면 돈을 받고 한동안 쉰다", () -> kr.rift.client.ClientState.purse.money >= money + 520_000);
		ctx.runOnClient(mc -> mc.options.renderDistance().set(seen));
	}

	/** 사슬이 한 번 지나가는 동안 잃은 체력. jump 면 닿기 직전에 뛰어오른다. */
	private static float whip(ClientGameTestContext ctx, TestSingleplayerContext game, Vec3 c, boolean jump) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			Wreck b = Dock.boss();
			b.snapTo(c.x, 65, c.z, 90, 0);
			b.setYBodyRot(90);
			p.connection.teleport(c.x - 12, 65, c.z, -90, 0);
			p.removeAllEffects();
			p.setHealth(p.getMaxHealth());
			b.setTarget(p);
			b.perform(Wreck.WHIP);
		});
		wait(ctx, game, "사슬을 든다", 60, false, b -> b.actionTime >= Wreck.WHIP_HIT + 3);
		if (jump) {
			ctx.getInput().holdKeyFor(o -> o.keyJump, 3);
		}
		wait(ctx, game, "사슬이 지나갔다", 60, false, b -> b.actionTime >= Wreck.WHIP_HIT + Wreck.WHIP_SWING + 1);
		return game.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return p.getMaxHealth() - p.getHealth();
		});
	}

	private static void until(ClientGameTestContext ctx, TestSingleplayerContext game, String what, int ticks, Predicate<Wreck> ok) {
		wait(ctx, game, what, ticks, true, ok);
	}

	/** 서버에서 조건이 맞을 때까지. heal 이면 사람이 쓰러지지 않게 채워 준다. */
	private static void wait(ClientGameTestContext ctx, TestSingleplayerContext game, String what, int ticks, boolean heal, Predicate<Wreck> ok) {
		for (int i = 0; i < ticks; i++) {
			boolean done = game.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				if (heal) {
					p.setHealth(p.getMaxHealth());
				}
				return Dock.boss() != null && ok.test(Dock.boss());
			});
			if (done) {
				System.out.println("[확인] 통과 " + what + " " + i + "틱");
				return;
			}
			ctx.waitTicks(1);
		}
		System.out.println("[확인] 실패 " + what);
		throw new AssertionError(what);
	}

	private Docks() {
	}
}
