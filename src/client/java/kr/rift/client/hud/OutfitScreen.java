package kr.rift.client.hud;

import kr.rift.Rift;
import kr.rift.client.fx.Sounds;
import kr.rift.client.wear.Dress;
import kr.rift.net.Packets;
import kr.rift.wear.Outfit;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 복장 고르기. 가운데 사람은 게임 속 모습 그대로이고, 끌어서 돌려 볼 수 있다. */
public final class OutfitScreen extends RiftScreen {
	private static final float ROW = 133;
	private Outfit picked;
	private float turn = -24;
	private boolean drag;

	public OutfitScreen() {
		super(Component.literal("복장"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		Outfit now = Outfit.of(minecraft.player);
		picked = picked == null ? now : picked;
		header("장비", "복장");

		frame(X1, 323, "복장", Outfit.values().length + "벌");
		for (Outfit o : Outfit.values()) {
			float x = 58, y = 180 + o.ordinal() * ROW, w = 249, h = ROW - 8;
			boolean on = o == picked, hover = over(x, y, w, h);
			d.panel(x, y, w, h, 4, on ? 0xB0243844 : hover ? 0xA0263440 : 0x90202A34, on ? 0xB01C2E39 : 0x90182028, on ? Hud.MP : EDGE);
			d.clip(x + 1, y + 1, x + 104, y + h - 1);
			d.image(Rift.id("textures/gui/wear/" + o.ordinal() + ".png"), x + 2, y + 8, 100, 146.7F, 0xFFFFFFFF);
			d.unclip();
			d.text(o.ko, x + 112, y + (o == now ? 58 : 68), 17, true, TEXT);
			if (o == now) {
				d.text("입고 있음", x + 112, y + 80, 13, false, Hud.MP);
			}
			spot(x, y, w, h, "wear." + o.name(), () -> {
				picked = o;
				Sounds.own("tick");
			});
		}

		frame(X2, 888, picked.ko, null);
		d.right("끌어서 돌리기", 871, 137, 13, false, DIM);
		// 발밑의 옅은 바닥
		for (int i = 0; i < 5; i++) {
			float r = 150 - i * 22;
			d.fill(617 - r, 664 + i * 2, 617 + r, 666 + i * 2, 0x1888A0B0);
			d.fill(617 - r, 662 - i * 2, 617 + r, 664 - i * 2, 0x1888A0B0);
		}
		if (minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player).createRenderState(minecraft.player, 1) instanceof AvatarRenderState s) {
			s.shadowPieces.clear();
			s.outlineColor = 0;
			s.nameTag = null;
			s.setData(Dress.OUTFIT, picked);
			s.yRot = s.xRot = 0;
			s.walkAnimationSpeed = 0;
			s.isCrouching = false;
			s.rightHandItemState.clear();
			s.leftHandItemState.clear();
			s.rightHandItemStack = s.leftHandItemStack = ItemStack.EMPTY;
			d.person(s, X2 + 10, 176, 878, 712, 245, turn);
		}

		frame(X3, RIGHT, "구성", null);
		float y = 194;
		for (String line : wrap(picked.text, RIGHT - X3 - 34, 14)) {
			d.text(line, 928, y, 14, false, DIM);
			y += 20;
		}
		d.fill(928, y, 1285, y + 1, LINE);
		y += 32;
		for (String part : picked.parts) {
			d.fill(928, y - 9, 931, y + 1, Hud.MP);
			d.text(part, 942, y, 15, true, TEXT);
			y += 30;
		}
		d.text("복장은 겉모습만 바꿉니다. 능력치는 그대로입니다.", 928, 656, 13, false, DIM);
		button(928, 672, 110, 34, "back", "장비로", 0, true, () -> minecraft.gui.setScreen(new GearScreen()));
		button(1048, 672, 237, 34, "wear", picked == now ? "입고 있음" : "입기", 1, picked != now, () -> {
			if (ClientPlayNetworking.canSend(Packets.Wear.TYPE)) {
				ClientPlayNetworking.send(new Packets.Wear(picked.ordinal()));
				Sounds.own("equip");
			}
		});
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		drag = e.isLeftMouse() && over(X2, TOP, 888 - X2, BOTTOM - TOP);
		return drag || super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (drag) {
			turn -= (float) dx * 1.6F;
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		drag = false;
		return super.mouseReleased(e);
	}
}
