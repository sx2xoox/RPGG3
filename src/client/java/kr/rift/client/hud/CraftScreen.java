package kr.rift.client.hud;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.craft.Bench;
import kr.rift.craft.Mat;
import kr.rift.craft.Recipe;
import kr.rift.craft.Workshop;
import kr.rift.gear.Affix;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.net.Packets;
import kr.rift.shop.Market;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 공방 화면. 모루가 보이는 채로 왼쪽에서 제작법을 고르고 오른쪽에서 만든다. */
public final class CraftScreen extends RiftScreen {
	private static final float L0 = 42, L1 = 322, R0 = 912, R1 = 1301, ROW = 73, LIST0 = 221, LIST1 = 707;
	private static final Identifier HALO = Rift.id("textures/gui/gear/halo.png");

	public enum Tab {
		WEAPON("무기"), ARMOR("방어구"), CORE("코어"), MATERIAL("재료"), BOOK("도감");

		final String ko;

		Tab(String ko) {
			this.ko = ko;
		}

		boolean has(Recipe r) {
			return switch (this) {
				case WEAPON -> r.slot != null && r.slot.ordinal() < Slot.VEST.ordinal();
				case ARMOR -> r.slot == Slot.VEST;
				case CORE -> r.slot == Slot.CORE;
				case MATERIAL -> r.slot == null;
				case BOOK -> r.unique != null;
			};
		}
	}

	private static Tab tab = Tab.WEAPON;
	private static int filter;
	private int selected = -1, times = 1, age, flash;
	private Affix affix;
	private float scroll, want;

	public CraftScreen() {
		super(Component.literal("공방"));
	}

	public static boolean up() {
		return Minecraft.getInstance().gui.screen() instanceof CraftScreen;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		// 모루와 공방이 그대로 보인다
	}

	@Override
	public void tick() {
		age++;
		flash = Math.max(0, flash - 1);
		if (minecraft.player == null || !minecraft.player.isAlive() || Workshop.anvil(minecraft.level, minecraft.player.position()) == null) {
			onClose();
		}
	}

	private static String[] filters() {
		return switch (tab) {
			case WEAPON -> new String[] {"전체", "총", "근접", "드론", "건틀릿"};
			case MATERIAL -> new String[] {"전체", "소모품", "재료"};
			case BOOK -> new String[] {"전체", "익힌 것", "모르는 것"};
			default -> new String[] {"전체", "고급", "희귀", "영웅", "전설"};
		};
	}

	private static boolean passes(Recipe r) {
		if (!tab.has(r) || filter == 0) {
			return tab.has(r);
		}
		return switch (tab) {
			case WEAPON -> r.slot.ordinal() == filter - 1;
			case MATERIAL -> (r.good != null) == (filter == 1);
			case BOOK -> ClientState.bench.known.contains(r.unique) == (filter == 1);
			default -> r.grade.ordinal() == filter;
		};
	}

	static Identifier art(Recipe r) {
		String n = r.slot != null ? "gear/" + (r.arm != null ? r.arm.name() : r.slot.name()).toLowerCase(Locale.ROOT) : "shop/" + (r.good != null ? r.good.name() : r.mat.name()).toLowerCase(Locale.ROOT);
		return Rift.id("textures/gui/" + n + ".png");
	}

	static Identifier art(Mat m) {
		return Rift.id("textures/gui/shop/" + m.name().toLowerCase(Locale.ROOT) + ".png");
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		new Draw(g, minecraft).dim(0x30101820);
		scroll += (want - scroll) * 0.35F;
		tabs();
		List<Recipe> all = Recipe.ALL.stream().filter(CraftScreen::passes).toList();
		Recipe pick = all.stream().filter(r -> r.id == selected).findFirst().orElse(all.isEmpty() ? null : all.getFirst());
		if (pick != null && pick.id != selected) {
			choose(pick);
		}
		list(all, pick);
		if (pick != null) {
			inspect(pick);
		}
	}

