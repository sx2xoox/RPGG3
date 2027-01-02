package kr.rift.quest;

import java.util.List;
import java.util.function.Function;
import kr.rift.gear.Grade;
import kr.rift.world.Places;

/**
 * 연락 하나의 대본. 이야기는 한 번씩만 오고, 잡일(errand)은 장소를 바꿔 가며 되풀이해서 온다.
 * 글 속의 {곳} 은 장소 이름으로 바뀐다.
 */
public record Chapter(String id, Contact from, List<String> after, int stage, boolean errand, List<String> lines, String accept, List<String> accepted,
	List<Talk> questions, List<Talk> reports, List<String> thanks, String title, Function<Places.Place, List<Goal>> plan, Places.Kind kind, Places.Place fixed, int shards, Grade crate) {

	/** 내가 고르는 말과, 그에 대한 답. */
	public record Talk(String me, List<String> them) {
	}

	public String fill(String t, Places.Place p) {
		return t.replace("{곳}", p.name());
	}

	public Mission mission(Places.Place p) {
		return new Mission(fill(title, p), p.name(), new Goal.Spot(p.x(), p.y(), p.z()), plan.apply(p), shards, crate);
	}
}
