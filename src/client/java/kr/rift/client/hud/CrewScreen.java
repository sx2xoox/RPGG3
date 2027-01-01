package kr.rift.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;
import kr.rift.ride.Purse;
import kr.rift.shop.Market;
import kr.rift.social.Bazaar;
import kr.rift.social.Crew;
import kr.rift.social.Crews;
import kr.rift.social.Side;
import kr.rift.social.Trades;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 파티와 거래. 왼쪽에 파티원(거래 중에 물건을 고를 때는 내 가방), 오른쪽에 고른 갈래. */
public final class CrewScreen extends RiftScreen {
	public enum Tab {
		TRADE("파티와 거래"), PEOPLE("명단"), LOG("거래 기록"), BAZAAR("장터");

		final String ko;

		Tab(String ko) {
			this.ko = ko;
		}
	}

	private static final UUID NOBODY = new UUID(0, 0);
	private static final int SURE = 50;
	static final String[] WEAPON = {"소총", "검", "드론", "건틀릿", "방패"};
	static final int[] ROLE = {0xFFE8716A, 0xFFE8716A, 0xFF58C7D8, 0xFFB48CF0, 0xFF6FA8F0};
	private static final Identifier HALO = Rift.id("textures/gui/gear/halo.png");
	private Tab tab;
	/** 물건을 고르는 중인가, 돈을 적는 중인가(-1 이면 아니고, 아니면 지금까지 적은 값). */
	private boolean picking;
	private long typing = -1;
	private int scroll, sure;
	private String asking = "";
	/** 장터에서 고른 것. 음수면 내 가방에서 내걸 장비다. */
	private int stall;
	private boolean selling;
	private long price;

	public CrewScreen(Tab tab) {
		super(Component.translatable("key.rift.party"));
		this.tab = tab;
		if (tab == Tab.BAZAAR) {
			send(new Packets.Stand(Bazaar.LOOK, 0, 0));
		}
	}

	private static void send(CustomPacketPayload p) {
		if (ClientPlayNetworking.canSend(p.type())) {
			ClientPlayNetworking.send(p);
		}
	}

	private static void social(int op, UUID who) {
		send(new Packets.Social(op, who));
		Sounds.own("tick");
	}

	private static void offer(int op, int id, long n) {
		send(new Packets.Offer(op, id, n));
		Sounds.own("tick");
	}

	@Override
	public void tick() {
		if (sure > 0 && --sure == 0) {
			asking = "";
		}
		if (!ClientState.table.open()) {
			picking = false;
			typing = tab == Tab.TRADE ? -1 : typing;
		}
	}

