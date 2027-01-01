package kr.rift.social;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.item.RiftItems;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** 파티 맺기와 초대. 접속이 끊겨도 잠깐은 자리가 남는다. 서버를 껐다 켜면 파티는 풀린다. */
public final class Crews {
	public static final int INVITE = 0, TRADE = 1, LEAVE = 2, KICK = 3, YES = 4, NO = 5;
	/** 초대가 살아 있는 시간과, 끊긴 사람의 자리를 남겨 두는 시간(틱). */
	private static final int ASK = 600, AWAY = 6000;
	/** 한 사람에게 연달아 보낼 수 없게 두는 사이. */
	private static final int AGAIN = 60;

	private record Ask(int kind, UUID from, int until) {
	}

	private static final Map<UUID, Crew> CREWS = new HashMap<>();
	private static final Map<UUID, Ask> ASKS = new HashMap<>();
	private static final Map<UUID, Integer> SENT = new HashMap<>();
	private static final Map<UUID, Integer> GONE = new HashMap<>();
	private static final Map<UUID, Packets.Mate> LAST = new HashMap<>();
	private static final Map<UUID, List<Packets.Mate>> SHOWN = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Social.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.who()));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
			UUID id = h.player.getUUID();
			ASKS.remove(id);
			SHOWN.remove(id);
			if (CREWS.containsKey(id)) {
				GONE.put(id, server.getTickCount());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(Crews::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			for (Map<UUID, ?> m : List.of(CREWS, ASKS, SENT, GONE, LAST, SHOWN)) {
				m.clear();
			}
		});
	}

	public static Crew of(ServerPlayer p) {
		return CREWS.get(p.getUUID());
	}

	/** 같은 파티인가. */
	public static boolean together(ServerPlayer a, ServerPlayer b) {
		Crew c = of(a);
		return c != null && c == of(b);
	}

	public static void act(ServerPlayer p, int op, UUID who) {
		ServerPlayer o = p.level().getServer().getPlayerList().getPlayer(who);
		switch (op) {
			case INVITE, TRADE -> ask(p, o, op);
			case LEAVE -> leave(p.level().getServer(), p.getUUID(), p.getGameProfile().name() + " 님이 파티를 나갔습니다");
			case KICK -> {
				Crew c = of(p);
				if (c != null && c.kick(p.getUUID(), who)) {
					if (o != null) {
						Garage.tip(o, "파티에서 나오게 됐습니다");
					}
					leave(p.level().getServer(), who, name(p.level().getServer(), who) + " 님을 내보냈습니다");
				}
			}
			case YES, NO -> answer(p, op == YES);
			default -> { }
		}
	}

	private static void ask(ServerPlayer p, ServerPlayer o, int kind) {
		int now = p.level().getServer().getTickCount();
		if (o == null || o == p) {
			Garage.tip(p, "지금 접속해 있지 않은 사람입니다");
			return;
		}
		String no = kind == INVITE ? cannot(p, o) : Trades.cannot(p, o);
		if (no == null && ASKS.containsKey(o.getUUID())) {
			no = o.getGameProfile().name() + " 님이 다른 요청에 답하는 중입니다";
		}
		if (no == null && now - SENT.getOrDefault(p.getUUID(), now - AGAIN) < AGAIN) {
			no = "잠시 뒤에 다시 보내 주세요";
		}
		if (no != null) {
			Garage.tip(p, no);
			return;
		}
		SENT.put(p.getUUID(), now);
		ASKS.put(o.getUUID(), new Ask(kind, p.getUUID(), now + ASK));
		send(o, new Packets.Asked(kind, p.getGameProfile().name()));
		Garage.tip(p, o.getGameProfile().name() + (kind == INVITE ? " 님을 파티에 초대했습니다" : " 님에게 거래를 청했습니다"));
	}

	private static String cannot(ServerPlayer p, ServerPlayer o) {
		Crew c = of(p), other = of(o);
		return c != null && c.members.size() >= Crew.MOST ? "파티가 가득 찼습니다" : other != null && other == c ? "이미 같은 파티입니다" : other != null ? o.getGameProfile().name() + " 님은 다른 파티에 있습니다" : null;
	}

	private static void answer(ServerPlayer p, boolean yes) {
		Ask a = ASKS.remove(p.getUUID());
		send(p, new Packets.Asked(-1, ""));
		if (a == null) {
			return;
		}
		ServerPlayer o = p.level().getServer().getPlayerList().getPlayer(a.from);
		if (o == null) {
			Garage.tip(p, "상대가 접속을 끊었습니다");
			return;
		}
		if (!yes) {
			Garage.tip(o, p.getGameProfile().name() + " 님이 거절했습니다");
			return;
		}
		if (a.kind == TRADE) {
			String no = Trades.cannot(o, p);
			if (no == null) {
				Trades.open(o, p);
			} else {
				Garage.tip(p, no);
				Garage.tip(o, no);
			}
			return;
		}
		String no = cannot(o, p);
		if (no != null) {
			Garage.tip(p, no);
			return;
		}
		Crew c = CREWS.computeIfAbsent(o.getUUID(), Crew::new);
		c.join(p.getUUID());
		CREWS.put(p.getUUID(), c);
		tell(p.level().getServer(), c, p.getGameProfile().name() + " 님이 파티에 들어왔습니다");
	}

	private static String name(MinecraftServer s, UUID id) {
		ServerPlayer o = s.getPlayerList().getPlayer(id);
		return o != null ? o.getGameProfile().name() : LAST.containsKey(id) ? LAST.get(id).name() : "파티원";
	}

	private static void leave(MinecraftServer s, UUID who, String note) {
		Crew c = CREWS.remove(who);
		GONE.remove(who);
		if (c == null) {
			return;
		}
		boolean over = c.leave(who);
		tell(s, c, note);
		if (over) {
			c.members.forEach(CREWS::remove);
		}
	}

	private static void tell(MinecraftServer s, Crew c, String text) {
		for (UUID id : c.members) {
			ServerPlayer o = s.getPlayerList().getPlayer(id);
			if (o != null) {
				Garage.tip(o, text);
			}
		}
	}

	private static void tick(MinecraftServer s) {
		int now = s.getTickCount();
		ASKS.entrySet().removeIf(e -> {
			if (now < e.getValue().until && s.getPlayerList().getPlayer(e.getValue().from) != null) {
				return false;
			}
			ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (p != null) {
				send(p, new Packets.Asked(-1, ""));
			}
			return true;
		});
		for (UUID id : List.copyOf(GONE.keySet())) {
			if (s.getPlayerList().getPlayer(id) != null) {
				GONE.remove(id);
			} else if (now - GONE.get(id) > AWAY) {
				leave(s, id, name(s, id) + " 님이 돌아오지 않아 자리를 비웠습니다");
			}
		}
		if (now % 10 != 0) {
			return;
		}
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Crew c = of(p);
			List<Packets.Mate> list = new ArrayList<>();
			if (c != null) {
				for (UUID id : c.members) {
					list.add(mate(s, c, id));
				}
			}
			if (!list.equals(SHOWN.getOrDefault(p.getUUID(), List.of()))) {
				SHOWN.put(p.getUUID(), list);
				send(p, new Packets.Crew(list));
			}
		}
	}

	private static Packets.Mate mate(MinecraftServer s, Crew c, UUID id) {
		ServerPlayer p = s.getPlayerList().getPlayer(id);
		if (p == null) {
			Packets.Mate m = LAST.get(id);
			return m == null ? new Packets.Mate(id, "파티원", 1, 0, 0, 1, false, id.equals(c.leader()), 0, 0, 0) : new Packets.Mate(id, m.name(), m.stage(), m.weapon(), 0, m.max(), false, id.equals(c.leader()), m.x(), m.y(), m.z());
		}
		int held = 0;
		for (int i = 0; i < RiftItems.WEAPONS.size(); i++) {
			if (p.getMainHandItem().is(RiftItems.get(RiftItems.WEAPONS.get(i)))) {
				held = i;
			}
		}
		// 레이더에 찍을 만큼만 알면 되므로 2m 단위로 보낸다
		Packets.Mate m = new Packets.Mate(id, p.getGameProfile().name(), Armory.of(p).stage, held, Math.round(p.getHealth() * Combat.HP_SCALE), Math.round(p.getMaxHealth() * Combat.HP_SCALE), true, id.equals(c.leader()), p.getBlockX() & ~1, p.getBlockY(), p.getBlockZ() & ~1);
		LAST.put(id, m);
		return m;
	}

	static void send(ServerPlayer p, net.minecraft.network.protocol.common.custom.CustomPacketPayload packet) {
		if (ServerPlayNetworking.canSend(p, packet.type())) {
			ServerPlayNetworking.send(p, packet);
		}
	}

	private Crews() {
	}
}
