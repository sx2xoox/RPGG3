package kr.rift.test;

import java.util.concurrent.atomic.AtomicInteger;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Rods;
import kr.rift.client.fx.Sounds;
import kr.rift.client.hud.FishHud;
import kr.rift.fish.Angler;
import kr.rift.fish.Creel;
import kr.rift.fish.Fish;
import kr.rift.fish.Fishing;
import kr.rift.item.RiftItems;
import kr.rift.world.CityPlan;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** 한강 낚시: 도구함을 눌러 던지고, 입질을 받아 감아올린다. */
final class Anglers {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		BlockPos box = CityPlan.fishing(-108, 745);
		System.out.println("낚시 자리 " + box);
		server.runCommand("gamemode adventure @a");
		int seen = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
		ctx.runOnClient(mc -> mc.options.renderDistance().set(11));      // 사장교까지 보이게
		server.runCommand("tp @a " + (box.getX() - 5.5) + " 64.5 " + (box.getZ() - 5.5) + " -48 16");
		AtomicInteger far = new AtomicInteger();
		ctx.waitFor(mc -> far.incrementAndGet() > 1000 || far.get() > 160 && mc.level.getChunkSource().hasChunk(0, 54) && mc.level.getChunkSource().hasChunk(1, 56), 1100);
		Shots.snapNow(ctx, "fish_spot");
		server.runCommand("tp @a " + (box.getX() + 0.5) + " 62 " + (box.getZ() - 1.5) + " 0 38");
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "fish_prompt");
		ctx.getInput().pressKey(o -> o.keyUse);
		ctx.waitTicks(6);
		Shots.check(ctx, "도구함을 누르면 낚싯대를 든다", () -> Rods.mine() != null && Minecraft.getInstance().player.getMainHandItem().is(RiftItems.get("mana_rod")));
		server.runCommand("tp @a " + (box.getX() + 1.5) + " 62 " + (box.getZ() + 1.3) + " -62 7");
		ctx.waitTicks(70);
		Shots.snapNow(ctx, "fish_ready");
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(22);
		Shots.check(ctx, "찌가 물에 떨어졌다", () -> Rods.mine().state() == Angler.State.WAIT.ordinal() && Sounds.PLAYED.getOrDefault("plop", 0) > 0);
		Shots.snapNow(ctx, "fish_wait");
		bite(ctx, server, Fish.CARP, 71.4F);
		Shots.snapNow(ctx, "fish_fight");
		long money = ctx.computeOnClient(mc -> ClientState.purse.money);
		ctx.getInput().holdKey(o -> o.keyAttack);
		for (int i = 0; i < 900 && ctx.computeOnClient(mc -> Rods.mine().state() == Angler.State.FIGHT.ordinal()); i++) {
			// 화면의 바늘만 보고 감고 늦춘다
			boolean pull = ctx.computeOnClient(mc -> Rods.mine().runs() ? Rods.mine().tension() < 45 : Rods.mine().tension() < 66);
			if (pull) {
				ctx.getInput().holdKey(o -> o.keyAttack);
			} else {
				ctx.getInput().releaseKey(o -> o.keyAttack);
			}
			ctx.waitTicks(1);
		}
		ctx.getInput().releaseKey(o -> o.keyAttack);
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "fish_card");
		Shots.check(ctx, "잉어를 건지고 돈을 받았다", () -> FishHud.last() != null && FishHud.last().fish() == Fish.CARP.ordinal() && FishHud.last().best() && ClientState.purse.money == money + Fish.CARP.price(71.4F));
		ctx.getInput().pressKey(o -> o.keyHotbarSlots[1]);
		ctx.waitTicks(4);
		Shots.check(ctx, "2번 키로 떡밥을 단다", () -> Rods.mine().baited() == 3 && Rods.mine().bait() == Creel.BAIT - 1);
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(22);
		bite(ctx, server, Fish.PERCH, 41);
		server.runOnServer(s -> Fishing.angler(s.getPlayerList().getPlayers().getFirst()).far = 30);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "fish_net");
		ctx.getInput().pressKey(o -> o.keyHotbarSlots[2]);
		ctx.waitTicks(4);
		Shots.check(ctx, "3번 키로 뜰채를 쓴다", () -> FishHud.last().fish() == Fish.PERCH.ordinal() && Rods.mine().net() == Creel.NET - 1);
		server.runCommand("tp @a " + (box.getX() + 0.5) + " 62 " + (box.getZ() - 20.5) + " 0 0");
		ctx.waitTicks(6);
		Shots.check(ctx, "자리를 뜨면 낚시를 접는다", () -> Rods.mine() == null && Minecraft.getInstance().player.getInventory().getItem(Fishing.SLOT).isEmpty() && Minecraft.getInstance().player.getInventory().getSelectedSlot() == 0);
		ctx.runOnClient(mc -> mc.options.renderDistance().set(seen));
	}

	/** 기다리는 시간만 줄이고 입질에는 직접 단추를 누른다. 무엇이 무는지는 정해 둔다. */
	private static void bite(ClientGameTestContext ctx, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server, Fish fish, float cm) {
		server.runOnServer(s -> Fishing.angler(s.getPlayerList().getPlayers().getFirst()).timer = 1);
		AtomicInteger n = new AtomicInteger();
		ctx.waitFor(mc -> Rods.mine().state() == Angler.State.BITE.ordinal() || n.incrementAndGet() > 60);
		ctx.waitTicks(2);
		if (fish == Fish.CARP) {
			Shots.snapNow(ctx, "fish_bite");
		}
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(3);
		Shots.check(ctx, "입질을 받아챘다", () -> Rods.mine().state() == Angler.State.FIGHT.ordinal());
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			Fishing.angler(p).fish = fish;
			Fishing.angler(p).cm = cm;
		});
	}

	private Anglers() {
	}
}
