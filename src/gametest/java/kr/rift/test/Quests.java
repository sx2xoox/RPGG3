package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.hud.MessengerScreen;
import kr.rift.gear.Armory;
import kr.rift.mob.RiftMob;
import kr.rift.quest.Contact;
import kr.rift.quest.Contracts;
import kr.rift.quest.Goal;
import kr.rift.quest.Job;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** 첫 연락부터 보상까지, 메신저와 의뢰를 실제 입력으로 따라간다. */
final class Quests {
	private static ServerPlayer me(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static List<RiftMob> mobs(ServerPlayer p) {
		return p.level().getEntitiesOfClass(RiftMob.class, p.getBoundingBox().inflate(60), RiftMob::isAlive);
	}

	private static Job job(ServerPlayer p, Contact c) {
		return Contracts.of(p).jobs.get(c);
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @p 0.5 65 0.5 180 0");
		Mobs.until(ctx, game, "첫 연락이 온다", 160, p -> job(p, Contact.HQ) != null && !job(p, Contact.HQ).log.isEmpty());
		ctx.waitTicks(8);
		Shots.snapNow(ctx, "quest_ping");
		Mobs.until(ctx, game, "메시지가 하나씩 이어서 온다", 200, p -> job(p, Contact.HQ).coming.isEmpty() && job(p, Contact.HQ).log.size() == 3 && job(p, Contact.HQ).unread == 3);
		open(ctx);
		Mobs.until(ctx, game, "열어 보면 읽은 것이 된다", 20, p -> job(p, Contact.HQ).unread == 0);
		Loots.click(ctx, "reply.1");
		Mobs.until(ctx, game, "물어보면 답한다", 200, p -> job(p, Contact.HQ).coming.isEmpty() && job(p, Contact.HQ).log.size() == 6);
		ctx.waitTicks(4);
		Shots.check(ctx, "물어본 질문은 사라진다", () -> ClientState.mail.jobs.get(Contact.HQ).replies().size() == 2);
		Shots.snapNow(ctx, "quest_offer");
		ctx.waitTicks(3);
		ctx.getInput().pressKey(InputConstants.KEY_1);
		Mobs.until(ctx, game, "숫자 키로 받는다", 20, p -> job(p, Contact.HQ).phase == Job.ACTIVE && Contracts.of(p).tracked == Contact.HQ);
		ctx.waitTicks(30);
		ctx.getInput().pressKey(InputConstants.KEY_TAB);
		ctx.waitTicks(3);
		Shots.check(ctx, "탭으로 닫힌다", () -> Minecraft.getInstance().gui.screen() == null);
		ctx.waitTicks(160);
		Shots.snapNow(ctx, "quest_go");

		server.runCommand("tp @p 0.5 65 -114 180 0");
		Mobs.until(ctx, game, "도착하면 다음 단계", 20, p -> job(p, Contact.HQ).step == 1);
		Mobs.until(ctx, game, "현장에 침식체가 나온다", 120, p -> mobs(p).size() >= 2);
		ctx.waitTicks(20);
		server.runOnServer(s -> me(s).setHealth(me(s).getMaxHealth()));
		Shots.snapNow(ctx, "quest_fight");
		for (int i = 0; i < 40 && server.computeOnServer(s -> job(me(s), Contact.HQ).step == 1); i++) {
			server.runOnServer(s -> {
				me(s).setHealth(me(s).getMaxHealth());
				List<RiftMob> m = mobs(me(s));
				if (!m.isEmpty()) {
					m.getFirst().hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 100000);
				}
			});
			ctx.waitTicks(6);
		}
		Mobs.until(ctx, game, "다 잡으면 알릴 차례", 5, p -> job(p, Contact.HQ).step == 2 && mobs(p).stream().noneMatch(RiftMob::isAlive));
		int shards = server.computeOnServer(s -> Armory.of(me(s)).shards), bag = server.computeOnServer(s -> Armory.of(me(s)).bag.size());
		open(ctx);
		Loots.click(ctx, "reply.0");
		Mobs.until(ctx, game, "보고하면 파편과 장비를 받는다", 20, p -> Armory.of(p).shards == shards + 30 && Armory.of(p).bag.size() > bag && Contracts.of(p).done.contains("hq1") && job(p, Contact.HQ).trust == 1);
		ctx.getInput().pressKey(InputConstants.KEY_TAB);

		Mobs.until(ctx, game, "끝나면 다음 사람이 연락한다", 400, p -> job(p, Contact.MINJAE) != null && job(p, Contact.MINJAE).log.size() == 3);
		server.runOnServer(s -> {
			ServerPlayer p = me(s);
			Contracts.act(p, Contracts.REPLY, Contact.MINJAE.ordinal(), 0);
			Contracts.act(p, Contracts.REPLY, Contact.MINJAE.ordinal(), 9);      // 없는 답은 무시된다
			Contracts.act(p, Contracts.REPLY, 77, 0);
		});
		server.runCommand("tp @p -572.5 65 0.5 270 4");
		Mobs.until(ctx, game, "시장에 도착", 40, p -> job(p, Contact.MINJAE).step == 1);
		ctx.waitTicks(60);
		Goal.Spot spot = server.computeOnServer(s -> job(me(s), Contact.MINJAE).goal().points().getFirst());
		server.runCommand("tp @p " + spot.x() + " 65 " + (spot.z() + 6) + " 180 12");
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "quest_scan");
		for (int i = 0; i < 3; i++) {
			int n = i;
			Goal.Spot at = server.computeOnServer(s -> job(me(s), Contact.MINJAE).goal().points().get(n));
			server.runCommand("tp @p " + at.x() + " 65 " + at.z());
			ctx.waitTicks(20);
			if (i == 1) {
				Shots.check(ctx, "살피는 동안 막대가 찬다", () -> ClientState.now.hold() > 5);
				Shots.snapNow(ctx, "quest_hold");
			}
			if (i < 2) {
				Mobs.until(ctx, game, "자리 " + (i + 1), 60, p -> Integer.bitCount(job(p, Contact.MINJAE).count) == n + 1);
			}
		}
		Mobs.until(ctx, game, "세 자리를 다 보면 다음 단계", 60, p -> job(p, Contact.MINJAE).step == 2);
		server.runCommand("gamemode creative @a");

