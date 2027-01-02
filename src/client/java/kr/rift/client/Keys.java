package kr.rift.client;

import net.minecraft.world.level.block.state.BlockState;
import kr.rift.world.Flats;
import kr.rift.home.Home;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.Rift;
import kr.rift.craft.Workshop;
import kr.rift.client.fx.Sounds;
import kr.rift.client.fx.Line;
import kr.rift.client.fx.Rods;
import kr.rift.fish.Fishing;
import kr.rift.block.RiftBlocks;
import kr.rift.client.hud.CodexScreen;
import kr.rift.client.hud.CraftScreen;
import kr.rift.client.hud.CrewScreen;
import kr.rift.client.hud.Finds;
import kr.rift.client.hud.GearScreen;
import kr.rift.client.hud.GrowScreen;
import kr.rift.client.hud.MapScreen;
import kr.rift.client.hud.MessengerScreen;
import kr.rift.client.hud.OutcomeScreen;
import kr.rift.client.hud.ShopScreen;
import kr.rift.client.ride.Riding;
import kr.rift.combat.Skill;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.item.RiftItems;
import kr.rift.net.Packets;
import kr.rift.shop.Shop;
import kr.rift.social.Crews;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** 전용 키. 같은 키를 쓰는 바닐라 기능(버리기·보관함·손 바꾸기)은 전투 중에 눌리지 않게 비운다. */
public final class Keys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Rift.id("combat"));
	/** Skill 순서와 같다. */
	public static final KeyMapping[] SKILLS = {
		key("dash", InputConstants.KEY_Q), key("ward", InputConstants.KEY_E), key("shock", InputConstants.KEY_F), key("burst", InputConstants.KEY_X), key("melee", InputConstants.KEY_V), key("wire", InputConstants.KEY_C)
	};
	public static final KeyMapping RELOAD = key("reload", InputConstants.KEY_R);

	/** 방금 주운 더 좋은 장비를 바로 낀다. */
	public static final KeyMapping EQUIP = key("equip", InputConstants.KEY_G);

	public static final KeyMapping GEAR = key("gear", InputConstants.KEY_I);

	public static final KeyMapping MESSENGER = key("messenger", InputConstants.KEY_TAB);

	public static final KeyMapping PARTY = key("party", InputConstants.KEY_P);

	/** 파티 초대와 거래 요청에 답한다. */
	public static final KeyMapping YES = key("yes", InputConstants.KEY_Y), NO = key("no", InputConstants.KEY_N);

	public static final KeyMapping GROW = key("grow", InputConstants.KEY_K);
	/** 도감과 업적. */
	public static final KeyMapping CODEX = key("codex", InputConstants.KEY_L);

	/** 주간 의뢰와 순위. */
	public static final KeyMapping WEEK = key("week", InputConstants.KEY_J);

	public static final KeyMapping MAP = key("map", InputConstants.KEY_M);

	public static final KeyMapping RIDE = key("ride", InputConstants.KEY_H);

	public static final KeyMapping SHOP = key("shop", InputConstants.KEY_B);

	/** 소모품. Market.Good 순서와 같다. */
	public static final KeyMapping[] GOODS = {key("kit", InputConstants.KEY_5), key("clip", InputConstants.KEY_6), key("cell", InputConstants.KEY_7)};

	/** 한 틱보다 짧게 눌렀다 뗀 클릭도 놓치지 않는다. */
	private static boolean clicked;

	private static KeyMapping key(String name, int code) {
		return new KeyMapping("key.rift." + name, code, CATEGORY);
	}

	/** 이 모드가 쓰는 키 전부. 설정 화면에 나오는 순서다. */
	public static List<KeyMapping> all() {
		List<KeyMapping> out = new java.util.ArrayList<>(List.of(SKILLS));
		out.addAll(List.of(RELOAD, EQUIP, GEAR, GROW, CODEX, WEEK, MAP, MESSENGER, SHOP, PARTY, RIDE, YES, NO));
		out.addAll(List.of(GOODS));
		return out;
	}

	static void register() {
		all().forEach(KeyMappingHelper::registerKeyMapping);
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			clicked |= clicks > 0;
			return armed(player) || Rods.mine() != null;
		});
		ClientTickEvents.START_CLIENT_TICK.register(Keys::tick);
		// 공방 모루를 오른쪽 단추로 누르면 만들기 화면이 열린다
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() && level.getBlockState(hit.getBlockPos()).is(RiftBlocks.get("fish_box"))) {
				if (hand == InteractionHand.MAIN_HAND) {
					reel(Fishing.OPEN);
				}
				return InteractionResult.SUCCESS;
			}
			if (level.isClientSide() && home(level.getBlockState(hit.getBlockPos()), player.position(), hand == InteractionHand.MAIN_HAND)) {
				return InteractionResult.SUCCESS;
			}
			if (!level.isClientSide() || !Workshop.opens(level.getBlockState(hit.getBlockPos()))) {
				return InteractionResult.PASS;
			}
			if (hand == InteractionHand.MAIN_HAND) {
				Minecraft.getInstance().gui.setScreen(new CraftScreen());
				Sounds.own("tick");
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** 집의 진열대, 침대, 현관문과 길가의 인터폰. 집에 있는 물건이면 true. */
	private static boolean home(BlockState s, net.minecraft.world.phys.Vec3 at, boolean go) {
		boolean rack = Home.is(s, "home_rack", "home_rack_side"), bed = Home.is(s, "home_bed", "home_bed_side"), door = Home.is(s, "home_door", "home_door_top"), phone = Home.is(s, "home_phone");
		boolean mine = ClientState.den.flat >= 0 && Flats.at(at) == ClientState.den.flat;
		if (!phone && !door && !(mine && (rack || bed))) {
			return false;
		}
		if (go && rack) {
			Minecraft.getInstance().gui.setScreen(new kr.rift.client.hud.HomeScreen());
			Sounds.own("tick");
		} else if (go) {
			ClientPlayNetworking.send(new Packets.HomeAct(phone ? Home.ASK : door ? Home.LEAVE : Home.WAKE, 0));
			Sounds.own(phone ? "tick" : "equip");
		}
		return true;
	}

	public static boolean armed(LocalPlayer p) {
		ItemStack s = p.getMainHandItem();
		return RiftItems.WEAPONS.stream().anyMatch(n -> s.is(RiftItems.get(n)));
	}

	private static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			return;
		}
		ClientState.tick();
		if (ClientState.outcome != null && p.isAlive() && mc.gui.screen() == null) {
			mc.gui.setScreen(new OutcomeScreen(ClientState.outcome));
			Sounds.own(ClientState.outcome.ok() ? "escaped" : "failed");
			ClientState.outcome = null;
		}
		// 방아쇠를 놓으면 총구가 원래 자리로 내려온다
		if (ClientState.recoil > 0.01F && !mc.options.keyAttack.isDown()) {
			float back = ClientState.recoil * 0.35F;
			ClientState.recoil -= back;
			p.setXRot(p.getXRot() + back);
		}
		boolean look = mc.gui.screen() == null && mc.options.keyUse.isDown() && p.getMainHandItem().is(RiftItems.get(kr.rift.gear.Gun.RAIL.item)) && ClientState.now.reload() == 0 && !p.isSpectator() && p.isAlive() && mc.options.getCameraType().isFirstPerson();
		ClientState.scope = Math.clamp(ClientState.scope + (look ? 0.34F : -0.5F), 0, 1);
		if (p.isSpectator()) {
			return;
		}
		for (int i = 0; i < SKILLS.length; i++) {
			while (SKILLS[i].consumeClick()) {
				if (Skill.values()[i] == Skill.DASH || Skill.values()[i] == Skill.WIRE || armed(p)) {
					send(Packets.SKILL + i);
				}
			}
		}
		while (RIDE.consumeClick()) {
			if (ClientPlayNetworking.canSend(Packets.Call.TYPE)) {
				ClientPlayNetworking.send(new Packets.Call(-1));
			}
		}
		Riding.tick(mc);
		Line.tick(mc, p);
		while (RELOAD.consumeClick()) {
			send(Packets.RELOAD);
		}
		while (GEAR.consumeClick()) {
			mc.gui.setScreen(new GearScreen());
		}
		while (GROW.consumeClick()) {
			mc.gui.setScreen(new GrowScreen());
		}
		while (CODEX.consumeClick()) {
			mc.gui.setScreen(new CodexScreen());
		}
		while (WEEK.consumeClick()) {
			mc.gui.setScreen(new kr.rift.client.hud.WeekScreen());
		}
		while (MAP.consumeClick()) {
			mc.gui.setScreen(new MapScreen());
		}
		while (MESSENGER.consumeClick()) {
			mc.gui.setScreen(new MessengerScreen());
		}
		while (SHOP.consumeClick()) {
			mc.gui.setScreen(new ShopScreen());
		}
		while (PARTY.consumeClick()) {
			mc.gui.setScreen(new CrewScreen(CrewScreen.Tab.TRADE));
		}
		for (KeyMapping k : List.of(YES, NO)) {
			while (k.consumeClick()) {
				if (ClientState.asked.kind() >= 0 && ClientPlayNetworking.canSend(Packets.Social.TYPE)) {
					ClientPlayNetworking.send(new Packets.Social(k == YES ? Crews.YES : Crews.NO, new java.util.UUID(0, 0)));
					Sounds.own("tick");
				}
			}
		}
		for (int i = 0; i < GOODS.length; i++) {
			while (GOODS[i].consumeClick()) {
				if (ClientPlayNetworking.canSend(Packets.Deal.TYPE)) {
					ClientPlayNetworking.send(new Packets.Deal(Shop.USE, i, 1));
				}
			}
		}
		boolean fishing = Rods.mine() != null;
		if (fishing) {
			fish(mc);
		}
		// 네 칸만 쓰므로 5번부터는 무기를 바꾸지 않는다
		for (int i = 4; i < 9; i++) {
			while (mc.options.keyHotbarSlots[i].consumeClick()) { }
		}
		while (EQUIP.consumeClick()) {
			Gear g = Finds.offer();
			if (g != null && ClientPlayNetworking.canSend(Packets.GearAct.TYPE)) {
				ClientPlayNetworking.send(new Packets.GearAct(Armory.EQUIP, g.id()));
				Sounds.own("equip");
			}
		}
		for (KeyMapping v : List.of(mc.options.keyOtherPlayers, mc.options.keyDrop, mc.options.keyInventory, mc.options.keyAdvancements, mc.options.keySwapOffhand, mc.options.keySaveHotbarActivator)) {
			for (KeyMapping k : all()) {
				if (v.same(k)) {
					while (v.consumeClick()) { }
				}
			}
		}
		if (armed(p) && mc.gui.screen() == null && (clicked || mc.options.keyAttack.isDown())) {
			send(Packets.FIRE);
		}
		clicked = false;
		if (fishing) {
			p.getInventory().setSelectedSlot(Fishing.SLOT);
		} else if (p.getInventory().getSelectedSlot() > 3 && !p.getMainHandItem().is(RiftItems.get("mana_rod"))) {
			p.getInventory().setSelectedSlot(p.getInventory().getSelectedSlot() == 8 ? 3 : 0);
		}
	}

	/** 낚시하는 동안 1~4 는 도구, 왼쪽 단추는 던지기와 감기다. */
	private static void fish(Minecraft mc) {
		for (int i = 0; i < 4; i++) {
			while (mc.options.keyHotbarSlots[i].consumeClick()) {
				if (i > 0) {
					reel(Fishing.BAIT + i - 1);
				}
			}
		}
		boolean down = mc.gui.screen() == null && mc.options.keyAttack.isDown();
		if (mc.gui.screen() == null && clicked && !reeling || down && !reeling) {
			reel(Fishing.PRESS);
			reeling = true;
		}
		if (!down && reeling) {
			reel(Fishing.FREE);
			reeling = false;
		}
	}

	private static boolean reeling;

	private static void reel(int op) {
		if (ClientPlayNetworking.canSend(Packets.Reel.TYPE)) {
			ClientPlayNetworking.send(new Packets.Reel(op));
		}
	}

	public static void send(int action) {
		if (ClientPlayNetworking.canSend(Packets.Act.TYPE)) {
			ClientPlayNetworking.send(new Packets.Act(action));
		}
	}

	private Keys() {
	}
}