	@Override
	public void removed() {
		if (ClientState.table.open()) {
			send(new Packets.Offer(Trades.CANCEL, 0, 0));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		tabs();
		if (picking) {
			bag("내 가방", "거래에 올릴 물건을 고릅니다", true);
		} else if (tab == Tab.BAZAAR) {
			bag("내 가방", "장터에 내걸 장비를 고릅니다", false);
		} else {
			party();
		}
		switch (tab) {
			case TRADE -> trade();
			case PEOPLE -> people();
			case LOG -> log();
			case BAZAAR -> bazaar();
		}
	}

	private void tabs() {
		float x = X1 + d.width("RIFT", 22, true) + 14;
		d.text("RIFT", X1, 54, 22, true, TEXT);
		d.fill(x, 39, x + 1, 56, LINE);
		d.fill(X1, 70, RIGHT, 71, LINE);
		x += 15;
		for (Tab t : Tab.values()) {
			float w = d.width(t.ko, 18, true);
			boolean on = t == tab;
			d.text(t.ko, x, 54, 18, true, on ? TEXT : over(x - 8, 34, w + 16, 34) ? DIM : FAINT);
			if (on) {
				d.fill(x - 2, 69, x + w + 2, 71.5F, Hud.MP);
			}
			spot(x - 8, 34, w + 16, 34, "tab." + t.name(), () -> {
				tab = t;
				scroll = 0;
				picking = false;
				typing = -1;
				if (t == Tab.BAZAAR) {
					send(new Packets.Stand(Bazaar.LOOK, 0, 0));
				}
				Sounds.own("tick");
			});
			x += w + 26;
		}
		float w = d.right(java.time.LocalTime.now().format(CLOCK), RIGHT, 53, 14, true, TEXT);
		d.right(Market.won(ClientState.purse.money), RIGHT - w - 18, 53, 14, false, DIM);
	}

	private void face(UUID id, float x, float y, float size, int color) {
		PlayerInfo i = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
		d.panel(x, y, size, size, 4, 0xFF1B2731, 0xFF1B2731, 0x607890A0);
		Identifier skin = (i != null ? i.getSkin() : net.minecraft.client.resources.DefaultPlayerSkin.get(id)).body().texturePath();
		float in = 4, s = size - 8;
		d.part(skin, x + in, y + in, s, s, 8 / 64F, 8 / 64F, 16 / 64F, 16 / 64F);
		d.part(skin, x + in, y + in, s, s, 40 / 64F, 8 / 64F, 48 / 64F, 16 / 64F);
		if (color != 0) {
			d.fill(x + in, y + in, x + in + s, y + in + s, color);
		}
	}

	private void party() {
		List<Packets.Mate> mates = ClientState.crew;
		frame(X1, 323, "파티", mates.isEmpty() ? "없음" : mates.size() + " / " + Crew.MOST);
		d.text(mates.isEmpty() ? "함께 다닐 사람을 초대합니다" : "함께 싸우면 전리품은 각자 받습니다", X1 + 17, 157, 13, false, DIM);
		UUID me = minecraft.player.getUUID();
		boolean lead = mates.stream().anyMatch(m -> m.leader() && m.id().equals(me));
		float x = 58, y = 185, w = 249, h = 73;
		for (Packets.Mate m : mates) {
			boolean mine = m.id().equals(me), hover = over(x, y, w, h);
			d.panel(x, y, w, h, 5, 0x98202C36, 0x98182029, hover ? 0xA07890A0 : 0x607890A0);
			face(m.id(), x + 10, y + 10, 53, m.online() ? 0 : 0x90141C24);
			d.text(Alerts.clip(d, m.name(), 15, 118), x + 74, y + 23, 15, true, m.online() ? TEXT : DIM);
			float nw = Math.min(118, d.width(m.name(), 15, true));
			d.text("침식 " + m.stage(), x + 80 + nw, y + 23, 12, false, DIM);
			String tag = m.online() ? WEAPON[m.weapon()] : "끊김";
			int c = m.online() ? ROLE[m.weapon()] : 0xFF7C8790;
			float tw = d.width(tag, 12, true) + 12;
			d.panel(x + 74, y + 30, tw, 18, 3, c & 0x30FFFFFF, c & 0x30FFFFFF, c);
			d.center(tag, x + 74 + tw / 2, y + 43, 12, true, c);
			if (m.leader()) {
				d.right("파티장", x + w - 10, y + 43, 12, false, GOOD);
			}
			d.icon(Hud.icon("dot"), x + w - 21, y + 11, 14, m.online() ? GOOD : 0xFF5C6770);
			d.text("HP", x + 74, y + 62, 12, false, DIM);
			d.fill(x + 95, y + 56, x + w - 10, y + 60, 0xFF2A3640);
			d.fill(x + 95, y + 56, x + 95 + (w - 105) * Math.clamp(m.hp() / (float) m.max(), 0, 1), y + 60, 0xFF58C7D8);
			if (hover && lead && !mine) {
				String ask = "kick." + m.id();
				boolean on = asking.equals(ask);
				button(x + w - 66, y + 27, 58, 22, ask, on ? "확인" : "내보내기", 2, true, () -> confirm(ask, () -> social(Crews.KICK, m.id())));
			} else if (hover && !mine && m.online() && tab != Tab.PEOPLE && !ClientState.table.open()) {
				button(x + w - 66, y + 27, 58, 22, "ask." + m.id(), "거래", 0, true, () -> social(Crews.TRADE, m.id()));
			}
			y += 81.6F;
		}
		if (mates.size() < Crew.MOST) {
			dashed(x, 674, w, 33, over(x, 674, w, 33));
			d.center("+ 친구 초대", x + w / 2, 695, 14, true, TEXT);
			spot(x, 674, w, 33, "invite", () -> {
				tab = Tab.PEOPLE;
				Sounds.own("tick");
			});
		}
		if (!mates.isEmpty()) {
			boolean on = asking.equals("leave");
			button(x, 634, w, 30, "leave", on ? "한 번 더 누르면 나갑니다" : "파티 나가기", on ? 2 : 0, true, () -> confirm("leave", () -> social(Crews.LEAVE, NOBODY)));
		}
	}

	private void dashed(float x, float y, float w, float h, boolean hover) {
		int c = hover ? 0xC0B8C8D4 : 0x70B8C8D4;
		for (float a = 0; a < w; a += 7) {
			d.fill(x + a, y, x + Math.min(w, a + 4), y + 1, c);
			d.fill(x + a, y + h, x + Math.min(w, a + 4), y + h + 1, c);
		}
		for (float a = 0; a < h; a += 7) {
			d.fill(x, y + a, x + 1, y + Math.min(h, a + 4), c);
			d.fill(x + w, y + a, x + w + 1, y + Math.min(h, a + 4), c);
		}
	}

	private void confirm(String what, Runnable act) {
		if (asking.equals(what)) {
			asking = "";
			act.run();
		} else {
			asking = what;
			sure = SURE;
			Sounds.own("tick");
		}
	}

	/** 왼쪽 가방 목록. goods 면 소모품과 파편도 올릴 수 있다. */
	private void bag(String title, String note, boolean goods) {
		Loadout l = ClientState.kit;
		frame(X1, 323, title, l.bag.size() + " / " + Loadout.BAG);
		d.text(note, X1 + 17, 157, 13, false, DIM);
		float y = 181;
		if (goods) {
			Packets.Half m = ClientState.table.mine();
			for (Market.Good g : Market.Good.values()) {
				int have = g.carried() ? ClientState.purse.count(g) : g == Market.Good.SHARD_S ? l.shards : 0, up = g.carried() ? count(m, g) : m.shards(), step = g.carried() ? 1 : 10;
				if (have > 0) {
					plate(58, y, 249, 42, 0xFF000000 | g.grade.color, false, "shop/" + (g.carried() ? g.name().toLowerCase(Locale.ROOT) : "shard_m"));
					d.text(g.carried() ? g.ko : "파편", 126, y + 18, 13, true, TEXT);
					d.text(up + " / " + have, 126, y + 34, 12, false, up > 0 ? 0xFF58C7D8 : DIM);
					int op = g.carried() ? Trades.GOOD : Trades.SHARDS, id = g.ordinal();
					button(247, y + 9, 24, 24, "less." + g.name(), "−", 0, up > 0, () -> offer(op, id, Math.max(0, up - step * many())));
					button(276, y + 9, 24, 24, "more." + g.name(), "+", 0, up < have && (up > 0 || used(m) < Side.SLOTS), () -> offer(op, id, Math.min(have, up + step * many())));
					y += 46;
				}
			}
		}
		List<Gear> all = l.bag.stream().filter(g -> !g.locked()).sorted(Comparator.comparingDouble((Gear g) -> -g.score())).toList();
		int room = (int) ((664 - y) / 46);
		scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - room));
		for (Gear g : all.subList(scroll, Math.min(all.size(), scroll + room))) {
			boolean on = goods ? ClientState.table.mine().gear().stream().anyMatch(o -> o.id() == g.id()) : selling && stall == g.id();
			plate(58, y, 249, 42, 0xFF000000 | g.grade().color, on, "gear/" + g.slot().name().toLowerCase(Locale.ROOT));
			d.text(Alerts.clip(d, g.name(), 13, 150), 126, y + 18, 13, true, TEXT);
			d.text(g.level() + "단계 " + g.grade().ko + (g.plus() > 0 ? " +" + g.plus() : ""), 126, y + 34, 12, false, 0xFF000000 | g.grade().color);
			d.right(String.valueOf(Math.round(g.main())), 298, y + 34, 12, true, DIM);
			spot(58, y, 249, 42, "pick." + g.id(), () -> {
				if (goods) {
					offer(Trades.GEAR, g.id(), 0);
				} else {
					selling = true;
					stall = g.id();
					price = Market.price(g) / 2;
					typing = -1;
					Sounds.own("tick");
				}
			});
			y += 46;
		}
		if (all.isEmpty()) {
			d.center("내놓을 수 있는 장비가 없습니다", 182, 420, 13, false, DIM);
		}
		if (all.size() > room) {
			d.right(scroll + 1 + "−" + Math.min(all.size(), scroll + room) + " / " + all.size() + " · 휠로 넘기기", 306, 660, 12, false, FAINT);
		}
		if (goods) {
			button(58, 674, 249, 33, "picked", "다 골랐습니다", 0, true, () -> {
				picking = false;
				Sounds.own("tick");
			});
		} else {
			d.text("잠근 장비와 끼고 있는 장비는 나오지 않습니다", 58, 697, 12, false, FAINT);
		}
	}

	private static int many() {
		return net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1;
	}

	private void plate(float x, float y, float w, float h, int c, boolean on, String art) {
		boolean hover = over(x, y, w, h);
		d.panel(x, y, w, h, 4, (hover ? 0x40FFFFFF : 0x28FFFFFF) & c, 0x18FFFFFF & c, on ? 0xFF4CD8F0 : (hover ? 0xB0FFFFFF : 0x60FFFFFF) & c);
		d.image(Rift.id("textures/gui/" + art + ".png"), x + 3, y + 4, 61, 34, 0xFFFFFFFF);
	}

	private static int count(Packets.Half h, Market.Good g) {
		return h.goods().stream().filter(n -> n / 100 == g.ordinal()).mapToInt(n -> n % 100).findFirst().orElse(0);
	}

	private static int used(Packets.Half h) {
		return h.gear().size() + h.goods().size() + (h.shards() > 0 ? 1 : 0);
	}

	private void trade() {
		Packets.Table t = ClientState.table;
		frame(X2, RIGHT, "거래", null);
		if (!t.open()) {
			d.text("마주 보고 물건을 바꿉니다", X2 + 17, 157, 13, false, DIM);
			d.center("거래 중이 아닙니다", (X2 + RIGHT) / 2, 380, 18, true, DIM);
			d.center("가까이 있는 사람에게 명단이나 파티 칸에서 거래를 청할 수 있습니다", (X2 + RIGHT) / 2, 408, 14, false, DIM);
			button((X2 + RIGHT) / 2 - 90, 430, 180, 34, "people", "명단 열기", 0, true, () -> {
				tab = Tab.PEOPLE;
				Sounds.own("tick");
			});
			return;
		}
		d.text(t.his().name() + " 님과 거래하는 중", X2 + 17, 157, 13, false, DIM);
		d.fill(823, 201, 824, 591, LINE);
		half(t.mine(), 363, true);
		half(t.his(), 842, false);
		d.fill(363, 608, 1284, 609, LINE);
		boolean both = t.mine().locked() && t.his().locked(), sent = t.mine().sure();
		float x = 733, y = 627;
		d.panel(x, y, 182, 35, 5, both && !sent ? over(x, y, 182, 35) ? 0xFF7FE0EE : 0xFF58C7D8 : 0x80334754, both && !sent ? 0xFF4FBCD0 : 0x80334754, both && !sent ? 0xFF8CE8F8 : 0x607890A0);
		String label = sent ? "상대를 기다리는 중" : "거래 확정";
		float lw = d.width(label, 16, true);
		d.icon(Hud.icon("lock"), x + 91 - lw / 2 - 20, y + 9, 15, both && !sent ? DARK : FAINT);
		d.text(label, x + 91 - lw / 2 + 2, y + 23, 16, true, both && !sent ? DARK : DIM);
		if (both && !sent) {
			spot(x, y, 182, 35, "sure", () -> offer(Trades.SURE, 0, 0));
		}
		d.text(t.his().sure() ? "상대가 확정했습니다" : "두 사람이 모두 잠근 뒤", 927, 641, 13, false, t.his().sure() ? GOOD : DIM);
		d.text(t.his().sure() ? "확정을 누르면 바로 바뀝니다" : "모두 확정해야 바뀝니다", 927, 657, 13, false, DIM);
		button(x, 673, 182, 30, "cancel", "취소", 0, true, () -> offer(Trades.CANCEL, 0, 0));
	}

	private record Thing(String art, String name, String badge, int color, Runnable act) {
	}

	private void half(Packets.Half h, float x, boolean mine) {
		d.text(mine ? "내 물건" : "상대 물건", x, 217, 18, true, TEXT);
		d.text(mine ? "누르면 빠집니다" : h.name() + " · 침식 " + h.stage() + "단계", x, 236, 13, false, DIM);
		List<Thing> all = new ArrayList<>();
		for (Gear g : h.gear()) {
			all.add(new Thing("gear/" + g.slot().name().toLowerCase(Locale.ROOT), g.name(), g.plus() > 0 ? "+" + g.plus() : g.level() + "단계", g.grade().color, () -> offer(Trades.GEAR, g.id(), 0)));
		}
		for (int n : h.goods()) {
			Market.Good g = Market.Good.values()[n / 100];
			all.add(new Thing("shop/" + g.name().toLowerCase(Locale.ROOT), g.ko, "×" + n % 100, g.grade.color, () -> offer(Trades.GOOD, g.ordinal(), 0)));
		}
		if (h.shards() > 0) {
			all.add(new Thing("shop/shard_m", "파편", "×" + String.format("%,d", h.shards()), Market.Good.SHARD_M.grade.color, () -> offer(Trades.SHARDS, 0, 0)));
		}
		for (int i = 0; i < Side.SLOTS; i++) {
			float cx = x + i % 3 * 151.3F, cy = 252 + i / 3 * 124.5F, w = 140, ch = 113;
			boolean hover = mine && over(cx, cy, w, ch);
			if (i >= all.size()) {
				d.panel(cx, cy, w, ch, 5, hover ? 0x50303E4A : 0x38202C36, 0x38202C36, hover ? 0xA07890A0 : 0x507890A0);
				if (mine && i == all.size()) {
					d.center("+", cx + w / 2, cy + ch / 2 + 9, 28, false, hover ? TEXT : DIM);
				}
				if (mine) {
					spot(cx, cy, w, ch, "slot." + i, () -> {
						picking = true;
						Sounds.own("tick");
					});
				}
				continue;
			}
			Thing t = all.get(i);
			int c = t.color;
			d.panel(cx, cy, w, ch, 5, 0xE0182028, 0xE0182028, 0);
			d.panel(cx, cy, w, ch, 5, 0x40000000 | c, 0x20000000 | c, (hover ? 0xFF000000 : 0xB0000000) | c);
			d.image(HALO, cx + 4, cy - 4, w - 8, 92, 0x50000000 | c);
			d.image(Rift.id("textures/gui/" + t.art + ".png"), cx + 13, cy + 12, 120, 66, 0xFFFFFFFF);
			float bw = d.width(t.badge, 12, true) + 12;
			d.panel(cx + 7, cy + 7, bw, 18, 3, 0xC0182028, 0xC0182028, 0xC0000000 | c);
			d.center(t.badge, cx + 7 + bw / 2, cy + 20, 12, true, 0xFF000000 | c);
			d.text(Alerts.clip(d, t.name, 13, w - 16), cx + 8, cy + 101, 13, true, TEXT);
			if (mine) {
				spot(cx, cy, w, ch, "up." + i, t.act);
			}
		}
		// 돈
		float y = 507, mw = mine ? 360 : 442;
		boolean edit = mine && typing >= 0;
		d.panel(x, y, mw, 34, 4, 0x80141C24, 0x80141C24, edit ? 0xFF4CD8F0 : 0x807890A0);
		d.icon(Hud.icon("won"), x + 11, y + 9, 17, DIM);
		d.fill(x + 39, y + 1, x + 40, y + 33, LINE);
		d.text(String.format("%,d원", edit ? typing : h.won()) + (edit && System.currentTimeMillis() / 500 % 2 == 0 ? " |" : ""), x + 50, y + 23, 16, true, TEXT);
		if (mine) {
			d.right(edit ? "Enter 로 정하기" : "눌러서 적기", x + mw - 10, y + 22, 12, false, FAINT);
			spot(x, y, mw, 34, "won", () -> {
				typing = h.won();
				Sounds.own("tick");
			});
			button(x + 367, y, 34, 34, "won.more", "+", 0, h.won() < ClientState.purse.money, () -> offer(Trades.WON, 0, h.won() + 10_000L * many()));
			button(x + 408, y, 34, 34, "won.less", "−", 0, h.won() > 0, () -> offer(Trades.WON, 0, Math.max(0, h.won() - 10_000L * many())));
		}
		// 잠금
		y = 555;
		boolean on = h.locked(), hover = mine && over(x, y, 442, 36);
		d.panel(x, y, 442, 36, 5, on ? 0x90205560 : hover ? 0xA02C3946 : 0x80202C36, on ? 0x90205560 : 0x80202C36, on ? 0xFF4CC8DA : 0x807890A0);
		d.panel(x + 11, y + 10, 31, 16, 8, on ? 0xFF58C7D8 : 0xFF42505C, on ? 0xFF58C7D8 : 0xFF42505C, 0);
		d.icon(Hud.icon("dot"), x + (on ? 22 : 7), y + 7, 22, on ? 0xFFF1F8FA : 0xFFA8B4BE);
		d.text(on ? "준비됐습니다" : mine ? "다 올렸으면 잠급니다" : "아직 고르는 중입니다", x + 52, y + 23, 14, true, on ? TEXT : DIM);
		if (on) {
			d.text("잠금", x + 62 + d.width("준비됐습니다", 14, true), y + 23, 14, true, 0xFF58C7D8);
			d.icon(Hud.icon("done"), x + 412, y + 9, 19, 0xFF58C7D8);
		}
		if (mine) {
			spot(x, y, 442, 36, "lock", () -> offer(Trades.LOCK, 0, 0));
		}
	}

	private void people() {
		frame(X2, RIGHT, "명단", String.valueOf(minecraft.getConnection().getOnlinePlayers().size()));
		d.text("지금 접속해 있는 사람", X2 + 17, 157, 13, false, DIM);
		UUID me = minecraft.player.getUUID();
		List<PlayerInfo> all = minecraft.getConnection().getOnlinePlayers().stream().filter(i -> !i.getProfile().id().equals(me)).sorted(Comparator.comparing((PlayerInfo i) -> i.getProfile().name().toLowerCase(Locale.ROOT))).toList();
		if (all.isEmpty()) {
			d.center("다른 사람이 아직 없습니다", (X2 + RIGHT) / 2, 400, 15, false, DIM);
			return;
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, (all.size() + 1) / 2 - 8));
		for (int i = scroll * 2; i < Math.min(all.size(), scroll * 2 + 16); i++) {
			PlayerInfo p = all.get(i);
			UUID id = p.getProfile().id();
			int n = i - scroll * 2;
			float x = 363 + n % 2 * 467, y = 187 + n / 2 * 64, w = 454;
			boolean mate = ClientState.crew.stream().anyMatch(m -> m.id().equals(id));
			var body = minecraft.level.getPlayerByUUID(id);
			boolean near = body != null && body.distanceTo(minecraft.player) < 24;
			d.panel(x, y, w, 56, 5, over(x, y, w, 56) ? 0xA0283440 : 0x80202C36, 0x80182029, 0x607890A0);
			face(id, x + 8, y + 8, 40, 0);
			d.text(p.getProfile().name(), x + 60, y + 25, 15, true, TEXT);
			d.text(mate ? "같은 파티" : near ? "가까이 있음" : "멀리 있음", x + 60, y + 43, 12, false, mate ? GOOD : near ? 0xFF58C7D8 : DIM);
			button(x + w - 176, y + 13, 80, 30, "invite." + id, "초대", 0, !mate && ClientState.crew.size() < Crew.MOST, () -> social(Crews.INVITE, id));
			button(x + w - 90, y + 13, 80, 30, "trade." + id, "거래", 0, near && !ClientState.table.open(), () -> social(Crews.TRADE, id));
		}
	}

	private void log() {
		List<Purse.Note> all = ClientState.purse.notes;
		frame(X2, RIGHT, "거래 기록", all.size() + "건");
		d.text("최근 " + Purse.NOTES + "건까지 남습니다", X2 + 17, 157, 13, false, DIM);
		if (all.isEmpty()) {
			d.center("아직 거래한 적이 없습니다", (X2 + RIGHT) / 2, 400, 15, false, DIM);
			return;
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - 8));
		SimpleDateFormat f = new SimpleDateFormat("M월 d일 HH:mm");
		for (int i = scroll; i < Math.min(all.size(), scroll + 8); i++) {
			Purse.Note n = all.get(i);
			float y = 185 + (i - scroll) * 65;
			d.panel(363, y, 921, 58, 5, 0x80202C36, 0x80182029, 0x607890A0);
			d.text(n.with(), 380, y + 25, 15, true, TEXT);
			d.text(f.format(new Date(n.when())), 380, y + 44, 12, false, DIM);
			d.fill(560, y + 12, 561, y + 46, LINE);
			d.text("준 것", 578, y + 25, 12, false, FAINT);
			d.text(Alerts.clip(d, n.gave(), 14, 620), 628, y + 25, 14, false, TEXT);
			d.text("받은 것", 578, y + 46, 12, false, FAINT);
			d.text(Alerts.clip(d, n.got(), 14, 620), 628, y + 46, 14, false, GOOD);
		}
	}

	private void bazaar() {
		UUID me = minecraft.player.getUUID();
		List<Bazaar.Stall> all = ClientState.stalls.stream().sorted(Comparator.comparing((Bazaar.Stall s) -> !s.seller().equals(me)).thenComparing(s -> -s.id())).toList();
		frame(X2, 888, "장터", all.size() + "건");
		d.text("접속해 있지 않아도 팔립니다", X2 + 17, 157, 13, false, DIM);
		if (all.isEmpty()) {
			d.center("지금 걸린 장비가 없습니다", (X2 + 888) / 2, 400, 15, false, DIM);
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - 1));
		float y = 181;
		for (Bazaar.Stall s : all.subList(Math.min(scroll, Math.max(0, all.size() - 9)), Math.min(all.size(), Math.min(scroll, Math.max(0, all.size() - 9)) + 9))) {
			Gear g = s.gear();
			boolean on = !selling && stall == s.id(), mine = s.seller().equals(me);
			plate(363, y, 508, 52, 0xFF000000 | g.grade().color, on, "gear/" + g.slot().name().toLowerCase(Locale.ROOT));
			d.text(g.name() + (g.plus() > 0 ? " +" + g.plus() : ""), 436, y + 23, 15, true, TEXT);
			d.text(g.level() + "단계 " + g.grade().ko + " · " + g.slot().stat + " " + Math.round(g.main()), 436, y + 42, 12, false, 0xFF000000 | g.grade().color);
			d.right(Market.won(s.price()), 859, y + 23, 15, true, !mine && ClientState.purse.money < s.price() ? BAD : TEXT);
			d.right(mine ? "내가 내건 것" : s.name(), 859, y + 42, 12, false, mine ? GOOD : DIM);
			spot(363, y, 508, 52, "stall." + s.id(), () -> {
				selling = false;
				stall = s.id();
				typing = -1;
				Sounds.own("tick");
			});
			y += 58;
		}
		frame(X3, RIGHT, selling ? "내걸기" : "살펴보기", null);
		float x = 928, right = 1285, mid = (x + right) / 2;
		Bazaar.Stall s = selling ? null : all.stream().filter(o -> o.id() == stall).findFirst().orElse(null);
		Gear g = selling ? ClientState.kit.bag.stream().filter(o -> o.id() == stall && !o.locked()).findFirst().orElse(null) : s == null ? null : s.gear();
		if (g == null) {
			d.center("장비를 고르면 자세히 보입니다", mid, 400, 14, false, DIM);
			return;
		}
		int c = g.grade().color;
		d.text(g.level() + "단계 " + g.grade().ko + " " + g.slot().ko, x, 157, 13, false, DIM);
		d.image(HALO, mid - 150, 180, 300, 170, 0x48000000 | c);
		d.image(Rift.id("textures/gui/gear/" + g.slot().name().toLowerCase(Locale.ROOT) + ".png"), mid - 140, 186, 280, 156, 0xFFFFFFFF);
		d.text(g.name() + (g.plus() > 0 ? " +" + g.plus() : ""), x, 376, 18, true, 0xFF000000 | c);
		float w = d.right(String.valueOf(Math.round(g.main())), right, 376, 18, true, TEXT);
		d.right(g.slot().stat, right - w - 8, 376, 13, false, DIM);
		d.fill(x, 390, right, 391, LINE);
		float ly = 414;
		for (Gear.Line line : g.lines()) {
			d.text(line.affix().ko, x, ly, 13, false, DIM);
			d.right("+" + line.value() + line.affix().unit, right, ly, 13, true, TEXT);
			ly += 22;
		}
		if (g.unique() != null) {
			for (String t : wrap(g.unique().text, right - x, 13)) {
				d.text(t, x, ly, 13, false, GOLD);
				ly += 18;
			}
		}
		d.fill(x, 569, right, 570, LINE);
		if (selling) {
			boolean edit = typing >= 0;
			long now = edit ? typing : price, least = Bazaar.least(g);
			d.panel(x, 581, right - x, 34, 4, 0x80141C24, 0x80141C24, edit ? 0xFF4CD8F0 : 0x807890A0);
			d.text("값", x + 12, 603, 13, false, DIM);
			d.right(String.format("%,d원", now) + (edit && System.currentTimeMillis() / 500 % 2 == 0 ? " |" : ""), right - 12, 604, 16, true, TEXT);
			spot(x, 581, right - x, 34, "price", () -> {
				typing = 0;
				Sounds.own("tick");
			});
			d.text("팔리면 " + Market.won(Bazaar.cut(now)) + " · 수수료 " + Bazaar.FEE + "%", x, 637, 13, false, DIM);
			d.text("보급소 값 " + Market.won(Market.price(g)) + " · " + Market.won(least) + "부터", x, 657, 12, false, FAINT);
			button(x, 673, right - x, 33, "put", "장터에 내걸기", 1, now >= least && now <= Side.MOST, () -> {
				send(new Packets.Stand(Bazaar.PUT, g.id(), now));
				typing = -1;
				selling = false;
				stall = 0;
				Sounds.own("equip");
			});
			return;
		}
		boolean mine = s.seller().equals(me), full = ClientState.kit.bag.size() >= Loadout.BAG, poor = !mine && ClientState.purse.money < s.price();
		d.text(mine ? "내가 내건 장비" : s.name() + " 님이 내걸었습니다", x, 596, 13, false, DIM);
		d.text("값", x, 626, 14, false, DIM);
		d.right(Market.won(s.price()), right, 627, 20, true, poor ? BAD : TEXT);
		if (full || poor) {
			d.text(full ? "가방이 가득 찼습니다" : "돈이 모자랍니다", x, 657, 12, false, BAD);
		}
		String key = "take." + s.id();
		button(x, 673, right - x, 33, "take", asking.equals(key) ? "한 번 더 누르면 삽니다" : mine ? "거둬들이기" : "사기", mine ? 0 : 1, !full && !poor, () -> {
			Runnable go = () -> {
				send(new Packets.Stand(mine ? Bazaar.BACK : Bazaar.BUY, s.id(), 0));
				Sounds.own("equip");
			};
			if (mine) {
				go.run();
			} else {
				confirm(key, go);
			}
		});
	}

	/** 적던 값을 정한다. */
	private void typed() {
		if (typing < 0) {
			return;
		}
		if (tab == Tab.TRADE) {
			offer(Trades.WON, 0, typing);
		} else {
			price = typing;
		}
		typing = -1;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (typing >= 0) {
			int k = e.key(), n = k >= InputConstants.KEY_1 && k <= InputConstants.KEY_9 ? k - InputConstants.KEY_1 + 1 : k == InputConstants.KEY_0 ? 0
				: k >= InputConstants.KEY_NUMPAD1 && k <= InputConstants.KEY_NUMPAD9 ? k - InputConstants.KEY_NUMPAD1 + 1 : k == InputConstants.KEY_NUMPAD0 ? 0 : -1;
			if (n >= 0) {
				typing = Math.min(tab == Tab.TRADE ? Math.min(Side.MOST, ClientState.purse.money) : Side.MOST, typing * 10 + n);
			} else if (k == InputConstants.KEY_BACKSPACE) {
				typing /= 10;
			} else if (e.isConfirmation()) {
				typed();
			} else if (e.isEscape()) {
				typing = -1;
			}
			return true;
		}
		if (e.isEscape() && picking) {
			picking = false;
			return true;
		}
		if (kr.rift.client.Keys.PARTY.matches(e)) {
			onClose();
			return true;
		}
		return super.keyPressed(e);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll = Math.max(0, scroll - (int) Math.signum(sy));
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (typing >= 0 && (s == null || !s.name().equals("won") && !s.name().equals("price") && !s.name().equals("put"))) {
			typed();
		}
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}
}
