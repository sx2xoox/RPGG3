package kr.rift.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.Rift;
import kr.rift.combat.Skill;
import kr.rift.item.RiftItems;
import kr.rift.net.Packets;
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
		key("dash", InputConstants.KEY_Q), key("ward", InputConstants.KEY_E), key("shock", InputConstants.KEY_F), key("burst", InputConstants.KEY_X), key("melee", InputConstants.KEY_V)
	};
	public static final KeyMapping RELOAD = key("reload", InputConstants.KEY_R);

	private static KeyMapping key(String name, int code) {
		return new KeyMapping("key.rift." + name, code, CATEGORY);
	}

	static void register() {
		for (KeyMapping k : SKILLS) {
			KeyMappingHelper.registerKeyMapping(k);
		}
		KeyMappingHelper.registerKeyMapping(RELOAD);
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> armed(player));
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
				if (Skill.values()[i] == Skill.DASH || armed(p)) {
					send(Packets.SKILL + i);
				}
			}
		}
		while (RELOAD.consumeClick()) {
			send(Packets.RELOAD);
		}
		for (KeyMapping v : List.of(mc.options.keyDrop, mc.options.keyInventory, mc.options.keySwapOffhand, mc.options.keySaveHotbarActivator)) {
			for (KeyMapping k : SKILLS) {
				if (v.same(k)) {
					while (v.consumeClick()) { }
				}
			}
		}
		if (armed(p) && mc.gui.screen() == null && mc.options.keyAttack.isDown()) {
			send(Packets.FIRE);
		}
		if (p.getInventory().getSelectedSlot() > 3) {
			p.getInventory().setSelectedSlot(p.getInventory().getSelectedSlot() == 8 ? 3 : 0);
		}
	}

	private static void send(int action) {
		if (ClientPlayNetworking.canSend(Packets.Act.TYPE)) {
			ClientPlayNetworking.send(new Packets.Act(action));
		}
	}

	private Keys() {
	}
}
