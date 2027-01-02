package kr.rift.codex;

import java.util.List;
import java.util.stream.Stream;
import kr.rift.Rift;
import kr.rift.fish.Fishing;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** 도감과 업적의 서버 쪽. */
public final class Codex {
	/** 밀린 보상을 모두 받는다는 뜻. 업적 번호 대신 보낸다. */
	public static final int ALL = -1;
	private static final AttachmentType<Notebook> NOTES = AttachmentRegistry.create(Rift.id("codex"), b -> b.persistent(Notebook.CODEC).copyOnDeath().initializer(Notebook::new));

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Claim.TYPE, (c, ctx) -> claim(ctx.player(), c.deed()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
			// 도감이 생기기 전에 낚은 것도 실어 준다
			Notebook n = of(h.player);
			Fishing.of(h.player).best.forEach((f, cm) -> {
				n.keep("size." + f, Math.round(cm * 10));
				if (n.of("fish." + f) == 0) {
					n.add("fish." + f, 1);
				}
			});
			sync(h.player);
		});
	}

	public static Notebook of(ServerPlayer p) {
		return p.getAttachedOrCreate(NOTES);
	}

	/** 기록을 하나 더한다. 업적을 이루면 알린다. */
	public static void note(ServerPlayer p, String key) {
		tell(p, of(p).add(key, 1));
		sync(p);
		kr.rift.week.Weekly.note(p, key);
	}

	/** 가진 장비 가운데 처음 보는 것을 적는다. */
	public static void see(ServerPlayer p, Loadout l) {
		Notebook n = of(p);
		boolean any = false;
		for (Gear g : (Iterable<Gear>) Stream.concat(l.worn.values().stream(), l.bag.stream())::iterator) {
			for (String key : new String[] {g.arm() == null ? "" : "arm." + g.arm().name(), g.unique() == null ? "" : "unique." + g.unique().name()}) {
				if (!key.isEmpty() && n.of(key) == 0) {
					tell(p, n.add(key, 1));
					any = true;
				}
			}
		}
		// 지급품은 처음부터 안다
		for (String key : new String[] {"arm.RIFLE", "arm.BLADE"}) {
			if (n.of(key) == 0) {
				n.add(key, 1);
				any = true;
			}
		}
		if (any) {
			sync(p);
		}
	}

	private static void tell(ServerPlayer p, List<Deed> got) {
		for (Deed d : got) {
			Garage.news(p, "업적을 이뤘습니다 · " + d.ko);
		}
	}

	private static void claim(ServerPlayer p, int id) {
		Notebook n = of(p);
		long won = 0;
		if (id == ALL) {
			for (Deed d : n.waiting()) {
				won += n.pay(d);
			}
		} else if (id >= 0 && id < Deed.values().length) {
			won = n.pay(Deed.values()[id]);
		}
		if (won > 0) {
			Shop.pay(p, won);
			sync(p);
		}
	}

	private static void sync(ServerPlayer p) {
		p.setAttached(NOTES, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Notes.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Notes(Packets.still(Notebook.CODEC, of(p))));
		}
	}

	private Codex() {
	}
}
