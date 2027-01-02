package kr.rift.client.hud;

import kr.rift.ride.FerrySeat;
import kr.rift.ride.MetroSeat;
import kr.rift.world.Ferry;
import kr.rift.world.Metro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** 지하철과 유람선을 탔을 때의 노선 표시와 승강장, 부두에서의 안내. */
final class Transit {
	private static final int W = Draw.W, H = Draw.H;

	/** 타고 있으면 true: 무기와 스킬 표시를 비운다. */
	static boolean draw(Draw d, LocalPlayer p, float partial) {
		if (p.getVehicle() instanceof MetroSeat m) {
			Metro.Train t = m.train();
			if (t != null && t.stop() >= 0) {
				riding(d, m, t);
			}
			return true;
		}
		if (p.getVehicle() instanceof FerrySeat f) {
			sailing(d, f);
			return true;
		}
		int pier = Ferry.near(p.getX(), p.getY(), p.getZ());
		if (pier >= 0 && !p.isPassenger()) {
			quay(d, pier);
			return false;
		}
		Metro.Line l = Metro.line(p.getX(), p.getY(), p.getZ());
		int k = l == null ? -1 : l.station(l.along(p.getX(), p.getZ()));
		if (k >= 0) {
			platform(d, l, k);
		}
		return false;
	}

	/** 화면 아래 가운데: 지난 역, 다음 역, 그다음 역과 그 사이의 열차. */
	private static void riding(Draw d, MetroSeat m, Metro.Train t) {
		Metro.Line l = m.line();
		int dir = m.dir(), n = l.stops.size(), color = 0xFF000000 | l.color;
		boolean still = t.since() >= 0;
		int prev = t.stop() - dir;
		float y = H - 76, mid = W / 2F, gap = 150;
		d.panel(mid - gap - 120, y - 48, gap * 2 + 240, 112, 6, 0xB0141B22, 0xB0141B22, 0x40B8C8D4);
		badge(d, l, mid - gap - 88, y);
		d.fill(mid - gap - 40, y - 2, mid + gap + 40, y + 2, 0x70101820);
		for (int i = -1; i <= 1; i++) {
			int k = t.stop() + i * dir;
			if (k < 0 || k >= n) {
				continue;
			}
			float x = mid + i * gap;
			if (i < 1 && k + dir >= 0 && k + dir < n) {
				d.fill(x, y - 2, x + gap, y + 2, i < 0 ? color : color & 0x80FFFFFF);
			}
			float r = i == 0 ? 7 : 5;
			d.panel(x - r, y - r, r * 2, r * 2, Math.round(r), 0xFFF1F4F5, 0xFFF1F4F5, color);
			d.center(l.stops.get(k).name(), x, y + 28, i == 0 ? 16 : 13, i == 0, i == 0 ? Hud.TEXT : Hud.DIM);
		}
		if (!still) {
			double whole = prev >= 0 && prev < n ? Math.abs(l.stops.get(t.stop()).at() - l.stops.get(prev).at()) : Metro.LEAD;
			float f = (float) Math.clamp(1 - Math.abs(l.stops.get(t.stop()).at() - t.at()) / whole, 0, 1), x = mid - gap + gap * f;
			d.panel(x - 11, y - 5, 22, 10, 3, Hud.MP, Hud.MP, 0xFF101820);
		}
		boolean last = t.stop() == (dir > 0 ? n - 1 : 0);
		String head = still ? "이번 역 " + l.stops.get(t.stop()).name() : "다음 역 " + l.stops.get(t.stop()).name() + " · " + Mth.ceil(t.left() / 20) + "초";
		d.center(head, mid, y - 24, 15, true, Hud.TEXT);
		String key = Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage().getString();
		String hint = last ? "종점이라 모두 내린다" : m.want() ? "이번에 문이 열리면 내린다" : key + " 내리기";
		d.center(hint, mid, y + 52, 13, m.want(), m.want() || last ? Hud.MP : Hud.DIM);
	}

	private static final int RIVER = 0xFF3F9FAE;

