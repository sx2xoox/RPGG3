package kr.rift.client.hud;

import java.util.Comparator;
import java.util.List;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.gear.Affix;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;
import kr.rift.home.Den;
import kr.rift.home.Home;
import kr.rift.net.Packets;
import kr.rift.world.Flats;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 집 진열대 앞에서 여는 화면. 왼쪽은 벽에 건 장비, 가운데 위는 보관함, 아래는 가방, 오른쪽은 고른 장비. */
public final class HomeScreen extends RiftScreen {
	private static final float CELL = 44, STEP = 51.4F, GX = 363;
	private static final int COLUMNS = 10, ROWS = 4;
	private static final Identifier FADE = Rift.id("textures/gui/gear/fade.png"), HALO = Rift.id("textures/gui/gear/halo.png");
	private static final String[] DOORS = {"아무도", "파티", "모두"};
	private static final Comparator<Gear> ORDER = Comparator.<Gear>comparingInt(g -> -g.grade().ordinal()).thenComparingDouble(g -> -g.score());

	private int selected = -1, rowChest, rowBag;

	public HomeScreen() {
		super(Component.literal("집"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		Den den = ClientState.den;
		Loadout l = ClientState.kit;
		header("집", String.format("%,d원", ClientState.purse.money));
		Gear pick = find(den, l);
		rack(den, pick);
		d.panel(X2, TOP, 888 - X2, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		rowChest = grid("보관함", den.chest, den.size, 137, rowChest, "chest.", pick);
		d.fill(GX, 404, 871, 405, LINE);
		rowBag = grid("가방", l.bag, Loadout.BAG, 432, rowBag, "bag.", pick);
		inspect(den, l, pick);
	}

	private Gear find(Den den, Loadout l) {
		return java.util.stream.Stream.of(den.chest, den.shown.values(), l.bag).flatMap(java.util.Collection::stream).filter(g -> g.id() == selected).findFirst().orElse(null);
	}

	/** 벽에 건 장비 여섯 칸. 비어 있으면 어떤 자리인지만 옅게 보인다. */
	private void rack(Den den, Gear pick) {
		frame(X1, 323, "진열대", den.shown.size() + " / 6");
		d.text(den.flat < 0 ? "" : Flats.all().get(den.flat).name(), X1 + 17, 157, 13, false, DIM);
		float x = 58, y = 185, w = 249, h = 80;
		for (Slot s : Slot.values()) {
			Gear g = den.shown.get(s);
			int color = g == null ? 0x7C8790 : g.grade().color;
			boolean on = g != null && pick == g, hover = g != null && over(x, y, w, h);
			d.panel(x, y, w, h, 4, 0x90202A34, 0x90182028, on ? 0xFF000000 | color : (hover ? 0xB0000000 : 0x60000000) | color);
			if (g != null) {
				d.image(FADE, x + 1, y + 1, w - 2, h - 2, (hover || on ? 0x70000000 : 0x50000000) | color);
				d.fill(x, y + 1, x + 3.5F, y + h - 1, 0xFF000000 | color);
				d.image(HALO, x + 125, y - 6, 124, h + 12, 0x38000000 | color);
				spot(x, y, w, h, "shown." + s.name(), () -> select(g));
			}
			d.image(GearScreen.art(s, false), x + 124, y + 7, 119, 66, g == null ? 0x38FFFFFF : 0xFFFFFFFF);
			d.text(g == null ? "빈자리" : g.name(), x + 14, y + 26, 15, true, g == null ? FAINT : TEXT);
			d.text(s.ko, x + 14, y + 45, 12, false, g == null ? FAINT : DIM);
			if (g != null) {
				d.text(g.grade().ko + (g.plus() > 0 ? " +" + g.plus() : ""), x + 14, y + 65, 13, true, 0xFF000000 | color);
			}
			y += 88.4F;
		}
	}

	private int grid(String title, List<Gear> gears, int size, float y, int row, String prefix, Gear pick) {
		d.text(title, GX, y, 18, true, TEXT);
		d.text(gears.size() + " / " + size, GX + 10 + d.width(title, 18, true), y, 16, false, gears.size() >= size ? GOLD : DIM);
		List<Gear> list = gears.stream().sorted(ORDER).toList();
		int rows = (size + COLUMNS - 1) / COLUMNS, most = Math.max(0, rows - ROWS);
		row = Math.clamp(row, 0, most);
		float top = y + 20;
		for (int i = 0; i < ROWS * COLUMNS; i++) {
			int n = row * COLUMNS + i;
			float cx = GX + i % COLUMNS * STEP, cy = top + i / COLUMNS * STEP;
			if (n >= size) {
				continue;
			}
			if (n >= list.size()) {
				d.panel(cx, cy, CELL, CELL, 4, 0x40101820, 0x40101820, 0x30889AA8);
				continue;
			}
			Gear g = list.get(n);
			int c = g.grade().color;
			boolean hover = over(cx, cy, CELL, CELL), on = g == pick;
			d.panel(cx, cy, CELL, CELL, 4, 0x38000000 | c, (hover ? 0x80000000 : 0x60000000) | c, on ? 0xFFFFFFFF : (hover ? 0xD0000000 : 0x70000000) | c);
			d.image(GearScreen.art(g.slot(), true), cx + 3, cy + 1, 38, 38, 0xFFFFFFFF);
			d.fill(cx + 4, cy + CELL - 4, cx + CELL - 4, cy + CELL - 2, 0xFF000000 | c);
			if (g.plus() > 0) {
				d.right("+" + g.plus(), cx + CELL - 4, cy + CELL - 7, 10, true, TEXT);
			}
			if (g.locked()) {
				d.icon(Hud.icon("lock"), cx + CELL - 14, cy + 3, 11, DIM);
			}
			spot(cx, cy, CELL, CELL, prefix + g.id(), () -> select(g));
		}
		if (gears.isEmpty()) {
			d.center(prefix.equals("chest.") ? "가방의 장비를 두 번 누르면 여기로 옮겨진다" : "가방이 비어 있다", (X2 + 888) / 2, top + 2 * STEP, 14, false, DIM);
		}
		if (most > 0) {
			// 얼마나 내려왔는지 보이는 막대
			float h = ROWS * STEP - 7, part = h * ROWS / rows;
			d.fill(879, top, 881, top + h, 0x30889AA8);
			d.fill(879, top + (h - part) * row / most, 881, top + (h - part) * row / most + part, 0xB0C9D3D9);
		}
		return row;
	}

	private void inspect(Den den, Loadout l, Gear g) {
		d.panel(X3, TOP, RIGHT - X3, 372, 6, PANEL_TOP, PANEL_LOW, EDGE);
		float x = 928, right = 1285, mid = (x + right) / 2;
		if (g == null) {
			d.text("고른 장비", x, 137, 18, true, TEXT);
			d.fill(x, 151, right, 152, LINE);
			d.center("장비를 고르면 여기에 나온다", mid, 300, 14, false, DIM);
		} else {
			int c = 0xFF000000 | g.grade().color;
			d.text(g.name() + (g.plus() > 0 ? " +" + g.plus() : ""), x, 137, 18, true, c);
			d.fill(x, 151, right, 152, LINE);
			d.text(g.grade().ko + " " + g.slot().ko + " · " + g.level() + "단계", x, 173, 13, false, DIM);
			d.image(HALO, mid - 120, 172, 240, 136, 0x48000000 | g.grade().color);
			d.image(GearScreen.art(g.slot(), false), mid - 97, 184, 194, 108, 0xFFFFFFFF);
			d.text(g.slot().stat, x, 322, 15, false, DIM);
			d.text(String.valueOf(Math.round(g.main())), x + d.width(g.slot().stat, 15, false) + 9, 323, 22, true, TEXT);
			float y = 346;
			for (Gear.Line line : g.lines()) {
				Affix a = line.affix();
				d.text(a.ko, x, y, 13, false, DIM);
				d.right(line.value() + a.unit, right, y, 13, true, TEXT);
				y += 19;
			}
			if (g.unique() != null && y < 425) {
				d.text(g.unique().ko, x, y, 13, true, Hud.MP);
			}
			boolean chest = den.chest.contains(g), shown = den.shown.containsValue(g);
			button(x, 437, 174, 29, "move", shown ? "진열대에서 내리기" : chest ? "가방에 넣기" : "보관함에 넣기", 1, true, () -> move(den, g));
			button(x + 183, 437, 174, 29, "show", "진열대에 걸기", 0, !shown, () -> send(Home.SHOW, g.id(), "equip"));
		}
		room(den, x, right);
	}

	/** 집 설정: 문, 보관함 늘리기. */
	private void room(Den den, float x, float right) {
		float top = 492;
		d.panel(X3, top, RIGHT - X3, BOTTOM - top, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text("집 관리", x, top + 31, 18, true, TEXT);
		d.fill(x, top + 45, right, top + 46, LINE);
		d.text("들어올 수 있는 사람", x, top + 72, 14, false, DIM);
		for (int i = 0; i < DOORS.length; i++) {
			int n = i;
			float bx = x + i * 121;
			boolean on = den.door == i;
			d.panel(bx, top + 84, 115, 30, 3, on ? 0xD01E4A55 : over(bx, top + 84, 115, 30) ? 0xD0344250 : 0xB0202A34, on ? 0xD01E4A55 : 0xB0202A34, on ? Hud.MP : EDGE);
			d.center(DOORS[i], bx + 57.5F, top + 104, 13, true, on ? TEXT : DIM);
			spot(bx, top + 84, 115, 30, "door." + i, () -> send(Home.DOOR, n, "tick"));
		}
		long price = den.price();
		d.text("보관함", x, top + 146, 14, false, DIM);
		d.right(price < 0 ? den.size + "칸" : den.size + "칸 → " + (den.size + Den.STEP) + "칸", right, top + 146, 14, true, TEXT);
		button(x, top + 158, right - x, 30, "grow", price < 0 ? "더 늘릴 수 없습니다" : String.format("늘리기 · %,d원", price), 3, price >= 0 && ClientState.purse.money >= price, () -> send(Home.GROW, 0, "equip"));
		d.text(den.wake ? "쓰러지면 집에서 일어납니다" : "침대에서 쉬면 체력이 차고, 일어날 곳을 집으로 바꿉니다", x, top + 212, 12, false, DIM);
	}

	private void move(Den den, Gear g) {
		if (den.shown.containsValue(g)) {
			send(Home.HIDE, g.slot().ordinal(), "equip");
		} else {
			send(den.chest.contains(g) ? Home.TAKE : Home.STORE, g.id(), "equip");
		}
	}

	private void select(Gear g) {
		selected = g.id();
		Sounds.own("tick");
	}

	static void send(int op, int id, String sound) {
		if (ClientPlayNetworking.canSend(Packets.HomeAct.TYPE)) {
			ClientPlayNetworking.send(new Packets.HomeAct(op, id));
			Sounds.own(sound);
		}
	}

	/** 누르면 고르고, 두 번 누르거나 오른쪽 단추를 누르면 반대쪽으로 옮긴다. */
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s == null) {
			return super.mouseClicked(e, twice);
		}
		boolean gear = s.name().startsWith("chest.") || s.name().startsWith("bag.") || s.name().startsWith("shown.");
		int before = selected;
		if (e.isLeftMouse() || gear) {
			s.act().run();
		}
		if (gear && (e.isRightMouse() || twice && before == selected)) {
			Gear g = find(ClientState.den, ClientState.kit);
			if (g != null) {
				move(ClientState.den, g);
			}
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		if (my < 404) {
			rowChest -= (int) Math.signum(dy);
		} else {
			rowBag -= (int) Math.signum(dy);
		}
		return true;
	}
}
