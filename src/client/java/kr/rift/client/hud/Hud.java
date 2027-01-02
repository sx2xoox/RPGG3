package kr.rift.client.hud;

import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.Prefs;
import kr.rift.combat.Combat;
import kr.rift.combat.Fighter;
import kr.rift.combat.Skill;
import kr.rift.combat.TrainingTarget;
import kr.rift.item.RiftItems;
import kr.rift.grow.Training;
import kr.rift.mob.Boss;
import kr.rift.mob.Colossus;
import kr.rift.mob.RiftMob;
import kr.rift.net.Packets;
import kr.rift.quest.Goal;
import kr.rift.ride.Vehicle;
import kr.rift.shop.Market;
import kr.rift.world.CityPlan;
import kr.rift.world.Dock;
import kr.rift.run.Haul;
import kr.rift.world.Nest;
import kr.rift.world.Ruin;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import kr.rift.world.Subway;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** 전투 HUD. 1344×756 기준 좌표로 배치하고 창 크기에 맞춰 늘린다(바닐라 GUI 배율과 무관). */
public final class Hud {
	static final int TEXT = 0xFFF1F4F5, DIM = 0xB8C3CBD1, FAINT = 0x59C3CBD1, TRACK = 0x70101820;
	static final int HP = 0xFFE55451, MP = 0xFF43CECA, HEAT = 0xFFF08A3C;
	private static final Identifier[] SKILL_ICONS = {icon("dash"), icon("ward"), icon("shock"), icon("burst"), icon("melee"), icon("wire")};
	private static final Identifier[] GOOD_ICONS = {icon("good_kit"), icon("good_clip"), icon("good_cell")};
	private static final String[][] GOALS = {{"사격 표적 쓰러뜨리기", "표적을 모두 쓰러뜨렸다"}, {"침식체 처치", "거리가 조용해졌다"}, {"교차로의 거인 쓰러뜨리기", "거인이 무너졌다"}, {"", "침식 거리를 되찾았다"}};
	private static final int W = Draw.W, H = Draw.H;

	private static float hp = 1, mana = 1, heat, partial;

	static Identifier icon(String n) {
		return Rift.id("textures/gui/hud/" + n + ".png");
	}