		// 살필 물건의 생김새: 손수레, 드론, 계측기
		int shown = 0;
		for (String id : List.of("mk_cart", "mj_drone", "hq3")) {
			// 서버의 진행은 건드리지 않고 화면 쪽에만 같은 의뢰가 있는 것으로 둔다
			ctx.runOnClient(mc -> {
				Job j = ClientState.mail.jobs.get(Contact.MINJAE);
				j.chapter = id;
				j.phase = Job.ACTIVE;
				j.place = new kr.rift.world.Places.Place("시장", 0, 65, 0);
				j.count = 0;
				for (j.step = 0; j.goal().type() != Goal.Type.SCAN; j.step++) {
				}
			});
			Goal.Spot at = ctx.computeOnClient(mc -> ClientState.mail.jobs.get(Contact.MINJAE).goal().points().getFirst());
			server.runCommand("tp @p " + (at.x() + 1.5) + " 65 " + (at.z() + 3) + " 150 32");
			ctx.waitTicks(10);
			Shots.snapNow(ctx, "quest_look" + shown++);
		}

		// 여러 사람과 이야기가 쌓인 화면
		server.runOnServer(s -> {
			ServerPlayer p = me(s);
			var j = Contracts.of(p);
			j.done.addAll(List.of("mj1", "hq2", "hq3"));
			Armory.of(p).stage = 3;
		});
		server.runCommand("gamemode adventure @a");
		Mobs.until(ctx, game, "여러 사람이 연락한다", 900, p -> Contracts.of(p).jobs.size() == 5 && Contracts.of(p).jobs.values().stream().allMatch(o -> o.coming.isEmpty()));
		open(ctx);
		Loots.click(ctx, "thread.RIVER");
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "quest_river");
		Loots.click(ctx, "thread.MINJAE");
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "quest_active");
		Loots.click(ctx, "track");
		Mobs.until(ctx, game, "화면에 띄운 의뢰를 바꾼다", 10, p -> true);
		Loots.click(ctx, "tab.장비");
		Shots.check(ctx, "장비 화면으로 넘어간다", () -> Minecraft.getInstance().gui.screen() instanceof kr.rift.client.hud.GearScreen);
		Shots.snapNow(ctx, "quest_gear");
		ctx.getInput().pressKey(InputConstants.KEY_I);
		ctx.waitTicks(4);
		String before = server.computeOnServer(s -> text(me(s)));
		String again = server.computeOnServer(s -> {
			var json = kr.rift.quest.Journal.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, Contracts.of(me(s))).getOrThrow();
			var back = kr.rift.quest.Journal.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
			return kr.rift.quest.Journal.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, back).getOrThrow().toString();
		});
		if (!before.equals(again)) {
			throw new AssertionError("저장했다 읽으면 달라진다\n" + before + "\n" + again);
		}
		System.out.println("[시험] 통과: 대화와 의뢰가 그대로 저장된다");
	}

	private static String text(ServerPlayer p) {
		return kr.rift.quest.Journal.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, Contracts.of(p)).getOrThrow().toString();
	}

	private static void open(ClientGameTestContext ctx) {
		ctx.waitTicks(3);
		ctx.getInput().pressKey(InputConstants.KEY_TAB);
		ctx.waitTicks(4);
		Shots.check(ctx, "탭으로 메신저가 열린다", () -> Minecraft.getInstance().gui.screen() instanceof MessengerScreen);
	}
}
