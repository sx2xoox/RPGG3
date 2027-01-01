package kr.rift.social;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 한 파티의 사람들. 맨 앞이 파티장이다. */
public final class Crew {
	public static final int MOST = 4;

	public final List<UUID> members = new ArrayList<>();

	public Crew(UUID leader) {
		members.add(leader);
	}

	public UUID leader() {
		return members.getFirst();
	}

	public boolean join(UUID who) {
		return members.size() < MOST && !members.contains(who) && members.add(who);
	}

	/** 나간다. 파티장이 나가면 다음 사람이 이어받는다. 혼자 남았거나 비었으면 참을 돌려주고, 그 파티는 없어진다. */
	public boolean leave(UUID who) {
		members.remove(who);
		return members.size() < 2;
	}

	public boolean kick(UUID by, UUID who) {
		return by.equals(leader()) && !by.equals(who) && members.contains(who);
	}
}