	public static void register() {
		for (Identifier id : new Identifier[] {VanillaHudElements.CROSSHAIR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR,
			VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.INFO_BAR_FOREGROUND, VanillaHudElements.HOTBAR, VanillaHudElements.PLAYER_LIST, VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.OVERLAY_MESSAGE}) {
			HudElementRegistry.removeElement(id);
		}
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Rift.id("combat"), new net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement() {
			@Override
			public void update(DeltaTracker d) {
				partial = d.getGameTimeDeltaPartialTick(false);
				LocalPlayer p = Minecraft.getInstance().player;
				if (p != null) {
					float k = 1 - (float) Math.exp(-d.getRealtimeDeltaTicks() * 0.45);
					hp += (p.getHealth() / p.getMaxHealth() - hp) * k;
					mana += (ClientState.now.mana() / ClientState.stats.maxMana() - mana) * k;
					heat += (ClientState.now.overload() / Fighter.MAX_OVERLOAD - heat) * k;
				}
			}

			@Override
			public void extractRenderState(GuiGraphicsExtractor g) {
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null && !mc.player.isSpectator() && !(mc.gui.screen() instanceof RiftScreen)) {
					Alerts.marks(g, mc, mc.player);
					Draw d = new Draw(g, mc);
					d.fade = Prefs.get().hud;
					draw(d, mc, mc.player);
				}
			}
		});
	}

	private static void draw(Draw d, Minecraft mc, LocalPlayer p) {
		Packets.State s = ClientState.now;
		if (p.hurtTime == p.hurtDuration && p.hurtTime > 0) {
			ClientState.hurt = 1;
		}
		if (ClientState.hurt > 0.02F) {
			d.cover(icon("vignette"), Math.round(120 * ClientState.hurt) << 24 | HP & 0xFFFFFF);
		}
		vitals(d, p, s);
		foes(d, mc, p);
		radar(d, mc, p);
		mates(d, p);
		Escape.draw(d, partial);
		Siege.draw(d, p);
		objective(d, p, s);
		Alerts.draw(d, partial);
		Finds.draw(d, partial);
		tip(d);
		said(d);
		level(d);
		prompt(d, mc);
		Vehicle v = Vehicle.driven(p);
		streaks(d, p);
		if (v != null) {
			drive(d, v, s);
			return;
		}
		if (Transit.draw(d, p, partial)) {
			return;
		}
		if (FishHud.draw(d, p, partial)) {
			return;
		}
		skills(d, s);
		weapons(d, p, s);
		if (mc.options.getCameraType().isFirstPerson()) {
			crosshair(d);
		}
	}

	private static void vitals(Draw d, LocalPlayer p, Packets.State s) {
		Packets.Raid r = ClientState.raid;
		int x = 40, y = H - (r.in() ? 131 : 104);
		int cur = Math.round(p.getHealth() * Combat.HP_SCALE), max = Math.round(p.getMaxHealth() * Combat.HP_SCALE);
		bar(d, x, y, "HP", cur + " / " + max, hp, HP, 240);
		bar(d, x, y + 27, "MP", Math.round(s.mana()) + " / " + Math.round(ClientState.stats.maxMana()), mana, MP, 240);
		boolean hot = s.overload() >= Fighter.HOT;
		if (r.in()) {
			boolean full = r.count() >= Haul.MAX;
			d.icon(icon("loot"), x - 1, y + 43, 14, HEAT);
			d.text("전리품", x + 16, y + 54, 13, true, HEAT);
			d.right(r.count() + " / " + Haul.MAX + " · " + Market.won(r.value()), x + 240, y + 54, 13, full, full ? HEAT : TEXT);
			d.fill(x, y + 60, x + 240, y + 65, TRACK);
			d.fill(x, y + 60, x + 240F * Math.min(1, r.count() / (float) Haul.MAX), y + 65, HEAT);
		}
		int y2 = y + (r.in() ? 81 : 54);
		bar(d, x, y2, "과부하", Math.round(s.overload()) + "%", heat, hot ? HEAT : 0xFFC98A5C, 240);
		// 과열 문턱
		d.fill(x + 240 * Fighter.HOT / 100, y2 + 4, x + 240 * Fighter.HOT / 100 + 1.5F, y2 + 14, hot ? HEAT : DIM);
		if (hot) {
			d.text("과열 · 피해 +" + Math.round((ClientState.stats.hotPower() - 1) * 100) + "%", x + 252, y2 + 12, 13, true, HEAT);
		}
		if (s.ward() > 0) {
			d.text("결계 " + String.format("%.1f", s.ward() / 20F) + "초", x + 252, y + 12, 13, true, MP);
		}
	}

	/** 보스 체력은 위 가운데, 조준한 몬스터 체력은 그 자리에 짧게. 몸을 가리지 않는다. */
	private static void foes(Draw d, Minecraft mc, LocalPlayer p) {
		float down = ClientState.raid.in() || Siege.on() && ClientState.alarm.state() != kr.rift.world.Alarm.GIANT ? 62 : 0;
		Boss boss = mc.level.getEntitiesOfClass(Boss.class, p.getBoundingBox().inflate(84), LivingEntity::isAlive).stream().filter(b -> b.distanceTo(p) < (b instanceof kr.rift.mob.Titan ? 84 : 64)).findFirst().orElse(null);
		if (boss != null) {
			float x = W / 2F - 210, y = 46 + down, f = boss.getHealth() / boss.getMaxHealth();
			if (Siege.on() || kr.rift.client.fx.Tear.aloft()) {
				// 밝은 하늘 위에서도 읽힌다
				d.panel(x - 14, y - 20, 448, 44, 2, 0xC8141B22, 0xC8141B22, 0x5098A8B4);
			}
			d.text(boss.getDisplayName().getString(), x, y, 16, true, TEXT);
			d.right(Math.round(f * 100) + "%", x + 420, y, 13, false, DIM);
			d.fill(x, y + 8, x + 420, y + 14, TRACK);
			d.fill(x, y + 8, x + 420 * f, y + 14, boss.phase() == 2 ? HEAT : HP);
			d.fill(x + 209, y + 6, x + 211, y + 16, DIM);
			if (boss instanceof Colossus && boss.action() == Colossus.SIGNAL) {
				boolean red = boss.actionTime >= Colossus.AMBER;
				if (boss.actionTime < Colossus.RED_END) {
					d.center(red ? "멈춤" : "곧 빨간불", W / 2F, y + 52, 24, true, red ? HP : HEAT);
				}
			}
		}
		Vec3 eye = p.getEyePosition(partial), end = eye.add(p.getViewVector(partial).scale(48));
		EntityHitResult hit = RiftMob.pick(p, eye, end, e -> e instanceof RiftMob m && m.isAlive() && !(e instanceof Boss));
		if (hit != null && hit.getEntity() instanceof RiftMob m && p.hasLineOfSight(m)) {
			float x = W / 2F - 90, y = (boss == null ? 46 : 84) + down;
			d.text(m.getDisplayName().getString(), x, y, 14, true, TEXT);
			if (ClientState.hitKind == 3 && ClientState.hitMark > 0) {
				d.right("막힘", x + 180, y, 13, false, DIM);
			}
			d.fill(x, y + 8, x + 180, y + 12, TRACK);
			d.fill(x, y + 8, x + 180 * m.getHealth() / m.getMaxHealth(), y + 12, HP);
		}
	}

	private static void bar(Draw d, float x, float y, String name, String value, float f, int color, float w) {
		d.text(name, x, y, 13, true, DIM);
		d.right(value, x + w, y, 13, false, TEXT);
		d.fill(x, y + 6, x + w, y + 11, TRACK);
		d.fill(x, y + 6, x + w * Math.clamp(f, 0, 1), y + 11, color);
	}

	private static void radar(Draw d, Minecraft mc, LocalPlayer p) {
		float cx = 116, cy = 116, r = 76, range = 48;
		float yaw = p.getViewYRot(partial) * Mth.DEG_TO_RAD, sin = Mth.sin(yaw), cos = Mth.cos(yaw);
		double px = p.getX(), pz = p.getZ();
		boolean below = p.getY() < CityPlan.GROUND - 4;      // 둔치는 길보다 두 칸 낮다
		// 도로 중심선: 원과 만나는 현만 그린다. 땅속에서는 길이 없다
		for (int axis = 0; axis < (below ? 0 : 2); axis++) {
			double pitch = axis == 0 ? CityPlan.PX : CityPlan.PZ, at = axis == 0 ? px : pz;
			for (int k = (int) Math.ceil((at - range) / pitch); k * pitch < at + range; k++) {
				for (int side = -1; side <= 1; side += 2) {
					double off = k * pitch + side * 5 - at, half = Math.sqrt(Math.max(0, range * range - off * off));
					if (half > 0) {
						float x0 = (float) (axis == 0 ? off : -half), z0 = (float) (axis == 0 ? -half : off), x1 = (float) (axis == 0 ? off : half), z1 = (float) (axis == 0 ? half : off);
						d.line(cx + rx(x0, z0, sin, cos) * r / range, cy + ry(x0, z0, sin, cos) * r / range, cx + rx(x1, z1, sin, cos) * r / range, cy + ry(x1, z1, sin, cos) * r / range, 1.2F, 0x8096B4BE);
					}
				}
			}
		}
		d.icon(icon("radar"), cx - 86, cy - 86, 172, 0xB0B9D3DA);
		String[] names = {"남", "서", "북", "동"};
		for (int i = 0; i < 4; i++) {
			float a = i * Mth.HALF_PI, wx = -Mth.sin(a), wz = Mth.cos(a);
			d.center(names[i], cx + rx(wx, wz, sin, cos) * 97, cy + ry(wx, wz, sin, cos) * 97 + 4, 13, true, i == 2 ? TEXT : DIM);
		}
		for (Subway.Gate g : Subway.gates()) {
			float dx = (float) (g.x() - px), dz = (float) (g.z() - pz);
			if (dx * dx + dz * dz < (range - 4) * (range - 4)) {
				Transit.mark(d, g.line(), cx + rx(dx, dz, sin, cos) * r / range, cy + ry(dx, dz, sin, cos) * r / range);
			}
		}
		BlockPos shop = below ? null : CityPlan.anvil(px, pz);
		if (shop != null) {
			float dx = (float) (shop.getX() + 0.5 - px), dz = (float) (shop.getZ() + 0.5 - pz);
			if (dx * dx + dz * dz < (range - 4) * (range - 4)) {
				d.icon(icon("workshop"), cx + rx(dx, dz, sin, cos) * r / range - 7, cy + ry(dx, dz, sin, cos) * r / range - 7, 14, TEXT);
			}
		}
		BlockPos spot = below ? null : CityPlan.fishing(px, pz);
		if (spot != null) {
			float dx = (float) (spot.getX() + 0.5 - px), dz = (float) (spot.getZ() + 0.5 - pz);
			if (dx * dx + dz * dz < (range - 4) * (range - 4)) {
				d.icon(icon("fish"), cx + rx(dx, dz, sin, cos) * r / range - 9, cy + ry(dx, dz, sin, cos) * r / range - 9, 18, TEXT);
			}
		}
		if (Siege.on()) {
			// 멀면 원의 가장자리에 걸어 둔다
			float dx = (float) (Siege.site().x - px), dz = (float) (Siege.site().z - pz), k = (float) Math.min(1, (range - 4) / Math.max(1, Math.hypot(dx, dz)));
			d.icon(icon("warn"), cx + rx(dx, dz, sin, cos) * k * r / range - 8, cy + ry(dx, dz, sin, cos) * k * r / range - 8, 16, HP);
		}
		if (Prey.on()) {
			float dx = (float) (Prey.site().x - px), dz = (float) (Prey.site().z - pz), k = (float) Math.min(1, (range - 4) / Math.max(1, Math.hypot(dx, dz)));
			d.icon(icon("warn"), cx + rx(dx, dz, sin, cos) * k * r / range - 7, cy + ry(dx, dz, sin, cos) * k * r / range - 7, 14, HEAT);
		}
		if (!below) {
			float dx = (float) (Dock.HORN.getX() + 0.5 - px), dz = (float) (Dock.HORN.getZ() + 0.5 - pz);
			if (dx * dx + dz * dz < (range - 4) * (range - 4)) {
				d.icon(icon("warn"), cx + rx(dx, dz, sin, cos) * r / range - 7, cy + ry(dx, dz, sin, cos) * r / range - 7, 14, HEAT);
			}
		}
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> e != p && e.isAlive())) {
			float dx = (float) (e.getX() - px), dz = (float) (e.getZ() - pz);
			// 땅 위와 땅속은 서로 보이지 않는다
			if (dx * dx + dz * dz < range * range && Math.abs(e.getY() - p.getY()) < 16) {
				d.icon(icon("dot"), cx + rx(dx, dz, sin, cos) * r / range - 5, cy + ry(dx, dz, sin, cos) * r / range - 5, 10, e instanceof Player ? MP : e instanceof TrainingTarget ? HEAT : HP);
			}
		}
		for (Packets.Mate m : ClientState.crew) {
			// 멀리 있는 파티원은 가장자리에 붙인다
			float dx = (float) (m.x() - px), dz = (float) (m.z() - pz), far = Mth.sqrt(dx * dx + dz * dz);
			if (m.online() && !m.id().equals(p.getUUID()) && far > range) {
				d.icon(icon("dot"), cx + rx(dx, dz, sin, cos) / far * r - 5, cy + ry(dx, dz, sin, cos) / far * r - 5, 10, MP);
			}
		}
		boolean in = ClientState.raid.in();
		for (int i = 0; in && i < ClientState.site().exits().size(); i++) {
			if ((ClientState.raid.exits() & 1 << i) != 0) {
				Vec3 at = ClientState.site().exits().get(i).at();
				float dx = (float) (at.x - px), dz = (float) (at.z - pz), k = Math.min(1, range / Math.max(1, Mth.sqrt(dx * dx + dz * dz)));
				d.icon(icon("diamond"), cx + rx(dx, dz, sin, cos) * k * r / range - 6, cy + ry(dx, dz, sin, cos) * k * r / range - 6, 12, MP);
			}
		}
		for (kr.rift.world.Site site : kr.rift.world.Site.all()) {
			float dx = (float) (site.mouth().x - px), dz = (float) (site.mouth().z - pz);
			if (!below && !in && dx * dx + dz * dz < (range - 4) * (range - 4)) {
				d.icon(icon("warn"), cx + rx(dx, dz, sin, cos) * r / range - 7, cy + ry(dx, dz, sin, cos) * r / range - 7, 14, HEAT);
			}
		}
		Goal.Spot to = in ? null : Alerts.target(p);
		if (to == null && !in && ClientState.mail.tracked() == null && ClientState.route.now == null && ClientState.now.goalMax() > 0 && ClientState.now.goalKind() == Nest.GO) {
			to = new Goal.Spot(Nest.CENTER.x, Nest.CENTER.y, Nest.CENTER.z);
		}
		if (to != null) {
			// 목표가 멀면 원 가장자리에 붙여 방향만 알린다
			float dx = (float) (to.x() - px), dz = (float) (to.z() - pz), k = Math.min(1, range / Math.max(1, Mth.sqrt(dx * dx + dz * dz)));
			d.icon(icon("objective"), cx + rx(dx, dz, sin, cos) * k * r / range - 7, cy + ry(dx, dz, sin, cos) * k * r / range - 7, 14, HEAT);
		}
		if (!in && ClientState.pin != null) {
			float dx = (float) (ClientState.pin.x() - px), dz = (float) (ClientState.pin.z() - pz), k = Math.min(1, range / Math.max(1, Mth.sqrt(dx * dx + dz * dz)));
			d.icon(icon("pin"), cx + rx(dx, dz, sin, cos) * k * r / range - 7, cy + ry(dx, dz, sin, cos) * k * r / range - 12, 14, HEAT);
		}
		d.icon(icon("arrow"), cx - 7, cy - 7, 14, TEXT);
	}

	/** 레이더 아래에 다른 파티원의 체력과 거리. */
	private static void mates(Draw d, LocalPlayer p) {
		float x = 40, y = 250;
		for (Packets.Mate m : ClientState.crew) {
			if (m.id().equals(p.getUUID())) {
				continue;
			}
			d.text(Alerts.clip(d, m.name(), 13, 100), x, y, 13, true, m.online() ? TEXT : DIM);
			double far = Math.hypot(m.x() - p.getX(), m.z() - p.getZ());
			d.right(!m.online() ? "끊김" : m.hp() <= 0 ? "쓰러짐" : far < 1000 ? Math.round(far) + "m" : String.format("%.1fkm", far / 1000), x + 152, y, 12, false, m.online() && m.hp() <= 0 ? HP : DIM);
			d.fill(x, y + 6, x + 152, y + 10, TRACK);
			d.fill(x, y + 6, x + 152 * Math.clamp(m.hp() / (float) m.max(), 0, 1), y + 10, m.hp() < m.max() * 0.3F ? HP : MP);
			y += 31;
		}
	}

	/** 바라보는 쪽이 위로 오게 돌린다. */
	private static float rx(float dx, float dz, float sin, float cos) {
		return -dx * cos - dz * sin;
	}

	private static float ry(float dx, float dz, float sin, float cos) {
		return dx * sin - dz * cos;
	}

	/** 싸우는 중이면 침식 거리나 훈련의 목표를, 아니면 띄워 둔 의뢰를 보인다. */
	private static void objective(Draw d, LocalPlayer p, Packets.State s) {
		if (ClientState.raid.in()) {
			Escape.objective(d, p);
			return;
		}
		if (Siege.objective(d, p)) {
			return;
		}
		boolean busy = s.goalMax() > 0 && s.goalKind() != Nest.GO;
		if ((!busy || ClientState.route.now != null) && Alerts.objective(d, p) || s.goalMax() == 0) {
			return;
		}
		if (!busy) {
			Alerts.lines(d, "침식 거리로 이동", s.goal() + "m · 침식 " + s.stage() + "단계", HEAT);
			return;
		}
		boolean done = s.goal() >= s.goalMax();
		if (s.goalKind() == Nest.BOSS && !done) {
			String name = Minecraft.getInstance().level.getEntitiesOfClass(Boss.class, p.getBoundingBox().inflate(64)).stream().map(b -> b.getDisplayName().getString()).findFirst().orElse("교차로의 거인");
			Alerts.lines(d, name + " 쓰러뜨리기", "침식 " + s.stage() + "단계", HEAT);
			return;
		}
		Alerts.lines(d, GOALS[s.goalKind()][done ? 1 : 0], s.goalKind() == Nest.CLEARED ? "침식 " + s.stage() + "단계가 열렸다" : s.goal() + " / " + s.goalMax() + (s.goalKind() == 0 ? "" : " · 침식 " + s.stage() + "단계"), done ? MP : HEAT);
	}

	private static void skills(Draw d, Packets.State s) {
		float size = 34, gap = 18, x = W - 40 - 6 * size - 5 * gap, y = H - 152;
		for (int i = 0; i < 6; i++, x += size + gap) {
			Skill k = Skill.values()[i];
			int cd = s.cooldown()[i];
			boolean ready = cd == 0 && s.mana() >= k.mana && (k != Skill.BURST || s.overload() >= Fighter.BURST_MIN);
			int on = k == Skill.BURST ? HEAT : TEXT;
			if (cd > 0) {
				float f = 1 - (cd - partial) / ClientState.stats.cooldown(k);
				d.icon(SKILL_ICONS[i], x, y, size, FAINT);
				d.iconFrom(SKILL_ICONS[i], x, y, size, 1 - Math.clamp(f, 0, 1), DIM);      // 아래에서부터 차오른다
				d.center(cd >= 20 ? String.valueOf((cd + 19) / 20) : String.format("%.1f", cd / 20F), x + size / 2, y + 23, 16, true, TEXT);
			} else {
				d.icon(SKILL_ICONS[i], x, y, size, ready ? on : FAINT);
			}
			d.center(Keys.SKILLS[i].getTranslatedKeyMessage().getString().toUpperCase(), x + size / 2, y + size + 16, 13, true, ready ? DIM : FAINT);
		}
	}

	/** 운전 중: 속도와 가속만 남긴다. */
	private static void drive(Draw d, Vehicle v, Packets.State s) {
		float right = W - 40, y = H - 62;
		int kmh = Math.round(Math.abs(v.speed) * 72);
		float w = d.right("km/h", right, y, 16, false, DIM);
		d.right(String.valueOf(kmh), right - w - 8, y, 40, true, v.boosting() ? MP : TEXT);
		d.fill(right - 200, y + 12, right, y + 16, TRACK);
		d.fill(right - 200, y + 12, right - 200 + 200 * Math.min(1, Math.abs(v.speed) / (v.ride.top * 1.35F)), y + 16, v.boosting() ? MP : TEXT);
		d.text(v.ride.ko, right - 200, y, 14, true, DIM);
		int cd = s.cooldown()[Skill.DASH.ordinal()];
		boolean ready = cd == 0 && s.mana() >= Skill.DASH.mana;
		String[][] keys = {{key(Keys.SKILLS[0]), "가속"}, {key(Minecraft.getInstance().options.keyJump), "제동"}, {key(Minecraft.getInstance().options.keyShift), "내리기"}};
		float x = right;
		for (int i = 2; i >= 0; i--) {
			int c = i == 0 && !ready ? FAINT : DIM;
			x -= d.right(keys[i][1], x, y + 40, 13, false, c) + 6;
			x -= d.right(keys[i][0], x, y + 40, 13, true, i == 0 && ready ? TEXT : c) + 18;
		}
	}

	static String key(net.minecraft.client.KeyMapping k) {
		// 마우스 단추는 언어 설정과 상관없이 짧게 적는다
		String save = k.saveString();
		if (save.startsWith("key.mouse.")) {
			return save.endsWith("left") ? "좌클릭" : save.endsWith("right") ? "우클릭" : save.endsWith("middle") ? "휠클릭" : "마우스 " + save.substring(10);
		}
		String n = k.getTranslatedKeyMessage().getString();
		return n.length() == 1 ? n.toUpperCase() : n;
	}

	/** 손이 닿는 물건 앞에서 무엇을 누르면 되는지 알린다. */
	private static void prompt(Draw d, Minecraft mc) {
		if (ClientState.tipLeft == 0 && ClientState.saidLeft == 0 && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e && e.getEntity() instanceof kr.rift.street.Person p) {
			hint(d, key(mc.options.keyUse), p.named() ? kr.rift.street.Cast.of(p.kind()).ko() + "에게 말 걸기" : "말 걸기");
			return;
		}
		if (ClientState.tipLeft > 0 || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h) || h.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
			return;
		}
		if (kr.rift.craft.Workshop.opens(mc.level.getBlockState(h.getBlockPos()))) {
			hint(d, key(mc.options.keyUse), "공방에서 만들기");
		} else if (mc.level.getBlockState(h.getBlockPos()).is(kr.rift.block.RiftBlocks.get("fish_box"))) {
			hint(d, key(mc.options.keyUse), kr.rift.client.fx.Rods.mine() != null ? "낚시 접기" : "낚시하기");
		} else if (mc.level.getBlockState(h.getBlockPos()).is(kr.rift.block.RiftBlocks.get("dock_horn"))) {
			hint(d, key(mc.options.keyUse), "경적을 울려 좌초선 깨우기");
		} else {
			var s = mc.level.getBlockState(h.getBlockPos());
			boolean mine = ClientState.den.flat >= 0 && kr.rift.world.Flats.at(mc.player.position()) == ClientState.den.flat;
			String t = kr.rift.home.Home.is(s, "home_phone") ? "인터폰 누르기" : kr.rift.home.Home.is(s, "home_door", "home_door_top") ? "밖으로 나가기" : !mine ? null
				: kr.rift.home.Home.is(s, "home_rack", "home_rack_side") ? "장비 보관하고 진열하기" : kr.rift.home.Home.is(s, "home_bed", "home_bed_side") ? ClientState.den.wake ? "쉬기 · 일어날 곳을 도심으로" : "쉬기 · 일어날 곳을 집으로" : null;
			if (t != null) {
				hint(d, key(mc.options.keyUse), t);
			}
		}
	}

	static void hint(Draw d, String key, String text) {
		float kw = d.width(key, 13, true) + 14, w = kw + 9 + d.width(text, 15, true), x = W / 2F - w / 2, y = H - 166;
		d.panel(x, y, kw, 22, 3, 0xB0182028, 0xB0182028, 0xA0B8C8D4);
		d.center(key, x + kw / 2, y + 15.5F, 13, true, TEXT);
		d.text(text, x + kw + 9, y + 16, 15, true, TEXT);
	}

	/** 거리에서 들은 말. 이름 한 줄, 말 한 줄이다. */
	private static void said(Draw d) {
		float left = ClientState.saidLeft - partial;
		if (left <= 0) {
			return;
		}
		float a = Math.min(1, left / 10);
		Packets.Say s = ClientState.said;
		String more = s.chat() < 0 ? "" : key(Keys.MESSENGER) + "  대화 이어서 보기";
		float w = Math.max(d.width(s.text(), 16, false), d.width(s.who(), 13, true) + 30 + d.width(more, 13, false)) + 36, x = W / 2F - w / 2, y = H - 236;
		d.panel(x, y, w, 58, 4, fade(0xC8141B22, a), fade(0xC80F151B, a), fade(0x60A8BAC4, a));
		d.fill(x, y + 10, x + 2, y + 48, fade(MP, a));
		d.text(s.who(), x + 18, y + 22, 13, true, fade(MP, a));
		if (!more.isEmpty()) {
			d.right(more, x + w - 18, y + 22, 13, false, fade(DIM, a));
		}
		d.text(s.text(), x + 18, y + 44, 16, false, fade(TEXT, a));
	}

	private static int fade(int c, float a) {
		return Math.round((c >>> 24) * a) << 24 | c & 0xFFFFFF;
	}

	private static void tip(Draw d) {
		if (ClientState.tipLeft > 0) {
			int a = Math.round(255 * Math.min(1, (ClientState.tipLeft - partial) / 12));
			d.center(ClientState.tip, W / 2F, H - 150, 15, true, Math.max(a, 0) << 24 | TEXT & 0xFFFFFF);
		}
	}

	/** 레벨이 올랐을 때. 가운데 아래에서 가는 줄이 벌어지고 잠시 뒤 사라진다. */
	private static void level(Draw d) {
		float left = ClientState.levelled - partial;
		if (left <= 0) {
			return;
		}
		float in = Math.clamp((110 - left) / 8, 0, 1), out = Math.clamp(left / 14, 0, 1), open = 1 - (1 - in) * (1 - in), y = H - 212;
		int a = Math.round(255 * in * out);
		int level = Training.mine.level(), points = Training.mine.points();
		d.center("레벨 " + level, W / 2F, y, 28, true, a << 24 | TEXT & 0xFFFFFF);
		d.fill(W / 2F - 130 * open, y + 11, W / 2F + 130 * open, y + 12.5F, Math.round(a * 0.8F) << 24 | MP & 0xFFFFFF);
		String key = Keys.GROW.getTranslatedKeyMessage().getString().toUpperCase();
		d.center(points > 0 ? "스킬 점수 " + points + "점 · " + key + " 키로 쓰기" : "체력과 마나가 가득 찼습니다", W / 2F, y + 33, 14, false, a * 9 / 10 << 24 | TEXT & 0xFFFFFF);
	}

	/** 빠를수록 화면 가장자리에 흰 줄이 스친다. */
	private static void streaks(Draw d, LocalPlayer p) {
		Vehicle v = p.getVehicle() instanceof Vehicle x ? x : null;
		double speed = v != null ? Math.abs(v.speed) - 0.55 : p.getDeltaMovement().length() - 0.75;
		if (speed <= 0) {
			return;
		}
		float power = (float) Math.min(1, speed * 1.4);
		java.util.Random r = new java.util.Random();
		for (int i = 0; i < 26; i++) {
			// 줄마다 다른 박자로 바깥으로 흘러간다
			r.setSeed(i * 7919L + (long) ((p.tickCount + partial) / 5 + i * 0.37F) * 31);
			float t = ((p.tickCount + partial) / 5 + i * 0.37F) % 1, a = (float) (r.nextFloat() * Math.PI * 2);
			float from = 0.82F + r.nextFloat() * 0.3F + t * 0.35F, len = 0.1F + r.nextFloat() * 0.14F;
			float cx = Mth.cos(a), cy = Mth.sin(a);
			float x0 = W / 2F + cx * from * W / 2F, y0 = H / 2F + cy * from * H / 2F * 1.15F, x1 = W / 2F + cx * (from + len) * W / 2F, y1 = H / 2F + cy * (from + len) * H / 2F * 1.15F;
			d.ray(x0, y0, x1, y1, 1.4F, Math.round(120 * power * Mth.sin(t * Mth.PI)) << 24 | 0xF2F8FA);
		}
	}

	private static void weapons(Draw d, LocalPlayer p, Packets.State s) {
		int sel = p.getInventory().getSelectedSlot();
		if (p.getMainHandItem().is(RiftItems.get(ClientState.stats.gun.item))) {
			float right = W - 40, y = H - 184;
			if (s.reload() > 0) {
				d.right("장전 중", right, y, 16, true, DIM);
				d.fill(right - 110, y + 8, right, y + 11, TRACK);
				d.fill(right - 110, y + 8, right - 110 * (s.reload() - partial) / ClientState.stats.reload(), y + 11, TEXT);
			} else {
				float w = d.right("/ " + s.reserve() / ClientState.stats.gun.cost, right, y, 16, false, DIM);
				d.right(String.valueOf(s.mag()), right - w - 7, y, 32, true, s.mag() * 4 <= ClientState.stats.mag() ? HP : TEXT);
			}
		}
		float size = 38, gap = 24, x = W - 40 - 4 * size - 3 * gap, y = H - 82;
		// 지닌 소모품은 무기 칸 왼쪽에. 없는 것은 자리도 차지하지 않는다
		float gx = x - 34;
		for (int i = Keys.GOODS.length - 1; i >= 0; i--) {
			int n = ClientState.purse.count(Market.Good.values()[i]);
			if (n > 0) {
				gx -= 28;
				d.icon(GOOD_ICONS[i], gx, y + 8, 28, DIM);
				d.text(String.valueOf(n), gx + 27, y + 16, 12, true, TEXT);
				d.center(key(Keys.GOODS[i]), gx + 14, y + size + 20, 13, true, DIM);
				gx -= 22;
			}
		}
		for (int i = 0; i < 4; i++, x += size + gap) {
			ItemStack st = p.getInventory().getItem(i);
			String name = RiftItems.WEAPONS.stream().filter(n -> st.is(RiftItems.get(n))).findFirst().orElse(null);
			boolean on = i == sel;
			if (name != null) {
				d.icon(icon("slot_" + name), x, y, size, on ? TEXT : 0x80C3CBD1);
			}
			d.fill(x, y + size + 3, x + size, y + size + (on ? 5.5F : 4), on ? MP : FAINT);
			d.center(String.valueOf(i + 1), x + size / 2, y + size + 20, 13, true, on ? TEXT : DIM);
		}
	}

	/** 저격 조준경. 아래로 내려간 눈금은 거리 어림용이고, 가운데는 비워 과녁을 가리지 않는다. */
	private static void scope(Draw d) {
		float s = 820, x = (W - s) / 2F, y = (H - s) / 2F, cx = W / 2F, cy = H / 2F;
		d.image(icon("scope"), x, y, s, s, 0xFFFFFFFF);
		d.fill(-400, -400, x, H + 400, 0xF70A0E12);
		d.fill(x + s, -400, W + 400, H + 400, 0xF70A0E12);
		int c = 0xD0D6EEF0;
		d.fill(cx - 300, cy - 0.7F, cx - 16, cy + 0.7F, c);
		d.fill(cx + 16, cy - 0.7F, cx + 300, cy + 0.7F, c);
		d.fill(cx - 0.7F, cy + 16, cx + 0.7F, cy + 300, c);
		for (int i = 1; i <= 6; i++) {
			float w = i % 2 == 0 ? 12 : 7;
			d.fill(cx - w, cy + i * 40 - 0.7F, cx + w, cy + i * 40 + 0.7F, c);
			d.fill(cx - i * 40 - 0.7F, cy - w / 2, cx - i * 40 + 0.7F, cy + w / 2, c);
			d.fill(cx + i * 40 - 0.7F, cy - w / 2, cx + i * 40 + 0.7F, cy + w / 2, c);
		}
		d.fill(cx - 1.4F, cy - 1.4F, cx + 1.4F, cy + 1.4F, MP);
	}

	static void crosshair(Draw d) {
		float cx = W / 2F, cy = H / 2F, g = 6 + ClientState.spread, l = 7;
		int c = 0xE6F4F8F8;
		if (ClientState.scope > 0.5F) {
			scope(d);
		} else {
		d.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
		d.fill(cx - g - l, cy - 0.8F, cx - g, cy + 0.8F, c);
		d.fill(cx + g, cy - 0.8F, cx + g + l, cy + 0.8F, c);
		d.fill(cx - 0.8F, cy + g, cx + 0.8F, cy + g + l, c);
		}
		if (ClientState.hitMark > 0) {
			float a = 9 + (6 - ClientState.hitMark) * 0.8F, b = a + 8;
			// 처치 주황, 약점 청록, 치명타 노랑, 막힘 흐린 회색
			int k = ClientState.hitKind, hc = k < 0 ? HEAT : k == 2 ? MP : k == 3 ? 0x90A8B0B6 : k == 4 ? 0xFFFFD98A : 0xFFFFFFFF;
			for (int sx = -1; sx <= 1; sx += 2) {
				for (int sy = -1; sy <= 1; sy += 2) {
					d.line(cx + sx * a, cy + sy * a, cx + sx * b, cy + sy * b, k < 0 || k == 2 || k == 4 ? 2.6F : 1.8F, hc);
				}
			}
		}
	}

	private Hud() {
	}
}
