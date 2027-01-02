package kr.rift.client.hud;

import kr.rift.client.ClientState;
import kr.rift.net.Packets;
import kr.rift.run.Raid;
import kr.rift.world.Site;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** 탈출하는 곳 안에서만 보이는 것: 남은 시간, 열린 출구, 지금 할 일. */
final class Escape {
	/** 위 가운데의 남은 시간. 마지막 2분에는 붉어진다. */
	static void draw(Draw d, float partial) {
		Packets.Raid r = ClientState.raid;
		if (!r.in()) {
			return;
		}
		boolean late = r.left() * 20 <= Raid.LAST;
		int edge = late ? Hud.HP : Hud.HEAT;
		float mid = Draw.W / 2F, x = mid - 108, y = 38;
		// 마지막 10초는 초마다 한 번 밝아진다
		int back = r.left() <= 10 && Minecraft.getInstance().player.tickCount % 20 < 8 ? 0xC04A1E22 : 0xA0141B22;
		d.panel(x, y, 216, 38, 2, back, back, edge);
		// 시안의 귀퉁이 표시
		d.fill(x + 206, y - 5, x + 222, y - 3, edge);
		d.fill(x + 220, y - 5, x + 222, y + 9, edge);
		String clock = Raid.clock(r.left() * 20);
		float w = d.width("남은 시간", 18, true) + 12 + d.width("00:00", 20, true);
		d.text("남은 시간", mid - w / 2, y + 26, 18, true, edge);
		d.text(clock, mid - w / 2 + d.width("남은 시간", 18, true) + 12, y + 26, 20, true, late ? Hud.TEXT : Hud.MP);
		d.fill(x, y + 43, x + 216, y + 46, Hud.TRACK);
		d.fill(x, y + 43, x + 216 * r.left() * 20F / Raid.LIMIT, y + 46, late ? Hud.HP : Hud.MP);
	}

	static void objective(Draw d, LocalPlayer p) {
		Packets.Raid r = ClientState.raid;
		Site site = ClientState.site();
		String open = "";
		double near = 1e9;
		for (int i = 0; i < site.exits().size(); i++) {
			Site.Exit e = site.exits().get(i);
			double far = p.position().distanceTo(e.at());
			if ((r.exits() & 1 << i) != 0 && far < near) {
				near = far;
				open = e.name();
			}
		}
		if (r.boss()) {
			Alerts.lines(d, net.minecraft.client.resources.language.I18n.get("entity.rift." + site.boss()) + " 쓰러뜨리기", "쓰러뜨리면 " + site.exits().get(2).name() + Raid.subject(site.exits().get(2).name()) + " 움직입니다", Hud.HEAT);
		} else if (r.left() * 20 <= Raid.LAST) {
			Alerts.lines(d, open + Raid.by(open) + " 탈출", "시간이 다 되면 두 개만 남기고 모두 잃습니다", Hud.HP);
		} else if (r.lit() > 0 && r.lit() < site.breakers().size()) {
			Alerts.lines(d, "비상 배전반 올리기  " + r.lit() + "/" + site.breakers().size(), site.boss().isEmpty() ? "모두 올리면 " + site.exits().get(2).name() + "가 움직입니다" : "모두 올리면 " + site.hall() + "에 불이 들어옵니다", Hud.HEAT);
		} else if (r.lit() > 0 && (r.exits() & 4) == 0) {
			Alerts.lines(d, site.hall() + "으로", site.why(), Hud.HEAT);
		} else if (site == kr.rift.world.Sky.SITE && (r.exits() & 4) == 0) {
			Alerts.lines(d, "교차로 가운데로", "다가가면 하늘에서 군주가 내려옵니다", Hud.HEAT);
		} else if (r.count() == 0) {
			Alerts.lines(d, "전리품 챙기기", "상자 옆에 서 있으면 뒤집니다", Hud.HEAT);
		} else {
			Alerts.lines(d, open + Raid.by(open) + " 탈출", "더 챙기거나 지금 나갈 수 있습니다", Hud.HEAT);
		}
	}

	/** 열린 출구를 벽 너머로도 보인다. */
	static void marks(Draw d, Minecraft mc, LocalPlayer p) {
		Site site = ClientState.site();
		for (int i = 0; i < site.exits().size(); i++) {
			if ((ClientState.raid.exits() & 1 << i) == 0) {
				continue;
			}
			Site.Exit e = site.exits().get(i);
			double far = p.position().distanceTo(e.at());
			float[] on = far < 3 ? null : Alerts.onScreen(d, mc, e.at().add(new Vec3(0, 2, 0)));
			if (on != null) {
				d.icon(Hud.icon("exit"), on[0] - 15, on[1] - 15, 30, Hud.MP);
				d.text(e.name(), on[0] + 22, on[1] + 5, 15, true, Hud.MP);
				d.text(Math.round(far) + "m", on[0] + 30 + d.width(e.name(), 15, true), on[1] + 5, 15, false, Hud.TEXT);
			}
		}
		// 가까운 배전반은 같은 층에 있을 때만 알려 준다
		for (Site.Breaker b : site.breakers()) {
			Vec3 at = Vec3.atBottomCenterOf(b.pos());
			if (Math.abs(p.getY() - at.y) > 4 || p.position().distanceTo(at) < 3 || mc.level.getBlockState(b.pos()).is(kr.rift.block.RiftBlocks.get("mall_power_on"))) {
				continue;
			}
			float[] on = Alerts.onScreen(d, mc, at.add(0, 2, 0));
			if (on != null) {
				d.icon(Hud.icon("objective"), on[0] - 9, on[1] - 9, 18, Hud.HEAT);
				d.text("배전반", on[0] + 14, on[1] + 5, 14, true, Hud.HEAT);
			}
		}
	}

	private Escape() {
	}
}