	/** 유람선 위: 지난 선착장, 다음 선착장과 그 사이의 배. */
	private static void sailing(Draw d, FerrySeat f) {
		Ferry.Boat b = f.now();
		int n = Ferry.STOPS.size();
		boolean still = b.since() >= 0;
		float y = H - 76, mid = W / 2F, gap = 150;
		d.panel(mid - gap - 120, y - 48, gap * 2 + 240, 112, 6, 0xB0141B22, 0xB0141B22, 0x40B8C8D4);
		wave(d, mid - gap - 88, y);
		d.fill(mid - gap - 40, y - 2, mid + gap + 40, y + 2, 0x70101820);
		String[] names = new String[3];
		for (int i = -1; i <= 1; i++) {
			names[i + 1] = Ferry.PIERS.get(Ferry.STOPS.get(Math.floorMod(b.stop() + i, n))).name().replace(" 선착장", "");
			float x = mid + i * gap, r = i == 0 ? 7 : 5;
			if (i < 1) {
				d.fill(x, y - 2, x + gap, y + 2, i < 0 ? RIVER : RIVER & 0x80FFFFFF);
			}
			d.panel(x - r, y - r, r * 2, r * 2, Math.round(r), 0xFFF1F4F5, 0xFFF1F4F5, RIVER);
			d.center(names[i + 1], x, y + 28, i == 0 ? 16 : 13, i == 0, i == 0 ? Hud.TEXT : Hud.DIM);
		}
		if (!still) {
			double x0 = Ferry.PIERS.get(Ferry.STOPS.get(Math.floorMod(b.stop() - 1, n))).x(), x1 = Ferry.PIERS.get(Ferry.STOPS.get(b.stop())).x();
			float x = mid - gap + gap * (float) Math.clamp((b.at().x - x0) / (x1 - x0), 0, 1);
			d.panel(x - 11, y - 5, 22, 10, 3, Hud.MP, Hud.MP, 0xFF101820);
		}
		d.center(still ? "이번 선착장 " + names[1] : "다음 선착장 " + names[1] + " · " + Mth.ceil(b.left() / 20) + "초", mid, y - 24, 15, true, Hud.TEXT);
		String key = Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage().getString();
		d.center(f.want() ? "다음에 배를 대면 내린다" : key + " 내리기", mid, y + 52, 13, f.want(), f.want() ? Hud.MP : Hud.DIM);
	}

	/** 부두에서: 두 방향의 다음 배까지 남은 시간과 뱃삯. */
	private static void quay(Draw d, int k) {
		float mid = W / 2F, y = 44;
		String name = Ferry.PIERS.get(k).name();
		float w = d.width(name, 16, true);
		d.panel(mid - 158, y - 28, 316, 104, 6, 0xA0141B22, 0xA0141B22, 0x40B8C8D4);
		wave(d, mid - w / 2 - 17, y - 6);
		d.text(name, mid - w / 2 + 3, y, 16, true, Hud.TEXT);
		for (int row = 0; row < 2; row++) {
			int dir = row == 0 ? -1 : 1;
			String end = (dir < 0 ? Ferry.PIERS.getFirst() : Ferry.PIERS.getLast()).name().replace(" 선착장", "");
			double wait = Ferry.wait(k, dir, MetroSeat.clock);
			float ry = y + 25 + row * 20;
			d.text(end + " 방면", mid - 92, ry, 13, false, Hud.DIM);
			d.right(wait < 0 ? "종점" : wait == 0 ? "타는 중" : Mth.ceil(wait / 20) + "초", mid + 92, ry, 13, true, wait < 0 ? Hud.DIM : wait < 100 ? Hud.HEAT : Hud.TEXT);
		}
		d.center("뱃삯 " + String.format("%,d원", Ferry.FARE) + " · 배가 닿으면 배다리로 오르세요", mid, y + 67, 12, false, Hud.DIM);
	}

	/** 물결 표시. */
	private static void wave(Draw d, float x, float y) {
		d.panel(x - 11, y - 11, 22, 22, 11, RIVER, RIVER, 0);
		for (int r = 0; r < 2; r++) {
			for (int i = 0; i < 4; i++) {
				d.fill(x - 7 + i * 3.5F, y - 3 + r * 5 + (i % 2) * 2, x - 3.5F + i * 3.5F, y - 1 + r * 5 + (i % 2) * 2, 0xFFFFFFFF);
			}
		}
	}

	/** 화면 위 가운데: 두 방향의 다음 열차까지 남은 시간. */
	private static void platform(Draw d, Metro.Line l, int k) {
		float mid = W / 2F, y = 44;
		String name = l.stops.get(k).name() + "역";
		float w = d.width(name, 16, true);
		d.panel(mid - 96, y - 28, 192, 84, 6, 0xA0141B22, 0xA0141B22, 0x40B8C8D4);
		badge(d, l, mid - w / 2 - 17, y - 6);
		d.text(name, mid - w / 2 + 3, y, 16, true, Hud.TEXT);
		for (int row = 0; row < 2; row++) {
			int dir = row == 0 ? -1 : 1;
			double wait = Metro.wait(l, dir, k, MetroSeat.clock);
			boolean end = l.end(dir).equals(l.stops.get(k).name());
			float ry = y + 25 + row * 20;
			d.text(l.end(dir) + " 방면", mid - 78, ry, 13, false, Hud.DIM);
			d.right(end ? "종점" : wait == 0 ? "타는 중" : Mth.ceil(wait / 20) + "초", mid + 78, ry, 13, true, end ? Hud.DIM : wait < 100 ? Hud.HEAT : Hud.TEXT);
		}
	}

	private static void badge(Draw d, Metro.Line l, float x, float y) {
		int c = 0xFF000000 | l.color;
		d.panel(x - 11, y - 11, 22, 22, 11, c, c, 0);
		d.center(String.valueOf(l.index + 1), x, y + 5, 14, true, 0xFFFFFFFF);
	}

	/** 지도와 레이더에 찍는 작은 노선 표시. */
	static void mark(Draw d, Metro.Line l, float x, float y) {
		int c = 0xFF000000 | l.color;
		d.panel(x - 7, y - 7, 14, 14, 7, c, c, 0);
		d.center(String.valueOf(l.index + 1), x, y + 4, 10, true, 0xFFFFFFFF);
	}

	private Transit() {
	}
}