	private void tabs() {
		d.fill(-400, -400, Draw.W + 400, 71, 0xC8121820);
		d.fill(-400, 70, Draw.W + 400, 71, LINE);
		d.text("RIFT", X1, 54, 22, true, TEXT);
		float x = X1 + d.width("RIFT", 22, true) + 14;
		d.fill(x, 39, x + 1, 56, LINE);
		x += 15;
		d.text("공방", x, 54, 18, true, TEXT);
		x += d.width("공방", 18, true) + 46;
		for (Tab t : Tab.values()) {
			float w = d.width(t.ko, 17, true);
			boolean on = t == tab;
			d.text(t.ko, x, 53, 17, true, on ? GOLD : over(x - 10, 30, w + 20, 40) ? TEXT : DIM);
			if (on) {
				d.fill(x - 9, 68.5F, x + w + 9, 71.5F, GOLD);
			}
			spot(x - 10, 30, w + 20, 40, "tab." + t.name(), () -> {
				tab = t;
				filter = 0;
				selected = -1;
				scroll = want = 0;
			});
			x += w + 30;
		}
		float w = d.right(Market.won(ClientState.purse.money), RIGHT, 53, 17, true, TEXT);
		d.right("시장 골목 공방", RIGHT - w - 22, 52, 13, false, DIM);
	}

