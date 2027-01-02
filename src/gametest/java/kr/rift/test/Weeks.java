package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.client.ClientState;
import kr.rift.client.hud.WeekScreen;
import kr.rift.codex.Codex;
import kr.rift.gear.Armory;
import kr.rift.ride.Garage;
import kr.rift.week.Board;
import kr.rift.week.Bounty;
import kr.rift.week.Weekly;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/** 주간 의뢰: 기록이 쌓이고, 순위가 서고, 보상을 받고, 주가 바뀌면 남은 몫이 들어온다. */
final class Weeks {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	@SuppressWarnings("unchecked")
	private static void rivals(net.minecraft.server.MinecraftServer s) {
		try {
			var f = Weekly.class.getDeclaredField("BOARD");
			f.setAccessible(true);
			Board b = Weekly.board(s);
			Map<String, Board.Row> rows = new HashMap<>(b.rows());
			String[] names = {"새벽배송", "한강갈매기", "막차놓침", "두부한모", "골목대장", "참치마요", "우산두고옴", "야간순찰"};
			int[] scores = {28_420, 19_850, 12_300, 7_640, 5_210, 2_480, 1_900, 760}, best = {5_931, 7_204, 6_480, 8_873, 0, 11_020, 0, 0};
			for (int i = 0; i < names.length; i++) {
				rows.put(new UUID(7, i * 77L + 1).toString(), new Board.Row(names[i], scores[i], best[i], Map.of(), List.of()));
			}
			s.overworld().setAttached((AttachmentType<Board>) f.get(null), new Board(b.week(), Map.copyOf(rows), b.owed()));
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var in = ctx.getInput();
		game.getServer().runCommand("gamemode adventure @a");
		// 걸리는 의뢰가 날마다 달라지지 않게 정한 주로 옮긴다: 큰 것부터, 들개 신고, 시간 엄수, 문 앞 배송
		long week = 3000;
		while (Bounty.of(week).getFirst() != Bounty.BIG || Bounty.of(week).get(1) != Bounty.STRAYS) {
			week++;
		}
		long target = week;
		game.getServer().runOnServer(s -> Weekly.skew = Board.end(target) - 4 * 86400 - 45300 - System.currentTimeMillis() / 1000);
		ctx.waitTicks(4);
		in.pressKey(InputConstants.KEY_J);
		ctx.waitTicks(8);
		Shots.check(ctx, "J 키로 주간 의뢰가 열린다", () -> Minecraft.getInstance().gui.screen() instanceof WeekScreen && ClientState.week.week() == target);
		Shots.snapNow(ctx, "week_new");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = me(s);
			for (int i = 0; i < 50; i++) {
				Codex.note(p, "kill.hound");
			}
			Codex.note(p, "kill.colossus");
			Codex.note(p, "kill.manager");
			for (int i = 0; i < 4; i++) {
				Codex.note(p, "parcel");
			}
			Codex.note(p, "raid.mall");
			Weekly.escaped(p, 7_455, 5_000);
			Weekly.escaped(p, 9_000, 1_000);
			rivals(s);
		});
		Loots.click(ctx, "refresh");
		ctx.waitTicks(8);
		Board.Row r = ctx.computeOnClient(mc -> ClientState.week.mine());
		Shots.check(ctx, "기록이 쌓인다 " + r, () -> Bounty.BIG.progress(r.notes()) == 2 && Bounty.STRAYS.done(r.notes()) && r.notes().get("early") == 1 && r.best() == 7_455 && r.score() == 50 * 4 + 320 + 420 + 240 + 600 + 500);
		Shots.check(ctx, "순위가 선다", () -> ClientState.week.rank() == 7 && ClientState.week.people() == 9);
		Shots.snapNow(ctx, "week_board");
		Loots.click(ctx, "next");
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "week_page");
		Loots.click(ctx, "prizes");
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "week_prizes");
		Loots.click(ctx, "prizes");
		long[] was = game.getServer().computeOnServer(s -> new long[] {Garage.of(me(s)).money, Armory.of(me(s)).shards});
		Loots.click(ctx, "claim");
		ctx.waitTicks(8);
		Loots.click(ctx, "prizes");
		Loots.click(ctx, "prizes");
		long[] is = game.getServer().computeOnServer(s -> new long[] {Garage.of(me(s)).money, Armory.of(me(s)).shards});
		Shots.check(ctx, "마친 의뢰의 보상을 받는다", () -> is[0] - was[0] == Bounty.STRAYS.won && is[1] - was[1] == Bounty.STRAYS.count);
		Shots.check(ctx, "한 번만 받는다", () -> ClientState.week.mine().waiting(ClientState.week.week()).isEmpty());
		Shots.snapNow(ctx, "week_claimed");
		// 다음 주: 마치고 받지 않은 것과 등급 보상이 함께 들어온다
		game.getServer().runOnServer(s -> {
			Codex.note(me(s), "kill.teller");
			Weekly.skew += 7 * 86400;
		});
		ctx.waitTicks(110);
		long after = game.getServer().computeOnServer(s -> Garage.of(me(s)).money);
		Shots.check(ctx, "주가 바뀌면 남은 몫이 들어온다 " + (after - is[0]), () -> after - is[0] == Bounty.BIG.won + 400_000);
		Shots.check(ctx, "새 주가 시작된다", () -> ClientState.week.week() == target + 1 && ClientState.week.mine().score() == 0 && ClientState.week.lines().isEmpty());
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		game.getServer().runOnServer(s -> Weekly.skew = 0);
	}

	private Weeks() {
	}
}
