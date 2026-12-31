package kr.rift.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import kr.rift.world.Places;

/** 한 사람과 주고받은 대화와, 그 사람에게 받은 의뢰. */
public final class Job {
	public static final int NONE = 0, OFFER = 1, ACTIVE = 2, LOG = 40;

	/** place: 지도를 붙인 메시지면 장소. */
	public record Msg(boolean mine, String text, long at, boolean map) {
		static final Codec<Msg> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.fieldOf("mine").forGetter(Msg::mine), Codec.STRING.fieldOf("text").forGetter(Msg::text), Codec.LONG.fieldOf("at").forGetter(Msg::at),
			Codec.BOOL.optionalFieldOf("map", false).forGetter(Msg::map)).apply(i, Msg::new));
	}

	private static final Codec<Places.Place> PLACE = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("name").forGetter(Places.Place::name), Codec.INT.fieldOf("x").forGetter(Places.Place::x), Codec.INT.fieldOf("y").forGetter(Places.Place::y), Codec.INT.fieldOf("z").forGetter(Places.Place::z)).apply(i, Places.Place::new));
	static final Codec<Job> CODEC = RecordCodecBuilder.create(i -> i.group(
		Msg.CODEC.listOf().fieldOf("log").forGetter(j -> List.copyOf(j.log)),
		Msg.CODEC.listOf().fieldOf("coming").forGetter(j -> List.copyOf(j.coming)),
		Codec.INT.fieldOf("unread").forGetter(j -> j.unread),
		Codec.INT.fieldOf("trust").forGetter(j -> j.trust),
		Codec.INT.fieldOf("wait").forGetter(j -> j.wait),
		Codec.STRING.fieldOf("chapter").forGetter(j -> j.chapter),
		Codec.INT.fieldOf("phase").forGetter(j -> j.phase),
		PLACE.optionalFieldOf("place", new Places.Place("", 0, 0, 0)).forGetter(j -> j.place),
		Codec.INT.fieldOf("asked").forGetter(j -> j.asked),
		Codec.INT.fieldOf("step").forGetter(j -> j.step),
		Codec.INT.fieldOf("count").forGetter(j -> j.count)).apply(i, Job::new));

	public final List<Msg> log = new ArrayList<>();
	/** 아직 도착하지 않은 메시지. 사람이 치는 속도로 하나씩 온다. */
	public final List<Msg> coming = new ArrayList<>();
	/** wait: 다음 연락까지 남은 틱. asked: 이미 물어본 질문. count: 이번 단계에서 한 만큼(SCAN 은 자리별 비트). */
	public int unread, trust, wait, phase, asked, step, count;
	public String chapter = "";
	public Places.Place place = new Places.Place("", 0, 0, 0);

	private Mission made;
	private Chapter madeOf;
	private Places.Place madeAt;

	Job() {
	}

	private Job(List<Msg> log, List<Msg> coming, int unread, int trust, int wait, String chapter, int phase, Places.Place place, int asked, int step, int count) {
		this.log.addAll(log);
		this.coming.addAll(coming);
		this.unread = unread;
		this.trust = trust;
		this.wait = wait;
		// 대본이 바뀌어 사라진 의뢰는 없던 일로 한다
		boolean known = Script.get(chapter) != null && step < Script.get(chapter).mission(place).goals().size();
		this.chapter = known ? chapter : "";
		this.phase = known ? phase : NONE;
		this.place = place;
		this.asked = asked;
		this.step = known ? step : 0;
		this.count = count;
	}

	public Chapter script() {
		return Script.get(chapter);
	}

	public Mission mission() {
		if (phase == NONE) {
			return null;
		}
		// 매 틱 묻기 때문에 대본이나 장소가 바뀔 때만 새로 만든다
		if (made == null || madeOf != script() || !madeAt.equals(place)) {
			madeOf = script();
			madeAt = place;
			made = madeOf.mission(place);
		}
		return made;
	}

	/** 지금 해야 할 단계. 아직 안 받았거나 의뢰가 없으면 null. */
	public Goal goal() {
		return phase == ACTIVE ? mission().goals().get(step) : null;
	}

	/** 신뢰 단계 0~5. 네 번 도울 때마다 오른다. */
	public static int rank(int trust) {
		return Math.min(5, trust / 4);
	}

	/** 지금 고를 수 있는 말. 상대가 아직 쓰는 중이면 없다. */
	public List<Reply> replies() {
		List<Reply> out = new ArrayList<>();
		if (phase == NONE || !coming.isEmpty()) {
			return out;
		}
		Chapter c = script();
		if (phase == OFFER) {
			out.add(new Reply(Reply.ACCEPT, 0, c.accept()));
			for (int i = 0; i < c.questions().size(); i++) {
				if ((asked & 1 << i) == 0) {
					out.add(new Reply(Reply.ASK, i, c.questions().get(i).me()));
				}
			}
			if (c.errand()) {
				out.add(new Reply(Reply.DECLINE, 0, "이번엔 어렵겠어요."));
			}
		} else if (goal().type() == Goal.Type.TALK) {
			for (int i = 0; i < c.reports().size(); i++) {
				out.add(new Reply(Reply.REPORT, i, c.reports().get(i).me()));
			}
		}
		return out;
	}

	public record Reply(int kind, int index, String text) {
		static final int ACCEPT = 0, ASK = 1, DECLINE = 2, REPORT = 3;
	}
}
