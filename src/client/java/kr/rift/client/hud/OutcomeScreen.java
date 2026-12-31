package kr.rift.client.hud;

import java.util.List;
import java.util.Locale;
import kr.rift.Rift;
import kr.rift.net.Packets;
import kr.rift.run.Find;
import kr.rift.run.Haul;
import kr.rift.run.Raid;
import kr.rift.shop.Market;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 폐역에서 나온 결과. 성공이면 챙긴 것을, 실패면 잃은 것과 지킨 것을 보인다. */
public final class OutcomeScreen extends RiftScreen {
	private static final Identifier FADE = Rift.id("textures/gui/gear/fade.png"), HALO = Rift.id("textures/gui/gear/halo.png");
	private static final int CELL = 115, ROW = 4;
	private static final float W = 562, X = (Draw.W - W) / 2, LEFT = X + 29, RIGHT = X + W - 29, TOP = 106, BOTTOM = 710;
	private final Packets.Outcome o;
	private int age;

	public OutcomeScreen(Packets.Outcome o) {
		super(Component.literal(o.ok() ? "탈출 성공" : "탈출 실패"));
		this.o = o;
	}

	static Identifier art(Find f) {
		return f.gear() != null ? Rift.id("textures/gui/gear/" + f.gear().slot().name().toLowerCase(Locale.ROOT) + "_s.png") : Rift.id("textures/gui/relic/" + f.relic().name().toLowerCase(Locale.ROOT) + ".png");
	}

