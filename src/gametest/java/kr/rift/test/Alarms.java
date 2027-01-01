package kr.rift.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kr.rift.client.ClientState;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.mob.Boss;
import kr.rift.mob.Jelly;
import kr.rift.mob.RiftMob;
import kr.rift.mob.Titan;
import kr.rift.street.Car;
import kr.rift.world.Alarm;
import kr.rift.world.Roads;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** 도시 침식 경보를 처음부터 끝까지 겪어 본다. */
final class Alarms {
	private static final BlockPos LOW = new BlockPos(-32, 56, -34), HIGH = new BlockPos(28, 108, 26);

	private static ServerPlayer me(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static Map<BlockPos, BlockState> blocks(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(s -> {
			Map<BlockPos, BlockState> m = new HashMap<>();
			BlockPos.betweenClosed(LOW, HIGH).forEach(p -> m.put(p.immutable(), s.overworld().getBlockState(p)));
			return m;
		});
	}

	private static void stand(ClientGameTestContext ctx, TestSingleplayerContext game, double x, double y, double z, float yaw, float pitch) {
		game.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		ctx.waitTicks(4);
	}

	/** 기다리는 동안 죽지 않는다. */
	private static void wait(ClientGameTestContext ctx, TestSingleplayerContext game, String what, int max, java.util.function.Predicate<ServerPlayer> ok) {
		Mobs.until(ctx, game, what, max, p -> {
			p.setHealth(p.getMaxHealth());
			return ok.test(p);
		});
	}

	private static void slay(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> List.copyOf(Alarm.alive()).forEach(m -> m.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 100000)));
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode creative @a");
		server.runOnServer(s -> {
			me(s).getAbilities().flying = true;
			me(s).onUpdateAbilities();
			Combat.armIfEmpty(me(s));
			Armory.of(me(s)).stage = 2;
			Armory.refresh(me(s));
		});
		stand(ctx, game, 8.5, 66.5, 8.5, 135, -14);
		ctx.waitTicks(40);
		Map<BlockPos, BlockState> before = blocks(game);
		server.runCommand("rift alarm 260");
		ctx.waitTicks(70);
		Shots.check(ctx, "경보가 화면에 뜬다", () -> ClientState.alarm.state() == Alarm.WARN && ClientState.alarm.i() == 0 && ClientState.alarm.j() == 0 && ClientState.alarm.arm() == 0);
		Shots.snapNow(ctx, "alarm_warn");
		Mobs.until(ctx, game, "예고가 끝나면 갈라진다", 260, p -> Alarm.state() == Alarm.FIGHT);
		ctx.waitTicks(8);
		Shots.snapNow(ctx, "alarm_crack");
		ctx.waitTicks(80);
		Shots.snapNow(ctx, "alarm_look");
		stand(ctx, game, 6, 76, 10, 160, 48);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "alarm_high");
		stand(ctx, game, 7, 66, -6, 20, 14);
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "alarm_back");
		Map<BlockPos, BlockState> open = blocks(game);
		long changed = before.entrySet().stream().filter(e -> open.get(e.getKey()) != e.getValue()).count();
		Mobs.until(ctx, game, "땅이 갈라지고 길이 막힌다 (" + changed + "칸)", 1, p -> changed > 400 && Roads.blocked(0, 0, 0) && Roads.blocked(0, 1, 0) && !Roads.open(0, 0, 1)
			&& p.level().getEntitiesOfClass(Car.class, new AABB(-30, 60, -30, 30, 80, 30)).size() == 3);
		Mobs.until(ctx, game, "구경만 하는 사람에게는 몬스터가 나오지 않는다", 1, p -> Alarm.alive().isEmpty());

		// 첫 무리
		server.runCommand("gamemode adventure @a");
		stand(ctx, game, 8.5, 65, 9.5, 135, -6);
		wait(ctx, game, "첫 무리가 나온다", 160, p -> Alarm.alive().size() == 3);
		wait(ctx, game, "해파리가 머리 위로 떠온다", 200, p -> Alarm.alive().stream().anyMatch(m -> m instanceof Jelly && m.action() == RiftMob.WINDUP && m.actionTime > 14));
		Mobs.look(ctx, -1);
		Shots.snapNow(ctx, "alarm_wave");
		Shots.check(ctx, "처치 수를 보인다", () -> ClientState.alarm.size() == 3);
		server.runOnServer(s -> List.copyOf(Alarm.alive()).stream().filter(m -> !(m instanceof Jelly)).forEach(m -> m.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 100000)));
		boolean[] hurt = {false};
		Mobs.until(ctx, game, "서 있으면 전기에 맞는다", 200, p -> {
			hurt[0] |= p.getHealth() < p.getMaxHealth() - 1;
			if (!hurt[0]) {
				p.setHealth(p.getMaxHealth());
			}
			return hurt[0];
		});
		wait(ctx, game, "쏜 뒤에는 낮게 내려온다", 60, p -> Alarm.alive().stream().anyMatch(m -> m instanceof Jelly && m.action() == RiftMob.RECOVER && m.getY() - p.getY() < 2.2));
		Mobs.look(ctx, -1);
		Shots.snapNow(ctx, "alarm_jelly");
		slay(game);
		for (int w = 1; w < 3; w++) {
			int n = w;
			wait(ctx, game, (w + 1) + "번째 무리", 260, p -> Alarm.wave() == n && Alarm.alive().size() == 4);
			slay(game);
		}

		// 바위거인
		stand(ctx, game, 2.5, 65, 14.5, 180, -12);
		wait(ctx, game, "바위거인이 일어선다", 300, p -> Alarm.state() == Alarm.GIANT && Alarm.titan() != null);
		ctx.waitTicks(56);
		Shots.snapNow(ctx, "alarm_rise");
		wait(ctx, game, "싸울 채비를 한다", 120, p -> Alarm.titan().action() != Titan.RISE);
		Mobs.until(ctx, game, "사거리를 보고 서 있다", 1, p -> Math.abs(net.minecraft.util.Mth.wrapDegrees(Alarm.titan().yBodyRot)) < 15);
		Shots.snapNow(ctx, "alarm_titan");
		act(game, Titan.THROW);
		ctx.waitTicks(Titan.THROW_HIT + 14);
		Shots.snapNow(ctx, "alarm_throw");
		act(game, Titan.BEAM);
		ctx.waitTicks(Titan.BEAM_ON + 24);
		Shots.snapNow(ctx, "alarm_beam");
		Mobs.until(ctx, game, "핵이 열리면 피해가 커진다", 1, p -> Alarm.titan().open() && Alarm.titan().taken(p.position()) > 1.5F);
		hurt[0] = false;
		act(game, Titan.BEAM);
		Mobs.until(ctx, game, "가만히 서 있으면 광선에 맞는다", 110, p -> {
			hurt[0] |= p.getHealth() < p.getMaxHealth() - 1;
			if (!hurt[0]) {
				p.setHealth(p.getMaxHealth());
			}
			return hurt[0];
		});
		stand(ctx, game, 1.5, 65, -30, 180, -40);
		act(game, Titan.STOMP);
		ctx.waitTicks(Titan.STOMP_HIT + 4);
		Shots.snapNow(ctx, "alarm_stomp");
		stand(ctx, game, 2.5, 65, 12.5, 180, -12);
		server.runOnServer(s -> Alarm.titan().setHealth(Alarm.titan().getMaxHealth() * 0.49F));
		wait(ctx, game, "절반에서 깨진다", 160, p -> Alarm.titan().action() == Boss.BREAK && Alarm.titan().actionTime > Titan.BREAK_HIT + 6);
		Shots.snapNow(ctx, "alarm_break");
		wait(ctx, game, "다시 움직인다", 80, p -> Alarm.titan().action() != Boss.BREAK);
		int shards = server.computeOnServer(s -> Armory.of(me(s)).shards);
		server.runOnServer(s -> {
			Titan t = Alarm.titan();
			t.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 1000000);
		});
		ctx.waitTicks(40);
		Shots.snapNow(ctx, "alarm_fall");
		wait(ctx, game, "거인이 쓰러지면 균열이 닫힌다", 200, p -> Alarm.state() == Alarm.CLOSED);
		Mobs.until(ctx, game, "멀리 있어도 몫을 받는다", 1, p -> Armory.of(p).shards >= shards + 40);
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "alarm_closed");

		// 정리
		Mobs.until(ctx, game, "끝나면 지원 차량이 돌아간다", 340, p -> Alarm.state() == Alarm.NONE && p.level().getEntitiesOfClass(Car.class, new AABB(-30, 60, -30, 30, 80, 30)).isEmpty());
		Mobs.until(ctx, game, "메우기 전까지는 길이 막혀 있다", 1, p -> Roads.blocked(0, 0, 0));
		stand(ctx, game, -0.5, 60, 0.5, 180, 0);
		ctx.waitTicks(10);
		Mobs.until(ctx, game, "구덩이에 서 있다", 1, p -> p.getY() < 64);
		server.runOnServer(s -> Alarm.mend(s.overworld()));
		ctx.waitTicks(6);
		Mobs.until(ctx, game, "메울 때 길 위로 올라온다", 1, p -> p.getY() >= 64.8 && !p.isInWall());
		Map<BlockPos, BlockState> after = blocks(game);
		// 신호등은 그사이 바뀌었을 수 있다
		List<String> left = before.entrySet().stream().filter(e -> after.get(e.getKey()).getBlock() != e.getValue().getBlock() && !e.getValue().toString().contains("signal")).limit(5).map(e -> e.getKey() + " " + e.getValue() + " → " + after.get(e.getKey())).toList();
		Mobs.until(ctx, game, "모두 제자리로 돌아온다 " + left, 1, p -> left.isEmpty() && !Roads.blocked(0, 0, 0));
		stand(ctx, game, 8.5, 66.5, 8.5, 135, -14);
		ctx.waitTicks(30);
		Shots.snapNow(ctx, "alarm_after");
	}

	private static void act(TestSingleplayerContext game, int action) {
		game.getServer().runOnServer(s -> Alarm.titan().perform(action));
	}
}
