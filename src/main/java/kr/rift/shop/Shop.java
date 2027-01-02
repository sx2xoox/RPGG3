package kr.rift.shop;

import net.minecraft.commands.arguments.IntegerArgument;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import kr.rift.combat.Combat;
import kr.rift.combat.Fighter;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.ride.Purse;
import kr.rift.run.Raid;
import kr.rift.ride.Ride;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** 보급소의 서버 쪽: 진열 바꾸기, 사고팔기, 소모품 쓰기. 값과 재고는 모두 서버가 다시 확인한다. */
public final class Shop {
	public static final int BUY = 0, BUY_WEAR = 1, GOOD = 2, RIDE = 3, SELL = 4, USE = 5;
	private static final int HEAL_TIME = 60, WAIT = 240, CLIP = 48, CELL = 60;
	private static final float HEAL = 0.45F;

	/** 저장하지 않는 값: 응급 키트가 도는 시간과, 물건마다 다시 쓸 때까지 남은 틱. */
	private static final class Use {
		int heal;
		final Map<Market.Good, Integer> wait = new EnumMap<>(Market.Good.class);
	}

	private static final Map<UUID, Use> USES = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Deal.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id(), p.count()));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> USES.remove(h.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(s -> s.getPlayerList().getPlayers().forEach(Shop::tick));
		CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(Commands.literal("rift").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("money").then(Commands.argument("won", IntegerArgument.integer(0)).executes(c -> {
				pay(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "won"));
				return 1;
			})))));
	}

	/** 돈을 준다. */
	public static void pay(ServerPlayer p, long won) {
		if (won > 0) {
			Garage.of(p).money += won;
			Garage.sync(p);
		}
	}

	private static void tick(ServerPlayer p) {
		Purse purse = Garage.of(p);
		long now = p.level().getServer().overworld().getGameTime();
		if (purse.shelf.isEmpty() || now >= purse.restock) {
			purse.shelf.clear();
			purse.shelf.addAll(Market.stock(Armory.of(p).stage, new java.util.Random(p.getRandom().nextLong())));
			purse.sold = 0;
			purse.restock = now + Market.RESTOCK;
			Garage.sync(p);
		}
		Use u = USES.get(p.getUUID());
		if (u == null) {
			return;
		}
		u.wait.replaceAll((g, t) -> Math.max(0, t - 1));
		if (!p.isAlive()) {
			u.heal = 0;
		} else if (u.heal > 0 && --u.heal % 10 == 0) {
			p.heal(p.getMaxHealth() * HEAL / (HEAL_TIME / 10F));
		}
	}

	public static void act(ServerPlayer p, int op, int id, int count) {
		if (!p.isAlive() || p.isSpectator()) {
			return;
		}
		if (op != USE && Raid.carrying(p)) {
			Garage.tip(p, "밖으로 나가기 전에는 거래할 수 없습니다");
			return;
		}
		Purse purse = Garage.of(p);
		Loadout kit = Armory.of(p);
		boolean ok = switch (op) {
			case BUY, BUY_WEAR -> {
				Gear g = purse.buy(id, kit);
				if (g != null) {
					Armory.take(p, g);
					if (op == BUY_WEAR) {
						Armory.act(p, Armory.EQUIP, g.id());
					}
				}
				yield g != null;
			}
			case GOOD -> id >= 0 && id < Market.Good.values().length && purse.buy(Market.Good.values()[id], count, kit);
			case RIDE -> id >= 0 && id < Ride.values().length && purse.buy(Ride.values()[id]);
			case SELL -> purse.sell(id, kit);
			case USE -> id >= 0 && id < Market.Good.values().length && use(p, purse, Market.Good.values()[id]);
			default -> false;
		};
		if (ok) {
			Garage.sync(p);
			if (op != USE) {
				Armory.refresh(p);
			}
		}
	}

	private static boolean use(ServerPlayer p, Purse purse, Market.Good g) {
		if (!g.carried()) {
			return false;
		}
		if (purse.count(g) == 0) {
			Garage.tip(p, g.ko + " 없음 · 상점에서 살 수 있습니다");
			return false;
		}
		Use u = USES.computeIfAbsent(p.getUUID(), k -> new Use());
		int wait = u.wait.getOrDefault(g, 0);
		if (wait > 0) {
			Garage.tip(p, g.ko + " " + (wait + 19) / 20 + "초 뒤에 다시 쓸 수 있습니다");
			return false;
		}
		Fighter f = Combat.fighter(p);
		String full = switch (g) {
			case KIT -> p.getHealth() >= p.getMaxHealth() ? "체력이 가득합니다" : null;
			case CLIP -> f.reserve >= f.stats.reserve() ? "예비 탄약이 가득합니다" : null;
			default -> f.mana >= f.stats.maxMana() ? "마나가 가득합니다" : null;
		};
		if (full != null) {
			Garage.tip(p, full);
			return false;
		}
		switch (g) {
			case KIT -> u.heal = HEAL_TIME;
			case CLIP -> f.addAmmo(CLIP);
			default -> f.mana = Math.min(f.stats.maxMana(), f.mana + CELL);
		}
		u.wait.put(g, WAIT);
		purse.goods.merge(g, -1, Integer::sum);
		Combat.fx(p, Packets.FX_USE, p.position(), p.position(), g.ordinal());
		return true;
	}

	private Shop() {
	}
}
