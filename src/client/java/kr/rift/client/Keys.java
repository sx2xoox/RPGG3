package kr.rift.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.Rift;
import kr.rift.client.fx.Sounds;
import kr.rift.client.fx.Line;
import kr.rift.client.hud.Finds;
import kr.rift.client.hud.GearScreen;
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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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

	public static final KeyMapping RIDE = key("ride", InputConstants.KEY_H);

	public static final KeyMapping SHOP = key("shop", InputConstants.KEY_B);

	/** 소모품. Market.Good 순서와 같다. */
	public static final KeyMapping[] GOODS = {key("kit", InputConstants.KEY_5), key("clip", InputConstants.KEY_6), key("cell", InputConstants.KEY_7)};

	/** 한 틱보다 짧게 눌렀다 뗀 클릭도 놓치지 않는다. */
	private static boolean clicked;

	private static KeyMapping key(String name, int code) {
		return new KeyMapping("key.rift." + name, code, CATEGORY);
	}

	static void register() {
		for (KeyMapping k : SKILLS) {
			KeyMappingHelper.registerKeyMapping(k);
		}
		KeyMappingHelper.registerKeyMapping(RELOAD);
		KeyMappingHelper.registerKeyMapping(EQUIP);
		KeyMappingHelper.registerKeyMapping(GEAR);
		KeyMappingHelper.registerKeyMapping(MESSENGER);
		KeyMappingHelper.registerKeyMapping(RIDE);
		KeyMappingHelper.registerKeyMapping(SHOP);
		for (KeyMapping k : GOODS) {
			KeyMappingHelper.registerKeyMapping(k);
		}
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			clicked |= clicks > 0;
			return armed(player);
		});
		ClientTickEvents.START_CLIENT_TICK.register(Keys::tick);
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
		while (MESSENGER.consumeClick()) {
			mc.gui.setScreen(new MessengerScreen());
		}
		while (SHOP.consumeClick()) {
			mc.gui.setScreen(new ShopScreen());
		}
		for (int i = 0; i < GOODS.length; i++) {
			while (GOODS[i].consumeClick()) {
				if (ClientPlayNetworking.canSend(Packets.Deal.TYPE)) {
					ClientPlayNetworking.send(new Packets.Deal(Shop.USE, i, 1));
				}
			}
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
		for (KeyMapping v : List.of(mc.options.keyDrop, mc.options.keyInventory, mc.options.keySwapOffhand, mc.options.keySaveHotbarActivator)) {
			for (KeyMapping k : SKILLS) {
				if (v.same(k)) {
					while (v.consumeClick()) { }
				}
			}
		}
		if (armed(p) && mc.gui.screen() == null && (clicked || mc.options.keyAttack.isDown())) {
			send(Packets.FIRE);
		}
		clicked = false;
		if (p.getInventory().getSelectedSlot() > 3) {
			p.getInventory().setSelectedSlot(p.getInventory().getSelectedSlot() == 8 ? 3 : 0);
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