	@Override
	public void tick() {
		age++;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		int tone = o.ok() ? Hud.MP : 0xFFD0605A, pale = tone & 0xFFFFFF;
		d.text("RIFT", 42, 54, 22, true, TEXT);
		d.fill(56 + d.width("RIFT", 22, true), 39, 57 + d.width("RIFT", 22, true), 56, LINE);
		d.text("탈출 결과", 71 + d.width("RIFT", 22, true), 54, 18, true, TEXT);
		d.fill(42, 70, 1302, 71, LINE);
		d.right("폐역", 1302, 53, 14, false, DIM);
		d.panel(X, TOP, W, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		corners(X - 11, TOP - 11, W + 22, BOTTOM - TOP + 22, 14, 0xA0C8D4DC);
		// 띠
		d.fill(LEFT, TOP + 28, RIGHT, TOP + 33, tone);
		d.fill(LEFT, TOP + 33, RIGHT, TOP + 62, 0x60000000 | pale);
		d.fill(LEFT, TOP + 62, RIGHT, TOP + 63, 0xC0000000 | pale);
		d.text(o.ok() ? "모두 챙겨 나왔습니다" : "안전 칸에 든 것만 남았습니다", LEFT + 9, TOP + 53, 14, true, TEXT);
		d.icon(Hud.icon(o.ok() ? "extract" : "lost"), LEFT, TOP + 90, 56, tone);
		d.text(o.ok() ? "탈출 성공" : "탈출 실패", LEFT + 70, TOP + 131, 40, true, o.ok() ? TEXT : 0xFFB9C0C5);
		int keep = o.ok() ? o.items().size() : Math.min(Haul.SAFE, o.items().size());
		long value = o.items().subList(0, keep).stream().mapToLong(Find::value).sum(), lost = o.items().stream().mapToLong(Find::value).sum() - value;
		float y = TOP + 176;
		d.fill(LEFT, y, RIGHT, y + 1, LINE);
		if (o.ok()) {
			row(y, "남은 시간", Raid.clock(o.left() * 20), "clock", tone);
			row(y + 45, "챙긴 전리품", keep + "개", null, 0);
			row(y + 90, "가치", Market.won(value), "diamond", tone);
		} else {
			row(y, "원인", o.cause(), "warn", tone);
			row(y + 45, "잃은 전리품", o.items().size() - keep + "개 · " + Market.won(lost), null, 0);
			row(y + 90, "지킨 전리품", keep + "개 · " + Market.won(value), "lock", 0xFF9AA4AC);
		}
		cards(y + 162, keep);
		button(LEFT, BOTTOM - 66, RIGHT - LEFT, 39, "close", o.ok() ? "도시로 돌아가기" : "다시 준비하기", o.ok() ? 1 : 2, true, this::onClose);
		corners(LEFT - 6, BOTTOM - 72, RIGHT - LEFT + 12, 51, 8, 0xFF000000 | (o.ok() ? 0xC8D4DC : pale));
	}

	private void row(float y, String name, String value, String icon, int tone) {
		d.text(name, LEFT, y + 29, 18, false, DIM);
		float w = d.right(value, RIGHT, y + 29, 18, true, TEXT);
		if (icon != null) {
			d.icon(Hud.icon(icon), RIGHT - w - 28, y + 13, 19, tone);
		}
		d.fill(LEFT, y + 45, RIGHT, y + 46, LINE);
	}

	/** 성공: 값진 것부터 넷. 실패: 잃은 것 셋과 지킨 것 하나, 지킨 것이 둘이면 둘씩. */
	private void cards(float y, int keep) {
		List<Find> all = o.items();
		if (all.isEmpty()) {
			d.text("전리품이 없습니다", LEFT, y, 14, false, DIM);
			return;
		}
		int safe = o.ok() ? 0 : keep, gone = Math.min(ROW - safe, all.size() - keep);
		d.text(o.ok() ? "챙긴 전리품" : gone > 0 ? "잃은 전리품과 지킨 전리품" : "지킨 전리품", LEFT, y, 14, true, TEXT);
		float step = (RIGHT - LEFT - CELL) / (ROW - 1);
		int n = o.ok() ? Math.min(ROW, all.size()) : gone + safe;
		for (int i = 0; i < n; i++) {
			boolean lost = !o.ok() && i < gone;
			Find f = o.ok() ? all.get(i) : lost ? all.get(keep + i) : all.get(i - gone);
			// 카드가 하나씩 들어온다
			float t = Math.clamp((age - 4 - i * 3) / 5F, 0, 1);
			if (t > 0) {
				card(f, LEFT + i * step, y + 12, lost, !o.ok() && !lost, t);
			}
		}
		int more = o.ok() ? all.size() - n : all.size() - keep - gone;
		if (more > 0) {
			d.text(o.ok() ? "그 밖에 " + more + "개" : "그 밖에 " + more + "개를 잃었습니다", LEFT, y + CELL + 32, 13, false, DIM);
		}
	}

	private void card(Find f, float x, float y, boolean lost, boolean safe, float t) {
		int c = lost ? 0x7C8790 : f.grade().color, a = Math.round(255 * t);
		y += (1 - t) * 8;
		d.panel(x, y, CELL, CELL, 4, 0xB0182028, 0xB0141A20, Math.round((lost ? 0x60 : 0xC0) * t) << 24 | c);
		d.image(FADE, x + 1, y + 1, CELL - 2, CELL - 2, Math.round((lost ? 0x18 : 0x60) * t) << 24 | c);
		if (!lost) {
			d.image(HALO, x + 2, y + 2, CELL - 4, CELL - 4, Math.round(0x40 * t) << 24 | c);
		}
		d.image(art(f), x + 17, y + 9, 81, 81, Math.round((lost ? 0x58 : 0xFF) * t) << 24 | (lost ? 0xB8C0C8 : 0xFFFFFF));
		if (lost) {
			// 빗금
			for (int i = 14; i < CELL * 2 - 10; i += 13) {
				float x0 = Math.max(0, i - CELL + 3), y0 = Math.min(i, CELL - 3);
				d.line(x + x0 + 2, y + y0, x + y0, y + x0 + 2, 1, 0x30A8B4BE);
			}
			d.line(x + 36, y + 70, x + 79, y + 28, 3, a << 24 | 0xC8CED2);
		} else if (safe) {
			d.panel(x + 5, y + 5, 22, 22, 3, 0xD0141B22, 0xD0141B22, 0x60A8B4BE);
			d.icon(Hud.icon("lock"), x + 9, y + 9, 14, TEXT);
		}
		d.fill(x + 8, y + CELL - 10, x + CELL - 8, y + CELL - 7, a << 24 | c);
		if (over(x, y, CELL, CELL)) {
			d.center(f.name(), x + CELL / 2F, y + CELL - 16, 12, true, lost ? DIM : TEXT);
		}
	}

	private void corners(float x, float y, float w, float h, float l, int c) {
		for (int i = 0; i < 4; i++) {
			float cx = i % 2 == 0 ? x : x + w, cy = i < 2 ? y : y + h, sx = i % 2 == 0 ? 0 : -l, sy = i < 2 ? 0 : -l;
			d.fill(cx + sx, cy - 0.6F, cx + sx + l, cy + 0.6F, c);
			d.fill(cx - 0.6F, cy + sy, cx + 0.6F, cy + sy + l, c);
		}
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
