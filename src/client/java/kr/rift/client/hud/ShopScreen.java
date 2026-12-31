package kr.rift.client.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.fx.Sounds;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;
import kr.rift.ride.Purse;
import kr.rift.ride.Ride;
import kr.rift.shop.Market;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 보급소 화면. 왼쪽에 갈래, 가운데에 진열대, 오른쪽에 고른 물건. */
public final class ShopScreen extends RiftScreen {
	private static final float CARD_W = 160, CARD_H = 163, STEP_X = 174, STEP_Y = 177, GRID_X = 363, GRID_Y = 186;
	private static final int PAGE = 9, SURE = 50, RIDE_COLOR = 0xF0A848;
	private static final Identifier HALO = Rift.id("textures/gui/gear/halo.png");

	private enum Aisle {
		WEAPON("무기"), ARMOR("조끼와 코어"), SUPPLY("소모품"), MATERIAL("재료"), RIDE("탈것"), SELL("내 장비 팔기");

		final String ko;

		Aisle(String ko) {
			this.ko = ko;
		}
	}

	/** 진열된 물건 하나. index 는 서버에 보낼 번호. */
	private record Item(String key, int index, String art, String name, int color, String grade, int price, boolean gone, Gear gear, Market.Good good, Ride ride) {
	}

	private static Aisle aisle = Aisle.WEAPON;
	private String selected = "", asking = "";
	private int page, count = 1, sure;
	private boolean many;

	public ShopScreen() {
		super(Component.translatable("key.rift.shop"));
	}

	private static List<Item> items(Aisle a) {
		Purse p = ClientState.purse;
		List<Item> out = new ArrayList<>();
		switch (a) {
			case WEAPON, ARMOR -> {
				int from = a == Aisle.WEAPON ? 0 : Market.SHELF;
				for (int i = from; i < Math.min(p.shelf.size(), from + Market.SHELF); i++) {
					out.add(gear("gear." + i, i, p.shelf.get(i), Market.price(p.shelf.get(i)), p.sold(i)));
				}
			}
			case SUPPLY, MATERIAL -> {
				for (Market.Good g : Market.Good.values()) {
					if (g.carried() == (a == Aisle.SUPPLY)) {
						out.add(new Item("good." + g.name(), g.ordinal(), "shop/" + g.name().toLowerCase(Locale.ROOT), g.ko, g.grade.color, null, g.price, false, null, g, null));
					}
				}
			}
			case RIDE -> {
				for (Ride r : Ride.values()) {
					out.add(new Item("ride." + r.id(), r.ordinal(), "shop/" + r.id(), r.ko, r == Ride.BIKE ? Grade.RARE.color : r == Ride.SEDAN ? Grade.EPIC.color : RIDE_COLOR, null, Market.price(r), p.rides.contains(r), null, null, r));
				}
			}
			case SELL -> ClientState.kit.bag.stream().filter(g -> !g.locked()).sorted(Comparator.comparingInt(Market::resale)).forEach(g -> out.add(gear("bag." + g.id(), g.id(), g, Market.resale(g), false)));
		}
		return out;
	}

	private static Item gear(String key, int index, Gear g, int price, boolean gone) {
		return new Item(key, index, "gear/" + g.slot().name().toLowerCase(Locale.ROOT), g.name(), g.grade().color, g.grade().ko, price, gone, g, null, null);
	}

	private static Identifier art(Item i) {
		return Rift.id("textures/gui/" + i.art + ".png");
	}

