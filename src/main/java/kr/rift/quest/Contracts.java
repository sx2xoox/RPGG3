package kr.rift.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.mob.RiftMob;
import kr.rift.ride.Garage;
import kr.rift.shop.Market;
import kr.rift.shop.Shop;
import kr.rift.ride.Ride;
import kr.rift.net.Packets;
import kr.rift.world.CityGenerator;
import kr.rift.world.Nest;
import kr.rift.world.Places;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 의뢰의 서버 쪽 처리: 연락 보내기, 답장, 진행, 보상. */
public final class Contracts {
	/** 메신저 동작. index 는 답장 번호. */
	public static final int REPLY = 0, READ = 1, TRACK = 2;
	/** 표시된 자리에 머물러야 하는 시간(틱)과 거리. */
	public static final int HOLD = 50;
	public static final double REACH = 2.6;
	private static final double ARRIVE = 16;
	private static final int TYPING = 26, FIRST = 80, AGAIN = 900, DECLINED = 1800, OPEN = 2;

	private static final AttachmentType<Journal> JOURNAL = AttachmentRegistry.create(Rift.id("journal"), b -> b.persistent(Journal.CODEC).copyOnDeath().initializer(Journal::new));
	/** 저장하지 않는 값: 머문 시간과, 다음 메시지까지 남은 틱. */
	private static final Map<UUID, int[]> LIVE = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Note.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.contact(), p.index()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> sync(h.player));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> LIVE.remove(h.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.overworld().getChunkSource().getGenerator() instanceof CityGenerator) {
				s.getPlayerList().getPlayers().forEach(Contracts::tick);
				Scenes.tick(s.overworld());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> Scenes.clear());
	}

	public static Journal of(ServerPlayer p) {
		return p.getAttachedOrCreate(JOURNAL);
	}

	/** 지금 머물고 있는 정도, 0~HOLD. */
	public static int hold(ServerPlayer p) {
		return live(p)[0];
	}

	private static int[] live(ServerPlayer p) {
		return LIVE.computeIfAbsent(p.getUUID(), k -> new int[] {0, FIRST});
	}

	private static void sync(ServerPlayer p) {
		Journal j = of(p);
		p.setAttached(JOURNAL, j);
		if (ServerPlayNetworking.canSend(p, Packets.Mail.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Mail(Packets.still(Journal.CODEC, j)));
		}
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator();
	}

	private static void tick(ServerPlayer p) {
		Journal j = of(p);
		int[] live = live(p);
		boolean changed = false;
		for (Job job : j.jobs.values()) {
			job.wait = Math.max(0, job.wait - 1);
		}
		if (--live[1] <= 0) {
			live[1] = TYPING;
			changed = deliver(p, j) || invite(p, j);
		}
		int hold = 0;
		for (Contact c : List.copyOf(j.jobs.keySet())) {
			Job job = j.jobs.get(c);
			Goal g = job.goal();
			if (g == null || !fights(p) || p.level() != p.level().getServer().overworld()) {
				continue;
			}
			if (g.type() == Goal.Type.GO && g.at().far(p.getX(), p.getZ()) < ARRIVE) {
				next(job);
				changed = true;
			} else if (g.type() == Goal.Type.SCAN) {
				int near = nearest(g, job.count, p.getX(), p.getZ());
				Goal.Spot s = g.points().get(near);
				if (s.far(p.getX(), p.getZ()) < REACH && Math.abs(p.getY() - s.y()) < 3) {
					hold = live[0] + 1;
					if (hold >= HOLD) {
						hold = 0;
						job.count |= 1 << near;
						if (Integer.bitCount(job.count) >= g.count()) {
							next(job);
						}
						changed = true;
					}
				}
			}
		}
		live[0] = hold;
		if (changed) {
			sync(p);
		}
	}

	/** 아직 안 들른 자리 중 가장 가까운 것. */
	public static int nearest(Goal g, int done, double x, double z) {
		int best = -1;
		for (int i = 0; i < g.points().size(); i++) {
			if ((done & 1 << i) == 0 && (best < 0 || g.points().get(i).far(x, z) < g.points().get(best).far(x, z))) {
				best = i;
			}
		}
		return Math.max(0, best);
	}

	private static void next(Job job) {
		job.step++;
		job.count = 0;
	}

	/** 사람마다 밀린 메시지를 하나씩 도착시킨다. */
	private static boolean deliver(ServerPlayer p, Journal j) {
		boolean any = false;
		for (var e : j.jobs.entrySet()) {
			Job job = e.getValue();
			if (job.coming.isEmpty()) {
				continue;
			}
			Job.Msg m = job.coming.removeFirst();
			write(job, new Job.Msg(false, m.text(), System.currentTimeMillis(), m.map()));
			job.unread++;
			any = true;
			if (ServerPlayNetworking.canSend(p, Packets.Ping.TYPE)) {
				ServerPlayNetworking.send(p, new Packets.Ping(e.getKey().ordinal(), m.text()));
			}
		}
		return any;
	}

	/** 상황실이 의뢰와 상관없이 보내는 급한 소식. 차례를 기다리지 않고 바로 뜬다. */
	public static void notice(ServerPlayer p, String text) {
		Job job = p.getAttachedOrCreate(JOURNAL).jobs.get(Contact.HQ);
		if (job != null) {
			write(job, new Job.Msg(false, text, System.currentTimeMillis(), false));
			job.unread++;
			sync(p);
		}
		if (ServerPlayNetworking.canSend(p, Packets.Ping.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Ping(Contact.HQ.ordinal(), text));
		}
	}

	private static void write(Job job, Job.Msg m) {
		job.log.add(m);
		while (job.log.size() > Job.LOG) {
			job.log.removeFirst();
		}
	}

	private static void say(Job job, List<String> lines, int map) {
		for (int i = 0; i < lines.size(); i++) {
			job.coming.add(new Job.Msg(false, job.script().fill(lines.get(i), job.place), 0, i == map));
		}
	}

	/** 새 연락을 한 건 보낸다. 이야기가 먼저고, 답을 기다리는 부탁이 쌓이지 않게 한다. */
	private static boolean invite(ServerPlayer p, Journal j) {
		if (!fights(p)) {
			return false;
		}
		long open = j.jobs.values().stream().filter(o -> o.phase == Job.OFFER).count();
		for (Contact c : Contact.values()) {
			Job job = j.jobs.get(c);
			if (job != null && (job.phase != Job.NONE || job.wait > 0 || !job.coming.isEmpty())) {
				continue;
			}
			Chapter pick = pick(p, j, c, open < OPEN);
			if (pick != null) {
				offer(p, j, pick);
				return true;
			}
		}
		return false;
	}

	/** 이 사람이 지금 꺼낼 부탁. 없으면 null. */
	private static Chapter pick(ServerPlayer p, Journal j, Contact c, boolean errand) {
		int stage = Armory.of(p).stage;
		Job job = j.jobs.get(c);
		Chapter story = Script.all().stream().filter(s -> s.from() == c && !s.errand() && !j.done.contains(s.id()) && s.stage() <= stage && j.done.containsAll(s.after())).findFirst().orElse(null);
		if (story != null || job == null || job.trust == 0 || !errand) {
			return story;
		}
		// 방금 한 부탁이 바로 또 오지 않게 한다
		List<Chapter> errands = Script.all().stream().filter(s -> s.from() == c && s.errand() && !s.id().equals(job.chapter) && j.done.containsAll(s.after())).toList();
		return errands.isEmpty() ? null : errands.get(p.getRandom().nextInt(errands.size()));
	}

	/** 거리에서 직접 만났다. 기다리지 않고 바로 부탁을 꺼낸다. 이어서 볼 대화가 있으면 true. */
	public static boolean meet(ServerPlayer p, Contact c) {
		Journal j = of(p);
		Job job = j.jobs.get(c);
		if (fights(p) && (job == null || job.phase == Job.NONE && job.coming.isEmpty())) {
			Chapter pick = pick(p, j, c, true);
			if (pick != null) {
				offer(p, j, pick);
			}
		}
		job = j.jobs.get(c);
		if (job == null) {
			return false;
		}
		// 눈앞에 있으니 첫마디는 바로 온다
		while (job.log.isEmpty() && !job.coming.isEmpty()) {
			Job.Msg m = job.coming.removeFirst();
			write(job, new Job.Msg(false, m.text(), System.currentTimeMillis(), m.map()));
			job.unread++;
		}
		sync(p);
		return job.phase != Job.NONE || !job.coming.isEmpty();
	}

	/** 이 대본으로 연락을 보낸다. */
	static void offer(ServerPlayer p, Journal j, Chapter c) {
		Job job = j.jobs.computeIfAbsent(c.from(), k -> new Job());
		job.chapter = c.id();
		job.phase = Job.OFFER;
		job.place = c.fixed() != null ? c.fixed() : Places.near(p.getX(), p.getZ(), c.kind(), new java.util.Random(p.getRandom().nextLong()));
		job.asked = job.step = job.count = 0;
		say(job, c.lines(), Math.min(1, c.lines().size() - 1));
	}

	public static void act(ServerPlayer p, int op, int contact, int index) {
		Journal j = of(p);
		Job job = contact < 0 || contact >= Contact.values().length ? null : j.jobs.get(Contact.values()[contact]);
		if (job == null) {
			return;
		}
		Contact who = Contact.values()[contact];
		switch (op) {
			case READ -> {
				if (job.unread == 0) {
					return;
				}
				job.unread = 0;
			}
			case TRACK -> j.tracked = j.tracked == who ? null : who;
			case REPLY -> {
				List<Job.Reply> can = job.replies();
				if (index < 0 || index >= can.size()) {
					return;
				}
				reply(p, j, who, job, can.get(index));
			}
			default -> {
				return;
			}
		}
		sync(p);
	}

	private static void reply(ServerPlayer p, Journal j, Contact who, Job job, Job.Reply r) {
		Chapter c = job.script();
		write(job, new Job.Msg(true, r.text(), System.currentTimeMillis(), false));
		live(p)[1] = TYPING;
		switch (r.kind()) {
			case Job.Reply.ASK -> {
				job.asked |= 1 << r.index();
				say(job, c.questions().get(r.index()).them(), -1);
			}
			case Job.Reply.DECLINE -> {
				job.coming.add(new Job.Msg(false, "괜찮아요. 다음에 부탁드릴게요.", 0, false));
				close(job, DECLINED);
			}
			case Job.Reply.ACCEPT -> {
				say(job, c.accepted(), -1);
				job.phase = Job.ACTIVE;
				if (j.tracked() == null) {
					j.tracked = who;
				}
			}
			default -> {
				say(job, c.reports().get(r.index()).them(), -1);
				say(job, c.thanks(), -1);
				reward(p, j, job);
				if (!c.errand()) {
					j.done.add(c.id());
					if (c.id().equals("mj1")) {
						Garage.give(p, Ride.BIKE);
					}
				}
				job.trust++;
				j.finished++;
				close(job, c.errand() ? AGAIN : AGAIN / 3);
				if (j.tracked == who) {
					// 맡아 둔 다른 의뢰가 있으면 이어서 띄운다
					j.tracked = j.jobs.entrySet().stream().filter(e -> e.getValue().phase == Job.ACTIVE).map(Map.Entry::getKey).findFirst().orElse(null);
				}
			}
		}
	}

	private static void close(Job job, int wait) {
		job.phase = Job.NONE;
		job.step = job.count = 0;
		job.wait = wait;
	}

	private static void reward(ServerPlayer p, Journal j, Job job) {
		Mission m = job.script().mission(job.place);
		Loadout l = Armory.of(p);
		l.shards += m.pay(l.stage, job.trust);
		Shop.pay(p, Market.fee(m.pay(l.stage, job.trust)));
		kr.rift.grow.Training.gain(p, Market.fee(m.pay(l.stage, job.trust)) / 400);
		// 넷에 한 번은 적힌 것보다 한 등급 좋은 것이 온다
		Grade g = Grade.values()[Math.min(Grade.LEGEND.ordinal(), m.crate().ordinal() + (p.getRandom().nextInt(4) == 0 ? 1 : 0))];
		Gear gear = Loot.roll(l.nextId++, l.stage, g, new java.util.Random(p.getRandom().nextLong()));
		Armory.take(p, gear);
	}

	/** 침식체가 쓰러졌다. 근처에서 같은 곳을 맡은 사람 모두의 몫으로 센다. */
	public static void killed(RiftMob m) {
		each((ServerLevel) m.level(), (p, job, g) -> {
			if (g.type() == Goal.Type.KILL && g.at().far(m.getX(), m.getZ()) < Scenes.LEAVE && p.distanceTo(m) < Scenes.LEAVE) {
				if (++job.count >= g.count()) {
					next(job);
				}
				return true;
			}
			if (g.type() == Goal.Type.WRECK && m instanceof kr.rift.mob.Wreck && p.distanceTo(m) < Scenes.LEAVE) {
				next(job);
				return true;
			}
			return false;
		});
	}

	/** 물고기를 한 마리 건졌다. */
	public static void caught(ServerPlayer who) {
		count(who, Goal.Type.FISH);
	}

	/** 배달을 하나 마쳤다. */
	public static void delivered(ServerPlayer who) {
		kr.rift.codex.Codex.note(who, "parcel");
		count(who, Goal.Type.DELIVER);
	}

	/** 공방에서 하나 만들었다. */
	public static void crafted(ServerPlayer who) {
		kr.rift.week.Weekly.note(who, "craft");
		count(who, Goal.Type.CRAFT);
	}

	private static void count(ServerPlayer who, Goal.Type type) {
		each(who.level(), (q, job, g) -> {
			if (q != who || g.type() != type) {
				return false;
			}
			if (++job.count >= g.count()) {
				next(job);
			}
			return true;
		});
	}

	/** 그곳에서 살아 나왔다. */
	public static void extracted(ServerPlayer who, kr.rift.world.Site site) {
		kr.rift.codex.Codex.note(who, "raid." + site.id());
		each(who.level(), (q, job, g) -> {
			if (q == who && g.type() == Goal.Type.RUIN && g.look().equals(site.id())) {
				next(job);
				return true;
			}
			return false;
		});
	}

	/** 침식 거리를 정리한 사람들. */
	public static void cleared(List<ServerPlayer> who) {
		for (ServerPlayer p : who) {
			each(p.level(), (q, job, g) -> {
				if (q == p && g.type() == Goal.Type.NEST) {
					next(job);
					return true;
				}
				return false;
			});
		}
	}

	interface Step {
		boolean run(ServerPlayer p, Job job, Goal g);
	}

	/** 진행 중인 모든 의뢰에 대해. 바뀐 사람에게는 새로 보내 준다. */
	static void each(ServerLevel level, Step s) {
		for (ServerPlayer p : level.players()) {
			if (!fights(p)) {
				continue;
			}
			boolean changed = false;
			for (Job job : new ArrayList<>(of(p).jobs.values())) {
				Goal g = job.goal();
				changed |= g != null && s.run(p, job, g);
			}
			if (changed) {
				sync(p);
			}
		}
	}

	private Contracts() {
	}
}
