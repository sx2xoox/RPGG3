package kr.rift.quest;

import java.util.List;
import kr.rift.gear.Grade;

/** 받을 수 있는 의뢰 하나. where 는 지도에 적을 장소 이름. */
public record Mission(String title, String where, Goal.Spot at, List<Goal> goals, int shards, Grade crate) {
	/** 단계와 신뢰에 따라 늘어난 파편. */
	public int pay(int stage, int trust) {
		return Math.round(shards * (4 + stage) / 5F * (1 + 0.05F * Job.rank(trust)));
	}
}