	@Override
	public void tick() {
		if (sure > 0 && --sure == 0) {
			asking = "";
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		List<Item> all = items(aisle);
		page = Math.clamp(page, 0, Math.max(0, (all.size() - 1) / PAGE));
		Item pick = all.stream().filter(i -> i.key.equals(selected)).findFirst().orElse(null);
		if (pick == null && !all.isEmpty()) {
			pick = all.get(Math.min(page * PAGE, all.size() - 1));
			select(pick);
		}
		header("상점", "");
		money();
		aisles();
		shelf(all, pick);
		inspect(pick);
	}

	/** 머리줄 아래 오른쪽: 가진 돈과 파편. */
	private void money() {
		String shards = String.format("%,d", ClientState.kit.shards), won = String.format("%,d", ClientState.purse.money);
		float x = RIGHT;
		x -= d.right("파편", x, 94, 14, false, DIM) + 6;
		x -= d.right(shards, x, 94, 14, true, TEXT) + 6;
		d.icon(Hud.icon("shard"), x - 18, 80, 18, 0xFFB8E4F0);
		x -= 40;
		x -= d.right("원", x, 94, 14, false, DIM) + 5;
		x -= d.right(won, x, 94, 14, true, TEXT) + 7;
		d.icon(Hud.icon("won"), x - 18, 80, 18, 0xFFDDE4E8);
	}

	private void aisles() {
		frame(X1, 323, "보급소", null);
		d.text("사고 싶은 물건을 고른다", X1 + 17, 157, 13, false, DIM);
		float y = 186;
		for (Aisle a : Aisle.values()) {
			if (a == Aisle.SELL) {
				d.fill(58, y + 6, 307, y + 7, LINE);
				y += 19;
			}
			boolean on = a == aisle, hover = over(58, y, 249, 41);
			if (on || hover) {
				d.fill(58, y, 307, y + 41, on ? 0x38B8C8D4 : 0x18B8C8D4);
			}
			if (on) {
				d.fill(58, y, 61.5F, y + 41, Hud.MP);
			}
			d.text(a.ko, 73, y + 26, 16, on, on ? TEXT : DIM);
			d.right(String.valueOf(items(a).stream().filter(i -> !i.gone).count()), 295, y + 26, 13, false, FAINT);
			spot(58, y, 249, 41, "aisle." + a.name(), () -> {
				aisle = a;
				page = 0;
				selected = asking = "";
			});
			y += 44.5F;
		}
		d.fill(58, 649, 307, 650, LINE);
		d.icon(Hud.icon("depot"), 60, 666, 34, 0xFFC3CBD1);
		d.text("균열대응 보급소", 106, 683, 15, true, TEXT);
		d.text(restock(), 106, 701, 13, false, DIM);
	}

	private String restock() {
		if (minecraft.level == null) {
			return "";
		}
		long left = Math.max(0, ClientState.purse.restock - minecraft.level.getGameTime());
		return left < 1200 ? "곧 새 장비가 들어온다" : "새 장비까지 " + (left + 1199) / 1200 + "분";
	}

	private void shelf(List<Item> all, Item pick) {
		boolean sell = aisle == Aisle.SELL;
		frame(X2, 888, aisle.ko, null);
		d.text(sell ? "잠근 장비와 끼고 있는 장비는 나오지 않는다" : aisle == Aisle.WEAPON || aisle == Aisle.ARMOR ? "종류마다 하나씩만 있다" : aisle == Aisle.RIDE ? "한 번 사면 언제든 부를 수 있다" : "언제나 살 수 있다", X2 + 17, 157, 13, false, DIM);
		if (all.isEmpty()) {
			d.center(sell ? "팔 수 있는 장비가 없다" : "물건을 들이는 중이다", (X2 + 888) / 2, 420, 14, false, DIM);
			return;
		}
		int pages = (all.size() + PAGE - 1) / PAGE;
		if (pages > 1) {
			button(843, 124, 28, 26, "next", "→", 0, page + 1 < pages, () -> page++);
			d.center(page + 1 + " / " + pages, 813, 142, 13, false, DIM);
			button(755, 124, 28, 26, "prev", "←", 0, page > 0, () -> page--);
		}
		for (int i = page * PAGE; i < Math.min(all.size(), (page + 1) * PAGE); i++) {
			int n = i - page * PAGE;
			card(all.get(i), GRID_X + n % 3 * STEP_X, GRID_Y + n / 3 * STEP_Y, all.get(i) == pick);
		}
	}

	private void card(Item i, float x, float y, boolean on) {
		int c = i.color;
		boolean hover = over(x, y, CARD_W, CARD_H);
		int edge = on ? GOLD : (hover ? 0xE0000000 : 0x90000000) | c;
		d.panel(x, y, CARD_W, CARD_H, 5, 0xE0182028, 0xE0182028, 0);
		d.panel(x, y, CARD_W, CARD_H, 5, (hover ? 0x48000000 : 0x34000000) | c, 0x18000000 | c, edge);
		grid(x + 1, y + 1, CARD_W - 2, 106, 14.4F, 0x10FFFFFF);
		d.image(HALO, x + 4, y - 4, CARD_W - 8, 118, 0x48000000 | c);
		d.image(art(i), x + 5, y + 13, 150, 83.3F, i.gone ? 0x70FFFFFF : 0xFFFFFFFF);
		d.fill(x + 1, y + 107, x + CARD_W - 1, y + 109.6F, 0xFF000000 | c);
		d.text(i.name, x + 11, y + 131, 14, true, i.gone ? DIM : TEXT);
		boolean poor = aisle != Aisle.SELL && !i.gone && ClientState.purse.money < i.price;
		String state = i.gone ? i.ride != null ? "보유 중" : "팔림" : Market.won(i.price);
		d.text(state, x + 11, y + 151, 14, false, i.gone ? FAINT : poor ? BAD : 0xFF000000 | c);
		if (i.good != null && i.good.carried()) {
			d.right(ClientState.purse.count(i.good) + "개 있음", x + CARD_W - 11, y + 151, 12, false, DIM);
		} else if (i.gear != null && !i.gone && aisle != Aisle.SELL && ClientState.kit.better(i.gear)) {
			d.right("▲", x + CARD_W - 11, y + 151, 12, true, GOOD);
		}
		if (on) {
			d.panel(x + 1, y + 1, CARD_W - 2, CARD_H - 2, 4, 0, 0, 0xA0F0A848);
			for (int sx = 0; sx < 2; sx++) {
				for (int sy = 0; sy < 2; sy++) {
					float ex = sx == 0 ? x - 5 : x + CARD_W + 5, ey = sy == 0 ? y - 5 : y + CARD_H + 5, dx = sx == 0 ? 12 : -12, dy = sy == 0 ? 12 : -12, t = 1.8F;
					d.fill(Math.min(ex, ex + dx), sy == 0 ? ey : ey - t, Math.max(ex, ex + dx), sy == 0 ? ey + t : ey, GOLD);
					d.fill(sx == 0 ? ex : ex - t, Math.min(ey, ey + dy), sx == 0 ? ex + t : ex, Math.max(ey, ey + dy), GOLD);
				}
			}
			d.panel(x + 9, y + 9, 38, 18, 3, GOLD, GOLD, 0);
			d.center("선택", x + 28, y + 22, 12, true, DARK);
		}
		spot(x, y, CARD_W, CARD_H, i.key, () -> select(i));
	}

	private void grid(float x, float y, float w, float h, float step, int color) {
		for (float a = step; a < w; a += step) {
			d.fill(x + a, y, x + a + 0.7F, y + h, color);
		}
		for (float a = step; a < h; a += step) {
			d.fill(x, y + a, x + w, y + a + 0.7F, color);
		}
	}

	private void inspect(Item i) {
		boolean sell = aisle == Aisle.SELL;
		frame(X3, RIGHT, sell ? "팔기" : "구매", null);
		float x = 928, right = 1285, mid = (x + right) / 2;
		if (i == null) {
			d.center("고른 물건이 없다", mid, 400, 14, false, DIM);
			return;
		}
		int c = 0xFF000000 | i.color;
		d.text(i.gear != null ? i.gear.level() + "단계 " + i.gear.slot().ko + (i.gear.unique() == null ? "" : " · 고유 효과 " + i.gear.unique().ko) : aisle.ko, x, 157, 13, false, DIM);
		grid(x, 178, right - x, 236, 25, 0x12B8C8D4);
		d.image(HALO, mid - 178, 176, 356, 240, 0x50000000 | i.color);
		d.image(art(i), mid - 170, 200, 340, 189, i.gone ? 0x90FFFFFF : 0xFFFFFFFF);
		d.text(i.name, x, 446, 18, true, TEXT);
		if (i.gear != null && i.gear.plus() > 0) {
			d.text("+" + i.gear.plus(), x + d.width(i.name, 18, true) + 8, 446, 18, true, c);
		}
		if (i.grade != null) {
			float w = d.width(i.grade, 13, true) + 14;
			d.panel(right - w, 430, w, 20, 3, c & 0x40FFFFFF, c & 0x40FFFFFF, c);
			d.center(i.grade, right - w / 2, 445, 13, true, c);
		}
		d.fill(x, 466, right, 467, LINE);
		if (i.gear != null) {
			gearRows(i.gear, x, right);
		} else if (i.ride != null) {
			many = false;
			Ride r = i.ride;
			row(0, "최고 속도", r.top / 2.4F, Math.round(r.top * 72) + " km/h", 0, x, right);
			row(1, "가속", r.accel / 0.055F, accel(r) + "초", 0, x, right);
			row(2, "들이받는 힘", r.ram / 170, String.valueOf(Math.round(r.ram)), 0, x, right);
			row(3, "자리", r.seats.length / 4F, r.seats.length + "명", 0, x, right);
		} else {
			float y = 492;
			for (String line : wrap(i.good.text, right - x, 14)) {
				d.text(line, x, y, 14, false, DIM);
				y += 21;
			}
			if (i.good.carried()) {
				d.text("쓰는 키", x, y + 8, 13, false, DIM);
				d.text(Keys.GOODS[i.index].getTranslatedKeyMessage().getString().toUpperCase(), x + 58, y + 8, 13, true, TEXT);
			}
		}
		d.fill(x, 569, right, 570, LINE);
		String have = i.good != null ? i.good.carried() ? "지닌 수 " + ClientState.purse.count(i.good) + " / " + i.good.most : "가진 파편 " + String.format("%,d", ClientState.kit.shards) : i.ride != null ? i.gone ? "이미 가지고 있다" : "사면 바로 부를 수 있다" : sell ? "분해하면 파편 " + i.gear.salvage() : i.gone ? "이번 물건은 팔렸다" : "남은 수 1";
		d.text(have, x, 594, 13, false, DIM);
		if (i.gear != null && !sell) {
			Loadout l = ClientState.kit;
			d.right("가방 " + l.bag.size() + " / " + Loadout.BAG, right, 594, 13, false, l.bag.size() >= Loadout.BAG ? BAD : DIM);
		}
		d.fill(x, 609, right, 610, LINE);
		if (sell) {
			sellButtons(i, x, right);
		} else {
			buyButtons(i, x, right);
		}
	}

	/** 0 에서 72km/h 까지 걸리는 시간. */
	private static String accel(Ride r) {
		float v = 0;
		int t = 0;
		while (v < 1 && t < 400) {
			v = r.push(v, 1, false, false);
			t++;
		}
		return String.format("%.1f", t / 20F);
	}

	private void gearRows(Gear g, float x, float right) {
		many = g.lines().size() > 3;
		Gear on = ClientState.kit.worn.get(g.slot());
		int now = Math.round(on == null ? g.slot().base : on.main()), main = Math.round(g.main());
		float most = g.slot().base * Gear.growth(Math.max(g.level(), on == null ? 1 : on.level())) * Grade.LEGEND.power * 1.06F;
		row(0, g.slot().stat, main / most, String.valueOf(main), main - now, x, right);
		int n = 1;
		for (Gear.Line l : g.lines()) {
			int other = on == null ? 0 : on.lines().stream().filter(o -> o.affix() == l.affix()).mapToInt(Gear.Line::value).findFirst().orElse(0);
			row(n++, l.affix().ko, 0.2F + 0.8F * (l.value() - l.affix().lo) / (l.affix().hi - l.affix().lo), l.value() + l.affix().unit, l.value() - other, x, right);
		}
		if (g.lines().isEmpty()) {
			d.text("붙은 옵션이 없다", x, 514, 13, false, FAINT);
		}
	}

	/** 막대 하나. diff 는 지금 낀 것과의 차이(0 이면 안 적는다). */
	private void row(int n, String name, float share, String value, int diff, float x, float right) {
		// 전설은 옵션이 넷이라 줄이 다섯이다
		float y = 490 + n * (many ? 17 : 20);
		d.text(name, x, y, 13, false, DIM);
		float bx = x + 106, bw = 142;
		d.fill(bx, y - 6.5F, bx + bw, y - 3, 0x40A8B4BE);
		d.fill(bx, y - 6.5F, bx + bw * Math.clamp(share, 0, 1), y - 3, 0xFFD8DEE2);
		float w = diff == 0 ? 0 : d.right((diff > 0 ? "(+" : "(−") + Math.abs(diff) + ")", right, y, 13, false, diff > 0 ? GOOD : BAD) + 5;
		d.right(value, right - w, y, 13, true, TEXT);
	}

	private void total(String name, long won, boolean can, float right) {
		float w = d.right(Market.won(won), right, 644, 18, true, can ? TEXT : BAD);
		d.right(name, right - w - 8, 644, 14, false, DIM);
	}

	private void buyButtons(Item i, float x, float right) {
		Purse p = ClientState.purse;
		boolean stack = i.good != null, full = i.gear != null && ClientState.kit.bag.size() >= Loadout.BAG;
		int room = stack ? p.room(i.good) : 1;
		count = stack ? Math.clamp(count, 1, Math.max(1, room)) : 1;
		long price = (long) i.price * count;
		boolean rich = p.money >= price, can = !i.gone && rich && !full && (!stack || count <= room);
		if (stack) {
			button(x, 623, 28, 28, "less", "−", 0, count > 1, () -> count--);
			d.panel(x + 28, 623, 41, 28, 0, 0xB0182028, 0xB0182028, EDGE);
			d.center(String.valueOf(count), x + 48.5F, 642, 14, true, TEXT);
			button(x + 69, 623, 28, 28, "more", "+", 0, count < room, () -> count++);
		} else {
			d.text("1개", x, 643, 14, false, DIM);
		}
		total("합계", price, rich || i.gone, right);
		d.fill(x, 665, right, 666, LINE);
		String no = full ? "가방이 가득 찼다" : stack && i.good.carried() && p.count(i.good) >= i.good.most ? "더 지닐 수 없다" : !rich ? "돈이 모자라다" : null;
		if (i.ride != null) {
			if (i.gone) {
				button(x, 679, right - x, 28, "call", "부르기", 1, true, () -> {
					if (ClientPlayNetworking.canSend(Packets.Call.TYPE)) {
						ClientPlayNetworking.send(new Packets.Call(i.index));
					}
					onClose();
				});
			} else {
				button(x, 679, right - x, 28, "buy", no != null ? no : "구매", 1, can, () -> send(Shop.RIDE, i.index, 1, "buy"));
			}
			return;
		}
		if (stack) {
			button(x, 679, 172, 28, "max", "살 수 있는 만큼", 0, room > 1 && count < room, () -> count = room);
			button(x + 184, 679, 173, 28, "buy", no != null ? no : "구매", 1, can, () -> send(Shop.GOOD, i.index, count, "buy"));
		} else {
			button(x, 679, 172, 28, "wear", "사서 바로 끼기", 0, can, () -> send(Shop.BUY_WEAR, i.index, 1, "equip"));
			button(x + 184, 679, 173, 28, "buy", i.gone ? "팔림" : no != null ? no : "구매", 1, can, () -> send(Shop.BUY, i.index, 1, "buy"));
		}
	}

	private void sellButtons(Item i, float x, float right) {
		d.text("1개", x, 643, 14, false, DIM);
		total("받는 돈", i.price, true, right);
		d.fill(x, 665, right, 666, LINE);
		// 희귀부터는 한 번 더 물어 실수를 막는다
		boolean dear = i.gear.grade().ordinal() >= Grade.RARE.ordinal(), ask = asking.equals(i.key), melt = asking.equals("melt" + i.key);
		button(x, 679, 172, 28, "melt", melt ? "한 번 더 누르면 분해" : "분해 · 파편 " + i.gear.salvage(), 2, true, () -> confirm("melt" + i.key, dear, () -> {
			if (ClientPlayNetworking.canSend(Packets.GearAct.TYPE)) {
				ClientPlayNetworking.send(new Packets.GearAct(Armory.SALVAGE, i.index));
				Sounds.own("shatter");
			}
		}));
		button(x + 184, 679, 173, 28, "sell", ask ? "한 번 더 누르면 팔림" : "팔기", 1, true, () -> confirm(i.key, dear, () -> send(Shop.SELL, i.index, 1, "sell")));
	}

	private void confirm(String what, boolean ask, Runnable act) {
		if (!ask || asking.equals(what)) {
			asking = "";
			act.run();
		} else {
			asking = what;
			sure = SURE;
		}
	}

	private void select(Item i) {
		if (!i.key.equals(selected)) {
			count = 1;
		}
		selected = i.key;
		asking = "";
	}

	private static void send(int op, int id, int count, String sound) {
		if (ClientPlayNetworking.canSend(Packets.Deal.TYPE)) {
			ClientPlayNetworking.send(new Packets.Deal(op, id, count));
			Sounds.own(sound);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s == null || !e.isLeftMouse()) {
			return super.mouseClicked(e, twice);
		}
		s.act().run();
		if (!List.of("buy", "wear", "sell", "melt", "call").contains(s.name())) {
			Sounds.own("tick");
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		page -= (int) Math.signum(dy);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (Keys.SHOP.matches(e)) {
			onClose();
			return true;
		}
		return super.keyPressed(e);
	}
}
