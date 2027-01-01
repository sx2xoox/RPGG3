package kr.rift.social;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.ride.Purse;
import kr.rift.run.Raid;
import kr.rift.shop.Market;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** 마주 보고 하는 거래. 두 사람이 모두 잠그고 모두 확정해야 옮겨진다. 누가 무엇을 바꾸면 잠금이 다 풀린다. */
public final class Trades {
	public static final int GEAR = 0, GOOD = 1, SHARDS = 2, WON = 3, LOCK = 4, SURE = 5, CANCEL = 6;
	private static final double REACH = 24;

	private record Table(ServerPlayer a, ServerPlayer b, Side sa, Side sb) {
		Side of(ServerPlayer p) {
			return p == a ? sa : sb;
		}

		ServerPlayer other(ServerPlayer p) {
			return p == a ? b : a;
		}
	}

	private static final Map<UUID, Table> OPEN = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Offer.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id(), p.amount()));
		ServerTickEvents.END_SERVER_TICK.register(Trades::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> OPEN.clear());
	}

	static String cannot(ServerPlayer p, ServerPlayer o) {
		return !p.isAlive() || !o.isAlive() || p.level() != o.level() || p.distanceTo(o) > REACH ? "거래하려면 가까이 있어야 합니다"
			: Raid.carrying(p) || Raid.carrying(o) ? "밖으로 나가기 전에는 거래할 수 없습니다"
			: OPEN.containsKey(p.getUUID()) || OPEN.containsKey(o.getUUID()) ? "이미 거래하는 중입니다" : null;
	}

	static void open(ServerPlayer a, ServerPlayer b) {
		Table t = new Table(a, b, new Side(), new Side());
		OPEN.put(a.getUUID(), t);
		OPEN.put(b.getUUID(), t);
		show(t);
	}

	public static boolean busy(ServerPlayer p) {
		return OPEN.containsKey(p.getUUID());
	}

	private static void tick(MinecraftServer s) {
		for (Table t : List.copyOf(OPEN.values())) {
			if (t.a.isRemoved() || t.b.isRemoved() || t.a.hasDisconnected() || t.b.hasDisconnected() || !t.a.isAlive() || !t.b.isAlive() || t.a.distanceTo(t.b) > REACH) {
				close(t, "멀어져서 거래를 멈췄습니다");
			}
		}
	}

	private static void close(Table t, String why) {
		if (OPEN.remove(t.a.getUUID(), t) | OPEN.remove(t.b.getUUID(), t)) {
			for (ServerPlayer p : List.of(t.a, t.b)) {
				Crews.send(p, Packets.Table.NONE);
				Garage.tip(p, why);
			}
		}
	}

	public static void act(ServerPlayer p, int op, int id, long n) {
		Table t = OPEN.get(p.getUUID());
		if (t == null) {
			return;
		}
		Side mine = t.of(p), his = t.of(t.other(p));
		boolean changed = switch (op) {
			case GEAR -> mine.toggle(id, Armory.of(p));
			case GOOD -> id >= 0 && id < Market.Good.values().length && mine.put(Market.Good.values()[id], (int) Math.clamp(n, 0, 99), Garage.of(p));
			case SHARDS -> mine.shards((int) Math.clamp(n, 0, Integer.MAX_VALUE), Armory.of(p));
			case WON -> mine.won(n, Garage.of(p));
			default -> false;
		};
		if (changed) {
			mine.locked = his.locked = mine.sure = his.sure = false;
		} else if (op == LOCK) {
			mine.locked = !mine.locked;
			mine.sure = his.sure = false;
		} else if (op == SURE && mine.locked && his.locked) {
			mine.sure = true;
			if (his.sure) {
				finish(t);
				return;
			}
		} else if (op == CANCEL) {
			close(t, p.getGameProfile().name() + " 님이 거래를 멈췄습니다");
			return;
		} else {
			return;
		}
		show(t);
	}

	private static String say(Side s, List<Gear> gear) {
		StringBuilder b = new StringBuilder();
		gear.forEach(g -> b.append(b.isEmpty() ? "" : ", ").append(g.name()).append(g.plus() > 0 ? " +" + g.plus() : ""));
		s.goods.forEach((g, n) -> b.append(b.isEmpty() ? "" : ", ").append(g.ko).append(' ').append(n).append("개"));
		if (s.shards > 0) {
			b.append(b.isEmpty() ? "" : ", ").append("파편 ").append(s.shards);
		}
		if (s.won > 0) {
			b.append(b.isEmpty() ? "" : ", ").append(Market.won(s.won));
		}
		return b.isEmpty() ? "없음" : b.toString();
	}

	private static void finish(Table t) {
		String gaveA = say(t.sa, t.sa.list(Armory.of(t.a))), gaveB = say(t.sb, t.sb.list(Armory.of(t.b)));
		String no = Side.swap(t.sa, Armory.of(t.a), Garage.of(t.a), t.sb, Armory.of(t.b), Garage.of(t.b));
		if (no != null) {
			t.sa.locked = t.sb.locked = t.sa.sure = t.sb.sure = false;
			Garage.tip(t.a, no);
			Garage.tip(t.b, no);
			show(t);
			return;
		}
		Garage.of(t.a).note(new Purse.Note(System.currentTimeMillis(), t.b.getGameProfile().name(), gaveA, gaveB));
		Garage.of(t.b).note(new Purse.Note(System.currentTimeMillis(), t.a.getGameProfile().name(), gaveB, gaveA));
		for (ServerPlayer p : List.of(t.a, t.b)) {
			Armory.refresh(p);
			Garage.sync(p);
		}
		close(t, "거래가 끝났습니다");
	}

	private static Packets.Half half(ServerPlayer p, Side s) {
		return new Packets.Half(p.getUUID(), p.getGameProfile().name(), Armory.of(p).stage, s.list(Armory.of(p)), s.goods.entrySet().stream().map(e -> e.getKey().ordinal() * 100 + e.getValue()).toList(), s.shards, s.won, s.locked, s.sure);
	}

	private static void show(Table t) {
		Packets.Half a = half(t.a, t.sa), b = half(t.b, t.sb);
		Crews.send(t.a, new Packets.Table(true, a, b));
		Crews.send(t.b, new Packets.Table(true, b, a));
	}

	private Trades() {
	}
}
