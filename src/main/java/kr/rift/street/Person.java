package kr.rift.street;

import static kr.rift.world.Roads.DX;
import static kr.rift.world.Roads.DZ;

import java.util.ArrayDeque;
import java.util.List;
import kr.rift.world.Roads;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 거리의 사람. 0~4 와 8 은 메신저로 연락하던 사람이고 한자리에 서 있다. 나머지는 보도를 걷는 시민이다. */
public final class Person extends Puppet {
	private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Person.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> HEAD = SynchedEntityData.defineId(Person.class, EntityDataSerializers.FLOAT), NOD = SynchedEntityData.defineId(Person.class, EntityDataSerializers.FLOAT);
	public static final int KINDS = 11, CITIZEN = 5;

	/** 지금 걷는 구간. side 는 길 가운데에서 본 보도의 방향. */
	int i, j, d, side;
	double lane;
	final ArrayDeque<Roads.Step> path = new ArrayDeque<>();
	private Roads.Turn then;
	private double pace = 0.075, speed;
	private int wait, talk, scared, blocked;
	private ServerPlayer with;
	/** 지금까지 건넨 말의 수. */
	int said;
	/** 한자리에 서 있는 사람의 자리와 바라보는 쪽. 걷는 사람은 null. */
	Cast cast;
	float face;

	/** 그리기용: 걸은 거리, 걸음의 크기, 고개. */
	public float step, stepO, stride, strideO, head, headO, nod, nodO;

	public Person(EntityType<Person> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(LOOK, 0);
		b.define(HEAD, 0F);
		b.define(NOD, 0F);
	}

	/** kind: 사람 번호, outfit: 같은 사람의 다른 차림(시민만 0~2). */
	void look(int kind, int outfit) {
		entityData.set(LOOK, kind * 4 + outfit);
		pace = new double[] {0.07, 0.07, 0.08, 0.07, 0.07, 0.085, 0.08, 0.075, 0.055, 0.1, 0.05}[kind] * (0.92 + random.nextDouble() * 0.16);
	}

	public int kind() {
		return Math.clamp(entityData.get(LOOK) / 4, 0, KINDS - 1);
	}

	public int outfit() {
		return entityData.get(LOOK) % 4;
	}

	public boolean named() {
		return kind() < CITIZEN || kind() == 8 && outfit() == 0;
	}

