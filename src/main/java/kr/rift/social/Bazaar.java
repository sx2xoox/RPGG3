package kr.rift.social;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.ride.Purse;
import kr.rift.run.Raid;
import kr.rift.shop.Market;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** 장터. 접속해 있지 않아도 장비를 내걸어 팔 수 있다. 팔리면 수수료를 떼고 받는다. */
public final class Bazaar extends SavedData {
	public static final int LOOK = 0, PUT = 1, BUY = 2, BACK = 3;
	/** 한 사람이 내걸 수 있는 수, 수수료(%). */
	public static final int MOST = 8, FEE = 5;

	public record Stall(int id, UUID seller, String name, Gear gear, long price) {
		public static final Codec<Stall> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("id").forGetter(Stall::id), UUIDUtil.CODEC.fieldOf("seller").forGetter(Stall::seller), Codec.STRING.fieldOf("name").forGetter(Stall::name),
			Gear.CODEC.fieldOf("gear").forGetter(Stall::gear), Codec.LONG.fieldOf("price").forGetter(Stall::price)).apply(i, Stall::new));
	}

	private static final Codec<Bazaar> CODEC = RecordCodecBuilder.create(i -> i.group(
		Stall.CODEC.listOf().fieldOf("stalls").forGetter(b -> b.stalls),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).fieldOf("due").forGetter(b -> b.due),
		Codec.INT.fieldOf("next").forGetter(b -> b.next)).apply(i, Bazaar::new));
	private static final SavedDataType<Bazaar> TYPE = new SavedDataType<>(Rift.id("bazaar"), Bazaar::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	public final List<Stall> stalls = new ArrayList<>();
	/** 접속해 있지 않을 때 팔린 값. 다음에 들어오면 받는다. */
	final Map<UUID, Long> due = new HashMap<>();
	private int next = 1;

	public Bazaar() {
	}

	private Bazaar(List<Stall> stalls, Map<UUID, Long> due, int next) {
		this.stalls.addAll(stalls);
		this.due.putAll(due);
		this.next = next;
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Stand.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id(), p.price()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			Bazaar b = of(server);
			Long won = b.due.remove(h.player.getUUID());
			if (won != null) {
				b.setDirty();
				Shop.pay(h.player, won);
				Garage.tip(h.player, "장터에서 팔린 값 " + Market.won(won) + "을 받았습니다");
			}
		});
	}

	public static Bazaar of(MinecraftServer s) {
		return s.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** 보급소에 되파는 값보다 싸게는 못 내건다. */
	public static long least(Gear g) {
		return Market.resale(g);
	}

	public static long cut(long price) {
		return price - price * FEE / 100;
	}

	/** 내건다. 안 되면 까닭을, 되면 null 을 돌려준다. */
	public String put(UUID who, String name, Loadout l, int id, long price) {
		Gear g = l.bag.stream().filter(x -> x.id() == id && !x.locked()).findFirst().orElse(null);
		if (g == null) {
			return "내걸 수 없는 장비입니다";
		}
		if (stalls.stream().filter(s -> s.seller.equals(who)).count() >= MOST) {
			return "장터에는 한 사람이 " + MOST + "개까지 내걸 수 있습니다";
		}
		if (price < least(g) || price > Side.MOST) {
			return "값은 " + Market.won(least(g)) + "부터 " + Market.won(Side.MOST) + "까지입니다";
		}
		l.bag.remove(g);
		stalls.add(new Stall(next++, who, name, g.with(g.plus(), false), price));
		setDirty();
		return null;
	}

	/** 사거나(산 사람이 내건 사람이면 거둬들이거나) 한다. 판 사람에게 줄 돈은 due 에 쌓인다. */
	public String take(UUID who, Loadout l, Purse p, int id) {
		Stall s = stalls.stream().filter(x -> x.id == id).findFirst().orElse(null);
		if (s == null) {
			return "이미 팔렸거나 거둬들인 장비입니다";
		}
		if (l.bag.size() >= Loadout.BAG) {
			return "가방이 가득 찼습니다";
		}
		if (!s.seller.equals(who)) {
			if (p.money < s.price) {
				return "돈이 모자랍니다";
			}
			p.money -= s.price;
			due.merge(s.seller, cut(s.price), Long::sum);
		}
		stalls.remove(s);
		l.bag.add(s.gear.as(l.nextId++));
		setDirty();
		return null;
	}

	public static void act(ServerPlayer p, int op, int id, long price) {
		Bazaar b = of(p.level().getServer());
		if (op != LOOK) {
			String no = !p.isAlive() ? "" : Raid.carrying(p) ? "밖으로 나가기 전에는 거래할 수 없습니다" : Trades.busy(p) ? "거래를 마친 뒤에 할 수 있습니다" : null;
			Stall s = b.stalls.stream().filter(x -> x.id == id).findFirst().orElse(null);
			if (no == null) {
				no = op == PUT ? b.put(p.getUUID(), p.getGameProfile().name(), Armory.of(p), id, price) : b.take(p.getUUID(), Armory.of(p), Garage.of(p), id);
			}
			if (no != null) {
				Garage.tip(p, no);
			} else {
				Armory.refresh(p);
				Garage.sync(p);
				if (op != PUT && s != null && !s.seller.equals(p.getUUID())) {
					String what = s.gear.name() + (s.gear.plus() > 0 ? " +" + s.gear.plus() : "");
					Garage.of(p).note(new Purse.Note(System.currentTimeMillis(), s.name, Market.won(s.price), what));
					Garage.sync(p);
					ServerPlayer seller = p.level().getServer().getPlayerList().getPlayer(s.seller);
					if (seller != null) {
						long won = b.due.remove(s.seller);
						Garage.of(seller).note(new Purse.Note(System.currentTimeMillis(), p.getGameProfile().name(), what, Market.won(won)));
						Shop.pay(seller, won);
						Garage.tip(seller, "장터에서 " + what + " 팔림");
					}
				}
			}
		}
		Crews.send(p, new Packets.Stalls(List.copyOf(b.stalls)));
	}
}
