package kr.rift.week;

import java.util.List;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.codex.Specimen;
import kr.rift.craft.Mat;
import kr.rift.craft.Workshop;
import kr.rift.gear.Armory;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.shop.Market;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** 주간 의뢰와 순위의 서버 쪽. 기록은 도감과 같은 이름으로 들어온다. */
public final class Weekly {
	public static final int REFRESH = 0, CLAIM = 1;
	private static final int LINES = 60;
	private static final AttachmentType<Board> BOARD = AttachmentRegistry.create(Rift.id("weekly"), b -> b.persistent(Board.CODEC).initializer(() -> new Board(Long.MIN_VALUE, Map.of(), Map.of())));
	/** 시험에서 날짜를 넘길 때 더하는 초. */
	public static long skew;

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.WeekAct.TYPE, (a, ctx) -> {
			if (a.op() == CLAIM) {
				claim(ctx.player());
			}
			send(ctx.player());
		});
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> send(h.player));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 100 == 0) {
				Board b = board(s);
				for (ServerPlayer p : s.getPlayerList().getPlayers()) {
					if (b.owed().containsKey(p.getStringUUID())) {
						settle(p);
					}
				}
			}
		});
	}

	private static long now() {
		return System.currentTimeMillis() / 1000 + skew;
	}

	/** 이번 주의 판. 주가 바뀌었으면 여기서 넘긴다. */
	public static Board board(MinecraftServer s) {
		Board b = s.overworld().getAttachedOrCreate(BOARD), next = b.roll(Board.weekOf(now()));
		if (next != b) {
			s.overworld().setAttached(BOARD, next);
		}
		return next;
	}

	private static Board.Row row(Board b, ServerPlayer p) {
		return b.rows().getOrDefault(p.getStringUUID(), Board.Row.fresh(p.getPlainTextName()));
	}

	/** 기록 하나의 점수. */
	static int points(String key) {
		if (key.startsWith("kill.")) {
			return Market.bounty(key.substring(5), 1) / 1000;
		}
		if (key.startsWith("raid.")) {
			return 600;
		}
		if (key.startsWith("fish.")) {
			return 25;
		}
		return switch (key) {
			case "siege" -> 400;
			case "parcel" -> 60;
			case "craft" -> 20;
			default -> 0;
		};
	}

	/** 도감에 적히는 일이 생길 때마다 불린다. */
	public static void note(ServerPlayer p, String key) {
		add(p, key, points(key));
		if (key.startsWith("kill.")) {
			for (Specimen s : Specimen.values()) {
				if (s.rank == Specimen.Rank.BOSS && key.equals("kill." + s.mob())) {
					add(p, "boss", 0);
				}
			}
		}
	}

	/** 던전에서 살아 나왔다. took 은 머문 시간, left 는 남긴 시간(틱). */
	public static void escaped(ServerPlayer p, int took, int left) {
		if (left >= 3 * 60 * 20) {
			add(p, "early", 0);
		}
		MinecraftServer s = p.level().getServer();
		Board b = board(s);
		Board.Row r = row(b, p);
		s.overworld().setAttached(BOARD, b.with(p.getStringUUID(), r.time(Math.max(1, took))));
	}

	private static void add(ServerPlayer p, String key, int points) {
		MinecraftServer s = p.level().getServer();
		Board b = board(s);
		Board.Row was = row(b, p), is = was.note(key, points);
		List<Bounty> got = Bounty.of(b.week()).stream().filter(o -> !o.done(was.notes()) && o.done(is.notes())).toList();
		Board.Row last = new Board.Row(is.name(), is.score() + got.size() * 500, is.best(), is.notes(), is.paid());
		s.overworld().setAttached(BOARD, b.with(p.getStringUUID(), last));
		got.forEach(o -> Garage.news(p, "주간 의뢰를 마쳤습니다 · " + o.ko));
		if (Tier.of(last.score()) != Tier.of(was.score())) {
			Garage.news(p, "이번 주 " + Tier.of(last.score()).ko + " 등급에 올랐습니다");
		}
	}

	private static void claim(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		Board b = board(s);
		Board.Row r = row(b, p);
		List<Bounty> got = r.waiting(b.week());
		if (!got.isEmpty()) {
			s.overworld().setAttached(BOARD, b.with(p.getStringUUID(), r.pay(got)));
			got.forEach(o -> give(p, o));
			Armory.refresh(p);
		}
	}

	private static void give(ServerPlayer p, Bounty o) {
		Shop.pay(p, o.won);
		give(p, o.mat, o.mat == null ? 0 : o.count, o.mat == null ? o.count : 0);
	}

	private static void give(ServerPlayer p, Mat m, int n, int shards) {
		if (m != null) {
			Workshop.give(p, m, n);
		}
		Armory.of(p).shards += shards;
	}

	/** 지난주 몫을 한꺼번에 준다. */
	private static void settle(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		Board b = board(s);
		Board.Owed o = b.owed().get(p.getStringUUID());
		s.overworld().setAttached(BOARD, b.settled(p.getStringUUID()));
		Tier t = Tier.of(o.score());
		Shop.pay(p, t.won + Tier.podium(o.rank(), o.people()));
		give(p, t.mat, t.count, t.shards);
		for (Bounty x : Bounty.values()) {
			if (o.bounties().contains(x.name())) {
				give(p, x);
			}
		}
		Armory.refresh(p);
		Garage.news(p, "지난주 " + o.rank() + "위, " + t.ko + " 등급" + (t == Tier.ENTRY ? "으로 마쳤습니다" : " 보상이 들어왔습니다"));
		send(p);
	}

	private static void send(ServerPlayer p) {
		if (!ServerPlayNetworking.canSend(p, Packets.WeekInfo.TYPE)) {
			return;
		}
		Board b = board(p.level().getServer());
		List<Map.Entry<String, Board.Row>> all = b.ranking();
		int rank = 0;
		for (int k = 0; k < all.size(); k++) {
			rank = all.get(k).getKey().equals(p.getStringUUID()) ? k + 1 : rank;
		}
		ServerPlayNetworking.send(p, new Packets.WeekInfo(new Sheet(b.week(), Board.end(b.week()) - now(), rank, all.size(), row(b, p),
			all.stream().limit(LINES).map(e -> new Sheet.Line(e.getKey(), e.getValue().name(), e.getValue().score(), e.getValue().best())).toList())));
	}

	private Weekly() {
	}
}