	/** 겁을 먹고 뛰는 중인가. */
	public boolean running() {
		return scared > 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			stepO = step;
			strideO = stride;
			headO = head;
			nodO = nod;
			double dx = getX() - xo, dz = getZ() - zo;
			float go = (float) Math.sqrt(dx * dx + dz * dz);
			step += Math.min(go, 0.5F) / (go > 0.15F ? 2.5F : kind() == 10 ? 1.15F : 1.45F);
			stride += (Math.min(1.6F, go / 0.075F) - stride) * 0.3F;
			head += (entityData.get(HEAD) - head) * 0.25F;
			nod += (entityData.get(NOD) - nod) * 0.25F;
		}
	}

	@Override
	public InteractionResult interact(Player p, InteractionHand hand, Vec3 at) {
		if (hand != InteractionHand.MAIN_HAND || p.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (p instanceof ServerPlayer s && scared == 0) {
			with = s;
			talk = 70;
			Talk.start(this, s);
		}
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------- 서버

	void place(int i, int j, int d, int side, double at, double lane) {
		this.i = i;
		this.j = j;
		this.d = d;
		this.side = side;
		this.lane = lane;
		snapTo(Roads.x(i) + DX[d] * at + DX[side] * lane, Roads.Y, Roads.z(j) + DZ[d] * at + DZ[side] * lane, d * 90 + 180, 0);
		end();
	}

	/** 이 구간의 끝까지 걷는다. */
	private void end() {
		double at = Roads.length(d) - Roads.WALK;
		path.add(new Roads.Step(Roads.x(i) + DX[d] * at + DX[side] * lane, Roads.z(j) + DZ[d] * at + DZ[side] * lane, -1));
		then = null;
	}

	private void arrive(Street s) {
		if (then != null) {
			d = then.d();
			side = then.side();
			lane = s.sidewalk(i, j, d, side);
			end();
			return;
		}
		int ni = i + DX[d], nj = j + DZ[d];
		List<Roads.Turn> can = Roads.turns(ni, nj, d, side).stream().filter(t -> s.sidewalk(ni, nj, t.d(), t.side()) > 0).toList();
		if (can.isEmpty()) {
			back();
			return;
		}
		i = ni;
		j = nj;
		then = can.get(can.size() > 1 && random.nextInt(5) < 3 ? 1 + random.nextInt(can.size() - 1) : 0);
		path.addAll(then.path());
	}

	/** 왔던 길로 돌아선다. */
	private void back() {
		path.clear();
		if (then != null) {       // 모퉁이를 도는 중이면 도는 대로 둔다
			path.addAll(then.path());
			return;
		}
		i += DX[d];
		j += DZ[d];
		d = (d + 2) % 4;
		end();
	}

	void fright(Vec3 from) {
		if (scared == 0 && then == null && path.size() == 1) {
			Vec3 go = new Vec3(DX[d], 0, DZ[d]);
			if (from.subtract(position()).dot(go) > 0) {
				back();
			}
		}
		scared = 100;
		talk = 0;
	}

	void live(Street s) {
		if (talk > 0) {
			talk--;
			face(with.position());
			look(with.getEyePosition());
			return;
		}
		if (cast != null) {
			ServerPlayer p = (ServerPlayer) level().getNearestPlayer(this, 7);
			if (p != null && Math.abs(Mth.wrapDegrees(yawTo(p.position()) - face)) < 110) {
				look(p.getEyePosition());
			} else {
				rest();
			}
			turn(face, 8);
			return;
		}
		scared = Math.max(0, scared - 1);
		if (wait > 0 && scared == 0) {
			wait--;
			speed = 0;
			return;
		}
		rest();
		if (path.isEmpty()) {
			arrive(s);
			return;
		}
		Roads.Step to = path.peek();
		if (to.gate() >= 0 && scared == 0 && !Roads.walk(i, j, to.gate(), level().getGameTime())) {
			turn(to.gate() * 90 + 180, 12);
			speed = 0;
			return;
		}
		if (to.gate() >= 0) {
			path.poll();
			path.addFirst(to = new Roads.Step(to.x(), to.z(), -1));
		}
		double dx = to.x() - getX(), dz = to.z() - getZ(), far = Math.sqrt(dx * dx + dz * dz), want = scared > 0 ? 0.23 : pace;
		// 앞을 막고 선 사람이 있으면 잠깐 기다렸다가 비켜 지나간다
		if (scared == 0 && far > 0.5 && blocked < 40 && s.someone(this, dx / far, dz / far)) {
			blocked++;
			want = 0;
		} else if (blocked > 0 && want > 0 && --blocked < 20) {
			blocked = 0;
		}
		speed += (want - speed) * 0.25;
		if (far < 0.25) {
			path.poll();
			if (path.isEmpty() && then == null && random.nextInt(9) == 0) {
				wait = 50 + random.nextInt(110);
			}
			return;
		}
		double go = Math.min(far, speed);
		turn((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, 16);
		setPos(getX() + dx / far * go, getY(), getZ() + dz / far * go);
	}

	private float yawTo(Vec3 p) {
		return (float) (Mth.atan2(p.z - getZ(), p.x - getX()) * Mth.RAD_TO_DEG) - 90;
	}

	private void face(Vec3 p) {
		turn(yawTo(p), 14);
	}

	private void turn(float yaw, float most) {
		setYRot(Mth.wrapDegrees(getYRot() + Math.clamp(Mth.wrapDegrees(yaw - getYRot()), -most, most)));
	}

	private void look(Vec3 eye) {
		double dy = eye.y - getY() - 1.6, far = eye.subtract(position()).horizontalDistance();
		entityData.set(HEAD, Math.clamp(Mth.wrapDegrees(yawTo(eye) - getYRot()), -65, 65));
		entityData.set(NOD, Math.clamp((float) (Mth.atan2(dy, far) * Mth.RAD_TO_DEG), -30, 30));
	}

	private void rest() {
		entityData.set(HEAD, 0F);
		entityData.set(NOD, 0F);
	}
}
