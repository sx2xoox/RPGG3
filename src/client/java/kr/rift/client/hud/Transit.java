package kr.rift.client.hud;

import kr.rift.ride.MetroSeat;
import kr.rift.world.Metro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** 지하철을 탔을 때의 노선 표시와 승강장에서의 열차 안내. */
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