	private void list(List<Recipe> all, Recipe pick) {
		Bench b = ClientState.bench;
		Loadout l = ClientState.kit;
		d.panel(L0, TOP, L1 - L0, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text("제작법", L0 + 17, 136, 18, true, TEXT);
		d.text(tab.ko, L0 + 26 + d.width("제작법", 18, true), 136, 18, false, DIM);
		List<Recipe> whole = Recipe.ALL.stream().filter(tab::has).toList();
		d.text(whole.stream().filter(r -> b.open(r, l.stage)).count() + " / " + whole.size() + " 사용 가능", L0 + 17, 154, 12.5F, false, DIM);
		d.fill(L0 + 17, 168, L1 - 16, 169, LINE);
		String[] f = filters();
		float w = 0;
		for (String s : f) {
			w += d.width(s, 12.5F, true) + 15;
		}
		d.panel(L0 + 17, 184, w, 23, 4, 0x60101820, 0x60101820, EDGE);
		float x = L0 + 17;
		for (int i = 0; i < f.length; i++) {
			int n = i;
			float q = d.width(f[i], 12.5F, true) + 15;
			if (i == filter) {
				d.panel(x, 184, q, 23, 4, 0xC0445260, 0xC0445260, 0xA0A8B8C4);
			}
			d.center(f[i], x + q / 2, 200, 12.5F, i == filter, i == filter ? TEXT : over(x, 184, q, 23) ? TEXT : DIM);
			spot(x, 184, q, 23, "filter." + i, () -> {
				filter = n;
				selected = -1;
				scroll = want = 0;
			});
			x += q;
		}
		float most = Math.max(0, all.size() * ROW - 8 - (LIST1 - LIST0));
		want = Math.clamp(want, 0, most);
		d.clip(L0 + 12, LIST0 - 4, L1 - 12, LIST1);
		for (int i = 0; i < all.size(); i++) {
			float y = LIST0 + i * ROW - scroll;
			if (y > LIST0 - ROW && y < LIST1) {
				row(all.get(i), y, all.get(i) == pick);
			}
		}
		d.unclip();
		if (all.isEmpty()) {
			d.center("해당하는 제작법이 없습니다", (L0 + L1) / 2, 420, 13, false, FAINT);
		}
		if (most > 0) {
			float h = (LIST1 - LIST0) * (LIST1 - LIST0) / (most + LIST1 - LIST0);
			d.fill(L1 - 8, LIST0 + (LIST1 - LIST0 - h) * scroll / most, L1 - 6, LIST0 + (LIST1 - LIST0 - h) * scroll / most + h, 0x80B8C8D4);
		}
	}

	private void row(Recipe r, float y, boolean on) {
		float x = L0 + 17, w = L1 - L0 - 33, h = 65;
		boolean open = ClientState.bench.open(r, ClientState.kit.stage), can = open && ClientState.bench.room(r, ClientState.kit, ClientState.purse) > 0;
		int c = r.grade.color, top = open ? 0x58000000 | c & 0xFFFFFF : 0x50303A44, low = open ? 0x28000000 | c & 0xFFFFFF : 0x40202830;
		d.panel(x, y, w, h, 5, 0xC0161D26, 0xC0161D26, 0);
		if (on) {
			for (int i = 3; i > 0; i--) {
				d.panel(x - i, y - i, w + i * 2, h + i * 2, 5 + i, 0, 0, (0x50 / i) << 24 | GOLD & 0xFFFFFF);
			}
		}
		d.panel(x, y, w, h, 5, top, low, on ? GOLD : over(x, y, w, h) && my < LIST1 ? 0xC0D0DCE4 : open ? 0x80000000 | c & 0xFFFFFF : 0x40889AA8);
		float a = open ? 1 : 0.35F;
		d.image(art(r), x + 3, y + 14, 66, 36.7F, Math.round(255 * a) << 24 | 0xFFFFFF);
		d.text(r.name, x + 74, y + 29, 15, true, open ? TEXT : DIM);
		String t = r.grade.ko;
		float tw = d.width(t, 11.5F, true) + 10;
		d.panel(x + 74, y + 37, tw, 17, 3, (open ? 0x50 : 0x20) << 24 | c & 0xFFFFFF, (open ? 0x50 : 0x20) << 24 | c & 0xFFFFFF, (open ? 0xC0 : 0x50) << 24 | c & 0xFFFFFF);
		d.center(t, x + 74 + tw / 2, y + 50, 11.5F, true, open ? 0xFF000000 | c : FAINT);
		if (!open) {
			d.text(r.unique != null ? "설계도가 없음" : "침식 " + r.stage() + "단계부터", x + 82 + tw, y + 50, 12, false, FAINT);
		} else if (can) {
			d.text("만들 수 있음", x + 82 + tw, y + 50, 12, false, GOOD);
		}
		if (r.makes > 1) {
			d.panel(x + 7, y + 7, 24, 16, 3, 0xC0182028, 0xC0182028, EDGE);
			d.center("×" + r.makes, x + 19, y + 19, 11.5F, true, TEXT);
		}
		if (y + h / 2 > LIST0 && y + h / 2 < LIST1) {
			spot(x, Math.max(y, LIST0), w, Math.min(y + h, LIST1) - Math.max(y, LIST0), "recipe." + r.id, () -> choose(r));
		}
	}

	private void choose(Recipe r) {
		selected = r.id;
		times = 1;
		affix = r.slot == null ? null : r.choices().contains(affix) ? affix : r.choices().getFirst();
	}

	private void inspect(Recipe r) {
		Bench b = ClientState.bench;
		Loadout l = ClientState.kit;
		float x = R0 + 16, right = R1 - 17;
		int c = 0xFF000000 | r.grade.color;
		boolean open = b.open(r, l.stage);
		int room = b.room(r, l, ClientState.purse);
		d.panel(R0, TOP, R1 - R0, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text("제작", x, 136, 18, true, TEXT);
		d.text(r.slot != null ? "침식 " + l.stage + "단계 장비로 만들어집니다" : "재료만 있으면 바로 만듭니다", x, 154, 12.5F, false, DIM);
		d.fill(x, 168, right, 169, LINE);
		d.text(r.name, x, 196, 17, true, TEXT);
		float bw = d.width(r.grade.ko, 12, true) + 12;
		d.panel(right - bw, 182, bw, 18, 3, 0x40000000 | r.grade.color & 0xFFFFFF, 0x40000000 | r.grade.color & 0xFFFFFF, c);
		d.center(r.grade.ko, right - bw / 2, 195.5F, 12, true, c);
		d.text(r.slot != null ? r.arm != null ? r.arm.ko() : r.slot.ko : r.good != null ? "소모품" : "재료", x, 214, 12.5F, false, DIM);
		// 모눈 위에 올린 물건
		for (int i = 0; i <= 12; i++) {
			d.fill(1012 + i * 16 - 0.5F, 228, 1012 + i * 16 + 0.5F, 380, 0x1450C8DC);
		}
		for (int i = 0; i <= 9; i++) {
			d.fill(1008, 232 + i * 16 - 0.5F, 1208, 232 + i * 16 + 0.5F, 0x1450C8DC);
		}
		float bob = (float) Math.sin((age + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 18) * 2.5F;
		d.image(HALO, 988, 214, 240, 180, (flash > 0 ? 0xB0 : 0x58) << 24 | r.grade.color & 0xFFFFFF);
		d.image(art(r), 972, 230 + bob, 272, 151, open ? 0xFFFFFFFF : 0x80FFFFFF);
		if (r.slot != null) {
			gear(r, l, x, right);
		} else {
			stuff(r, b, room, x, right);
		}
		d.fill(x, 591, right, 592, LINE);
		d.text("필요한 재료", x, 613, 13, false, DIM);
		float ix = x, step = (right - x + 6) / 4;
		for (Mat m : Mat.values()) {
			if (r.needs.containsKey(m)) {
				need(art(m), m.ko, b.count(m), r.needs.get(m) * times, ix);
				ix += step;
			}
		}
		if (r.shards(l.stage) > 0) {
			need(Rift.id("textures/gui/shop/shard_s.png"), "파편", l.shards, r.shards(l.stage) * times, ix);
		}
		d.fill(x, 664, right, 665, LINE);
		long won = (long) r.won(l.stage) * times;
		d.text("제작비", x, 699, 14, false, DIM);
		d.text(won == 0 ? "없음" : Market.won(won), x + 48, 699, 16, true, ClientState.purse.money >= won ? TEXT : BAD);
		button(1218, 679, 66, 28, "back", "뒤로", 0, true, this::onClose);
		String no = !open ? r.unique != null ? "설계도 필요" : "단계 부족" : r.slot != null && l.bag.size() >= Loadout.BAG ? "가방이 가득" : r.good != null && ClientState.purse.count(r.good) + r.makes > r.good.most ? "더 못 지님" : room < 1 ? "재료 부족" : null;
		make(no == null, no == null ? times > 1 ? times + "번 제작" : "제작" : no, () -> {
			if (ClientPlayNetworking.canSend(Packets.Make.TYPE)) {
				ClientPlayNetworking.send(new Packets.Make(r.id, affix == null ? -1 : affix.ordinal(), times));
				times = 1;
				flash = 8;
			}
		});
	}

	private void make(boolean can, String label, Runnable act) {
		float w = Math.max(74, d.width(label, 14, true) + 22), x = 1208 - w, y = 679;
		boolean hover = can && over(x, y, w, 28);
		if (can) {
			for (int i = 3; i > 0; i--) {
				d.panel(x - i, y - i, w + i * 2, 28 + i * 2, 4 + i, 0, 0, (0x58 / i) << 24 | GOLD & 0xFFFFFF);
			}
		}
		d.panel(x, y, w, 28, 4, can ? hover ? 0xFFFFCC78 : 0xFFF6B858 : 0x80202A34, can ? hover ? 0xFFF8B04C : 0xFFE39A38 : 0x80202A34, can ? 0xFFFFD48C : 0x40889AA8);
		d.center(label, x + w / 2, y + 19, 14, true, can ? 0xFF2A1A08 : FAINT);
		if (can) {
			spot(x, y, w, 28, "make", act);
		}
	}

	private void gear(Recipe r, Loadout l, float x, float right) {
		Gear on = l.worn.get(r.slot);
		int now = Math.round(on == null ? r.slot.base : on.main());
		int lo = Math.round(new Gear(0, r.slot, r.arm, l.stage, r.grade, 0.5F, List.of(), r.unique, 0, false).main()), hi = Math.round(new Gear(0, r.slot, r.arm, l.stage, r.grade, 1, List.of(), r.unique, 0, false).main());
		d.text(r.slot.stat, x, 437, 13, false, DIM);
		float at = x + d.width(r.slot.stat, 13, false) + 8;
		String big = lo == hi ? "" + lo : lo + "~" + hi;
		d.text(big, at, 437, 30, true, TEXT);
		at += d.width(big, 30, true) + 10;
		int diff = Math.round((lo + hi) / 2F) - now;
		if (diff != 0 && (r.arm == l.stats(kr.rift.grow.Training.mine).gun || r.arm == l.stats(kr.rift.grow.Training.mine).edge) || diff != 0 && r.arm == null) {
			String t = (diff > 0 ? "+" : "−") + Math.abs(diff);
			float w = d.width(t, 14, true) + 12;
			d.panel(at, 417, w, 21, 3, diff > 0 ? 0x603C8A54 : 0x60903C38, diff > 0 ? 0x603C8A54 : 0x60903C38, 0);
			d.center(t, at + w / 2, 433, 14, true, diff > 0 ? GOOD : BAD);
		}
		d.right("꼭 붙일 옵션", right, 435, 12.5F, false, DIM);
		List<Affix> all = r.choices();
		float w = (right - x - 8) / 2;
		for (int i = 0; i < all.size(); i++) {
			Affix a = all.get(i);
			float bx = x + i % 2 * (w + 8), by = 447 + i / 2 * 25;
			boolean sel = a == affix, hover = over(bx, by, w, 21);
			d.panel(bx, by, w, 21, 3, sel ? 0x604A3A1C : hover ? 0x60344250 : 0x50202A34, sel ? 0x604A3A1C : hover ? 0x60344250 : 0x50202A34, sel ? GOLD : 0x50889AA8);
			d.text(a.ko, bx + 8, by + 15, 12.5F, sel, sel ? GOLD : TEXT);
			d.right((a.lo + a.hi + 1) / 2 + "~" + a.hi + a.unit, bx + w - 8, by + 15, 12.5F, false, sel ? TEXT : DIM);
			spot(bx, by, w, 21, "affix." + a.name(), () -> affix = a);
		}
		String title = r.unique != null ? "고유 효과" : "나머지 옵션", text = r.unique != null ? r.unique.text : r.grade.affixes() > 1 ? (r.grade.affixes() - 1) + "개는 무작위로 붙습니다. 품질은 절반 위에서만 나옵니다." : "고른 옵션 하나만 붙습니다. 품질은 절반 위에서만 나옵니다.";
		if (r.unique != null && !ClientState.bench.known.contains(r.unique)) {
			text += ". 이 장비를 주워 분해하면 설계도를 익힙니다.";
		}
		List<String> lines = wrap(text, right - x - 28, 12.5F);
		float h = 27 + lines.size() * 17, y = 584 - h;
		d.panel(x, y, right - x, h, 4, 0x70283442, 0x70202A36, 0x407890A0);
		d.fill(x, y + 2, x + 3, y + h - 2, r.unique != null ? 0xFF000000 | r.grade.color : Hud.MP);
		d.text(title, x + 14, y + 18, 13, true, TEXT);
		for (int i = 0; i < lines.size(); i++) {
			d.text(lines.get(i), x + 14, y + 35 + i * 17, 12.5F, false, DIM);
		}
	}

	private void stuff(Recipe r, Bench b, int room, float x, float right) {
		d.text("가진 수", x, 437, 13, false, DIM);
		int have = r.good != null ? ClientState.purse.count(r.good) : b.count(r.mat);
		d.text(String.valueOf(have), x + 50, 437, 30, true, TEXT);
		if (r.good != null) {
			d.text("/ " + r.good.most, x + 58 + d.width(String.valueOf(have), 30, true), 437, 14, false, DIM);
		}
		times = Math.clamp(times, 1, Math.max(1, room));
		float cx = right - 136;
		button(cx, 412, 30, 28, "less", "−", 0, times > 1, () -> times--);
		d.panel(cx + 30, 412, 38, 28, 0, 0xB0182028, 0xB0182028, EDGE);
		d.center(String.valueOf(times), cx + 49, 431, 14, true, TEXT);
		button(cx + 68, 412, 30, 28, "more", "+", 0, times < room, () -> times++);
		button(cx + 98, 412, 38, 28, "most", "최대", 0, times < room, () -> times = room);
		d.text("한 번에 " + r.makes + "개가 나옵니다.", x, 472, 13, false, TEXT);
		float y = 495;
		for (String s : wrap(r.good != null ? r.good.text : r.mat.text, right - x, 13)) {
			d.text(s, x, y, 13, false, DIM);
			y += 20;
		}
	}

	private void need(Identifier art, String name, int have, int need, float x) {
		d.image(art, x - 7, 621, 40, 22.2F, 0xFFFFFFFF);
		d.text(name, x + 31, 631, 11.5F, false, DIM);
		d.text(have + " / " + need, x + 31, 647, 13, true, have >= need ? GOOD : BAD);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		want -= (float) dy * ROW;
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s == null || !e.isLeftMouse()) {
			return super.mouseClicked(e, twice);
		}
		s.act().run();
		if (!s.name().equals("make")) {
			Sounds.own("tick");
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (minecraft.options.keyInventory.matches(e)) {
			onClose();
			return true;
		}
		return super.keyPressed(e);
	}
}
