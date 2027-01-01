package kr.rift.test;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import kr.rift.client.ClientState;
import kr.rift.client.hud.CrewScreen;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.ride.Garage;
import kr.rift.shop.Market;
import kr.rift.social.Bazaar;
import kr.rift.social.Crews;
import kr.rift.social.Trades;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

/** 다른 사람을 접속시켜 파티, 거래, 장터를 끝까지 해 본다. 그쪽이 누르는 것은 서버에서 같은 함수를 부른다. */
final class Guests {
	private static final List<String> NAMES = List.of("Hangyeol", "Dosol", "Mirae");

	static ServerPlayer join(MinecraftServer s, String name, double x, double z) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), false);
		ServerPlayer p = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
		Connection c = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(c);
		s.getPlayerList().placeNewPlayer(c, p, cookie);
		p.snapTo(x, 65, z, 90, 0);
		return p;
	}

	static ServerPlayer guest(MinecraftServer s, int i) {
		return s.getPlayerList().getPlayerByName(NAMES.get(i));
	}

	static ServerPlayer me(MinecraftServer s) {
		return s.getPlayerList().getPlayers().stream().filter(p -> !NAMES.contains(p.getGameProfile().name())).findFirst().orElseThrow();
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runOnServer(s -> {
			for (int i = 0; i < 3; i++) {
				ServerPlayer p = join(s, NAMES.get(i), 15, -2 + i * 2);
				Loadout l = Armory.of(p);
				Random r = new Random(40 + i);
				l.stage = 3 + i;
				for (Slot slot : Slot.values()) {
					Gear g = Loot.roll(l.nextId++, slot, 4, Grade.values()[2 + r.nextInt(3)], r);
					l.bag.add(g.with(4 + r.nextInt(4), false));
				}
				l.shards = 300;
				Garage.of(p).money = 2_000_000;
				p.getInventory().setSelectedSlot(i + 1);
			}
			ServerPlayer p = me(s);
			Loadout l = Armory.of(p);
			l.bag.clear();
			Random r = new Random(9);
			for (int i = 0; i < 9; i++) {
				l.bag.add(Loot.roll(l.nextId++, Slot.values()[i % 6], 4, Grade.values()[1 + i % 4], r).with(i, false));
			}
			l.shards = 420;
			Garage.of(p).money = 1_500_000;
			Garage.of(p).goods.put(Market.Good.KIT, 6);
			Armory.refresh(p);
			Garage.sync(p);
		});
		ctx.waitTicks(20);
		UUID first = UUID.nameUUIDFromBytes("Hangyeol".getBytes());
		in.pressKey(InputConstants.KEY_P);
		ctx.waitTicks(3);
		Loots.click(ctx, "tab.PEOPLE");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "crew_people");
		Loots.click(ctx, "invite." + first);
		server.runOnServer(s -> Crews.act(guest(s, 0), Crews.YES, new UUID(0, 0)));
		ctx.waitTicks(15);
		Shots.check(ctx, "초대를 받아들이면 파티가 된다", () -> ClientState.crew.size() == 2 && ClientState.crew.getFirst().leader());
		// 두 사람을 더 부른다
		for (int i = 1; i < 3; i++) {
			int n = i;
			ctx.waitTicks(62);
			Loots.click(ctx, "invite." + UUID.nameUUIDFromBytes(NAMES.get(i).getBytes()));
			server.runOnServer(s -> Crews.act(guest(s, n), Crews.YES, new UUID(0, 0)));
		}
		ctx.waitTicks(15);
		Shots.check(ctx, "네 명까지 찬다", () -> ClientState.crew.size() == 4);
		server.runOnServer(s -> {
			guest(s, 1).setHealth(11);
			Crews.act(guest(s, 0), Crews.TRADE, me(s).getUUID());
		});
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(14);
		Shots.check(ctx, "거래 요청이 온다", () -> ClientState.asked.kind() == Crews.TRADE);
		Shots.snapNow(ctx, "crew_hud");
		ctx.waitTicks(3);
		in.pressKey(InputConstants.KEY_Y);
		ctx.waitTicks(5);
		Shots.check(ctx, "받아들이면 거래 화면이 열린다", () -> ClientState.table.open() && Minecraft.getInstance().gui.screen() instanceof CrewScreen);
		// 내 물건 올리기
		int[] mine = ctx.computeOnClient(mc -> ClientState.kit.bag.stream().sorted(java.util.Comparator.comparingDouble((Gear g) -> -g.score())).limit(3).mapToInt(Gear::id).toArray());
		Loots.click(ctx, "slot.0");
		for (int id : mine) {
			Loots.click(ctx, "pick." + id);
		}
		Loots.click(ctx, "more.KIT");
		Loots.click(ctx, "more.KIT");
		Loots.click(ctx, "more.SHARD_S");
		Shots.check(ctx, "다섯 칸을 올렸다", () -> ClientState.table.mine().gear().size() == 3 && ClientState.table.mine().goods().size() == 1 && ClientState.table.mine().shards() == 10);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "crew_pick");
		Loots.click(ctx, "picked");
		Loots.click(ctx, "won");
		for (int k : new int[] {InputConstants.KEY_1, InputConstants.KEY_5, InputConstants.KEY_0, InputConstants.KEY_0, InputConstants.KEY_0, InputConstants.KEY_0}) {
			in.pressKey(k);
			ctx.waitTicks(1);
		}
		in.pressKey(InputConstants.KEY_RETURN);
		server.runOnServer(s -> {
			ServerPlayer o = guest(s, 0);
			for (int i = 0; i < 4; i++) {
				Trades.act(o, Trades.GEAR, Armory.of(o).bag.get(i).id(), 0);
			}
			Trades.act(o, Trades.WON, 0, 85_000);
		});
		ctx.waitTicks(4);
		Shots.check(ctx, "숫자로 적은 돈이 올라간다", () -> ClientState.table.mine().won() == 150_000 && ClientState.table.his().won() == 85_000);
		Loots.click(ctx, "lock");
		server.runOnServer(s -> Trades.act(guest(s, 0), Trades.LOCK, 0, 0));
		ctx.waitTicks(4);
		// 잠근 뒤에 상대가 값을 바꾸면 내 잠금도 풀려야 한다
		server.runOnServer(s -> Trades.act(guest(s, 0), Trades.WON, 0, 10));
		ctx.waitTicks(4);
		Shots.check(ctx, "바꾸면 잠금이 풀린다", () -> !ClientState.table.mine().locked() && !ClientState.table.his().locked());
		server.runOnServer(s -> {
			Trades.act(guest(s, 0), Trades.WON, 0, 85_000);
			Trades.act(guest(s, 0), Trades.SURE, 0, 0);
			Trades.act(guest(s, 0), Trades.LOCK, 0, 0);
		});
		ctx.waitTicks(3);
		Loots.click(ctx, "lock");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "crew_trade");
		Loots.click(ctx, "sure");
		ctx.waitTicks(3);
		Shots.check(ctx, "한쪽만 확정하면 끝나지 않는다", () -> ClientState.table.open() && ClientState.kit.bag.size() == 9);
		server.runOnServer(s -> Trades.act(guest(s, 0), Trades.SURE, 0, 0));
		ctx.waitTicks(5);
		Shots.check(ctx, "물건이 바뀌었다", () -> !ClientState.table.open() && ClientState.kit.bag.size() == 10 && ClientState.purse.money == 1_435_000 && ClientState.kit.shards == 410 && ClientState.purse.count(Market.Good.KIT) == 4);
		boolean his = server.computeOnServer(s -> Armory.of(guest(s, 0)).bag.size() == 5 && Garage.of(guest(s, 0)).money == 2_065_000 && Garage.of(guest(s, 0)).count(Market.Good.KIT) == 2);
		if (!his) {
			throw new AssertionError("상대 쪽 물건이 맞지 않는다");
		}
		Loots.click(ctx, "tab.LOG");
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "crew_log");
		// 장터
		server.runOnServer(s -> {
			for (int i = 1; i < 3; i++) {
				ServerPlayer o = guest(s, i);
				for (int k = 0; k < 3; k++) {
					Gear g = Armory.of(o).bag.getFirst();
					Bazaar.act(o, Bazaar.PUT, g.id(), Market.price(g) / 3 / 1000 * 1000);
				}
			}
		});
		Loots.click(ctx, "tab.BAZAAR");
		ctx.waitTicks(4);
		int give = ctx.computeOnClient(mc -> ClientState.kit.bag.stream().max(java.util.Comparator.comparingDouble(Gear::score)).orElseThrow().id());
		Loots.click(ctx, "pick." + give);
		ctx.waitTicks(3);
		Loots.click(ctx, "put");
		ctx.waitTicks(4);
		Shots.check(ctx, "장터에 걸린다", () -> ClientState.stalls.size() == 7 && ClientState.kit.bag.size() == 9);
		int buy = ctx.computeOnClient(mc -> ClientState.stalls.stream().filter(x -> x.price() < 1_000_000 && !x.seller().equals(mc.player.getUUID())).findFirst().orElseThrow().id());
		Loots.click(ctx, "stall." + buy);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "crew_bazaar");
		Loots.click(ctx, "take");
		Loots.click(ctx, "take");
		ctx.waitTicks(4);
		Shots.check(ctx, "장터에서 산다", () -> ClientState.stalls.size() == 6 && ClientState.kit.bag.size() == 10 && ClientState.purse.money < 1_435_000);
		// 멀어지면 거래가 끊긴다
		in.pressKey(InputConstants.KEY_ESCAPE);
		server.runOnServer(s -> Crews.act(guest(s, 1), Crews.TRADE, me(s).getUUID()));
		ctx.waitTicks(4);
		in.pressKey(InputConstants.KEY_Y);
		ctx.waitTicks(5);
		server.runOnServer(s -> guest(s, 1).snapTo(-60, 65, 0.5, 0, 0));
		ctx.waitTicks(5);
		Shots.check(ctx, "멀어지면 거래가 멈춘다", () -> !ClientState.table.open());
		in.pressKey(InputConstants.KEY_ESCAPE);
		server.runOnServer(s -> {
			for (int i = 2; i >= 0; i--) {
				Crews.act(guest(s, i), Crews.LEAVE, new UUID(0, 0));
			}
		});
		ctx.waitTicks(15);
		Shots.check(ctx, "모두 나가면 파티가 풀린다", () -> ClientState.crew.isEmpty());
	}

	private Guests() {
	}
}
