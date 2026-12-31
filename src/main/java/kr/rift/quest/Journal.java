package kr.rift.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 한 사람의 메신저 전체. 월드에 저장된다. */
public final class Journal {
	public static final Codec<Journal> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Job.CODEC).fieldOf("jobs").forGetter(j -> {
			Map<String, Job> m = new java.util.LinkedHashMap<>();
			j.jobs.forEach((c, job) -> m.put(c.name(), job));
			return m;
		}),
		Codec.STRING.listOf().fieldOf("done").forGetter(j -> List.copyOf(j.done)),
		Codec.STRING.fieldOf("tracked").forGetter(j -> j.tracked == null ? "" : j.tracked.name()),
		Codec.INT.fieldOf("finished").forGetter(j -> j.finished)).apply(i, Journal::new));

	/** 한 번이라도 연락이 온 사람만 들어 있다. */
	public final Map<Contact, Job> jobs = new EnumMap<>(Contact.class);
	/** 끝낸 이야기. */
	public final Set<String> done = new LinkedHashSet<>();
	/** 화면에 띄워 둔 의뢰의 주인. 없으면 null. */
	public Contact tracked;
	public int finished;

	public Journal() {
	}

	private Journal(Map<String, Job> jobs, List<String> done, String tracked, int finished) {
		jobs.forEach((name, job) -> Arrays.stream(Contact.values()).filter(c -> c.name().equals(name)).forEach(c -> this.jobs.put(c, job)));
		this.done.addAll(done);
		this.tracked = this.jobs.keySet().stream().filter(c -> c.name().equals(tracked)).findFirst().orElse(null);
		this.finished = finished;
	}

	public Job tracked() {
		Job j = tracked == null ? null : jobs.get(tracked);
		return j == null || j.phase != Job.ACTIVE ? null : j;
	}

	public int unread() {
		return jobs.values().stream().mapToInt(j -> j.unread).sum();
	}
}
