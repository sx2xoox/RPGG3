package kr.rift.client.hud;

import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/** 쓰러졌을 때. 결과 화면과 같은 틀에 무엇에 쓰러졌고 무엇이 남는지만 보인다. */
public final class FallenScreen extends RiftScreen {
	/** 싸우다 누르던 단추로 바로 넘어가지 않게 잠깐 막는다. */
	private static final int WAIT = 20;
	private static final int TONE = 0xFFD0605A;
	private static final float W = 562, X = (Draw.W - W) / 2, LEFT = X + 29, RIGHT = X + W - 29, TOP = 190, BOTTOM = 566;
	private final String cause;
	private int age;
	private boolean sent;

	public FallenScreen() {
		super(Component.literal("쓰러졌습니다"));
		LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
		cause = p == null ? "쓰러짐" : cause(p.getLastDamageSource());
	}

	private static String cause(DamageSource s) {
		if (s == null) {
			return "쓰러짐";
		}
		return s.getEntity() != null ? s.getEntity().getDisplayName().getString() : s.is(DamageTypes.FALL) ? "높은 곳에서 떨어짐" : s.is(DamageTypes.DROWN) ? "물에 빠짐" : "쓰러짐";
	}

	@Override
	public void tick() {
		age++;
		if (minecraft.player != null && minecraft.player.isAlive()) {
			minecraft.gui.setScreen(null);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		boolean raid = ClientState.outcome != null, can = age >= WAIT && !sent;
		d.panel(X, TOP, W, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		corners(X - 11, TOP - 11, W + 22, BOTTOM - TOP + 22, 14, 0xA0C8D4DC);
		d.fill(LEFT, TOP + 28, RIGHT, TOP + 33, TONE);
		d.icon(Hud.icon("lost"), LEFT, TOP + 58, 56, TONE);
		d.text("쓰러졌습니다", LEFT + 70, TOP + 99, 40, true, TEXT);
		float y = TOP + 144;
		d.fill(LEFT, y, RIGHT, y + 1, LINE);
		row(y, "원인", cause);
		row(y + 45, "장비와 돈", "그대로 있습니다");
		row(y + 90, "일어날 곳", raid ? ClientState.site().ko() + " 앞" : "시작 지점");
		button(LEFT, BOTTOM - 66, 376, 39, "rise", "다시 일어나기", 1, can, () -> {
			sent = true;
			minecraft.player.respawn();
			Sounds.own("tick");
		});
		button(LEFT + 388, BOTTOM - 66, RIGHT - LEFT - 388, 39, "leave", "나가기", 0, can, () -> {
			minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
			minecraft.disconnectWithSavingScreen();
			minecraft.gui.setScreen(new TitleScreen());
		});
	}

	private void row(float y, String name, String value) {
		d.text(name, LEFT, y + 29, 18, false, DIM);
		d.right(value, RIGHT, y + 29, 18, true, TEXT);
		d.fill(LEFT, y + 45, RIGHT, y + 46, LINE);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}
}
