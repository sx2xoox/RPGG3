package kr.rift.client.hud;

import kr.rift.world.Subway;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** 네모난 약도. 위가 북쪽이고, 가운데에 장소를 표시한다. */
final class MiniMap {
	/** (cx, cz) 를 가운데 두고, 기준 좌표 1 이 월드 scale 칸이 되게 그린다. */
	static void draw(Draw d, float x, float y, float w, float h, double cx, double cz, float scale) {
		d.fill(x, y, x + w, y + h, 0xFF22303A);
		double left = cx - w / 2 * scale, top = cz - h / 2 * scale;
		int n = CityMap.TILE;
		for (int tx = (int) Math.floor(left / n); tx * n < left + w * scale; tx++) {
			for (int tz = (int) Math.floor(top / n); tz * n < top + h * scale; tz++) {
				Identifier tex = CityMap.tile(tx, tz);
				if (tex == null) {
					continue;
				}
				double x0 = Math.max(left, tx * n), z0 = Math.max(top, tz * n), x1 = Math.min(left + w * scale, (tx + 1) * n), z1 = Math.min(top + h * scale, (tz + 1) * n);
				d.part(tex, x + (float) (x0 - left) / scale, y + (float) (z0 - top) / scale, (float) (x1 - x0) / scale, (float) (z1 - z0) / scale,
					(float) (x0 / n - tx), (float) (z0 / n - tz), (float) (x1 / n - tx), (float) (z1 / n - tz));
			}
		}
		for (Subway.Gate g : Subway.gates()) {
			float gx = (float) ((g.x() - left) / scale), gz = (float) ((g.z() - top) / scale);
			if (gx > 9 && gz > 9 && gx < w - 9 && gz < h - 9) {
				Transit.mark(d, g.line(), x + gx, y + gz);
			}
		}
		int edge = 0x9098A8B4;
		d.fill(x, y, x + w, y + 0.8F, edge);
		d.fill(x, y + h - 0.8F, x + w, y + h, edge);
		d.fill(x, y, x + 0.8F, y + h, edge);
		d.fill(x + w - 0.8F, y, x + w, y + h, edge);
		var p = Minecraft.getInstance().player;
		if (p != null) {
			float ax = (float) ((p.getX() - left) / scale), az = (float) ((p.getZ() - top) / scale);
			if (ax > 5 && az > 5 && ax < w - 5 && az < h - 5) {
				d.icon(Hud.icon("dot"), x + ax - 5, y + az - 5, 10, Hud.TEXT);
			}
		}
		d.icon(Hud.icon("dot"), x + w / 2 - 22, y + h / 2 - 22, 44, 0x3043CECA);
		d.icon(Hud.icon("pin"), x + w / 2 - 10, y + h / 2 - 19, 20, Hud.MP);
	}

	private MiniMap() {
	}
}
