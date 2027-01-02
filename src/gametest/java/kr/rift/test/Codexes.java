package kr.rift.test;

import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.hud.CodexScreen;
import kr.rift.codex.Codex;
import kr.rift.codex.Deed;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** 도감: 기록이 쌓이고, 화면에 보이고, 보상을 받는다. */
final class Codexes {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		Shots.check(ctx, "지급품은 처음부터 실려 있다", () -> ClientState.notes.gear() == 2 && ClientState.notes.found() == 2);
		game.getServer().runCommand("gamemode adventure @a");
		ctx.waitTicks(4);
		ctx.getInput().pressKey(kr.rift.client.Keys.CODEX);
		ctx.waitTicks(2);
		Shots.check(ctx, "L 키로 도감이 열린다", () -> net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof CodexScreen);
		ctx.waitTicks(6);
		Shots.snapNow(ctx, "codex_new");
		game.getServer().runOnServer(s -> {
			var p = s.getPlayerList().getPlayers().getFirst();
			for (String k : List.of("hound", "sentinel", "jelly", "bulwark", "crawler", "dozer", "colossus", "manager", "lasttrain")) {
				for (int i = 0; i < (k.equals("hound") ? 61 : k.equals("sentinel") ? 18 : 3); i++) {
					Codex.note(p, "kill." + k);
				}
			}
			for (String k : List.of("unique.WIRE", "unique.PILEDRIVER", "unique.MAGPIE", "arm.HAMMER", "arm.RAIL", "fish.CARP", "fish.MINNOW", "fish.EEL", "fish.GLOW", "fish.PERCH", "fish.SHOE", "fish.CATFISH", "raid.ruin", "raid.mall")) {
				Codex.note(p, k);
			}
			Codex.of(p).keep("size.CARP", 742);
			Codex.note(p, "raid.ruin");
		});
		// 한 틱에 수천 번 고치며 보내도 접속이 이어진다. 묶음이 살아 있는 기록을 가리키면 여기서 끊긴다
		game.getServer().runOnServer(s -> {
			var p = s.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i < 2000; i++) {
				Codex.note(p, "stress." + i % 97);
			}
		});
		ctx.waitTicks(20);
		Shots.check(ctx, "기록을 고치며 보내도 접속이 이어진다", () -> net.minecraft.client.Minecraft.getInstance().getConnection() != null && ClientState.notes.of("stress.0") > 0);
		ctx.waitTicks(4);
		for (int[] v : new int[][] {{0, 1}, {0, 5}, {0, 10}, {0, 12}, {1, 4}, {1, 6}, {2, 6}, {2, 10}, {2, 7}, {3, 3}}) {
			ctx.runOnClient(mc -> ((CodexScreen) mc.gui.screen()).show(v[0], v[1]));
			ctx.waitTicks(6);
			Shots.snapNow(ctx, "codex_" + v[0] + "_" + v[1]);
		}
		long before = game.getServer().computeOnServer(s -> Garage.of(s.getPlayerList().getPlayers().getFirst()).money);
		long owed = ctx.computeOnClient(mc -> ClientState.notes.waiting().stream().mapToLong(d -> d.won).sum());
		Loots.click(ctx, "claim");
		ctx.waitTicks(6);
		Shots.check(ctx, "받은 보상은 다시 남지 않는다", () -> ClientState.notes.waiting().isEmpty() && ClientState.notes.paid(Deed.PACK));
		long after = game.getServer().computeOnServer(s -> Garage.of(s.getPlayerList().getPlayers().getFirst()).money);
		Shots.check(ctx, "이룬 업적만큼 돈이 들어온다 " + owed, () -> owed > 0 && after - before == owed);
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.waitTicks(300);      // 앞에서 이룬 업적 소식이 모두 지나가기를 기다린다
		game.getServer().runOnServer(s -> Garage.news(s.getPlayerList().getPlayers().getFirst(), "먼저 온 소식"));
		ctx.waitTicks(4);
		game.getServer().runOnServer(s -> Garage.tip(s.getPlayerList().getPlayers().getFirst(), "나중 안내"));
		ctx.waitTicks(4);
		Shots.check(ctx, "새 안내가 바로 보인다", () -> ClientState.tip.equals("나중 안내"));
		ctx.waitTicks(74);
		Shots.check(ctx, "덮인 소식이 다시 보인다", () -> ClientState.tip.equals("먼저 온 소식") && ClientState.tipLeft > 0);
	}

	private Codexes() {
	}
}
