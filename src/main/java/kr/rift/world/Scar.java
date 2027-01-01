package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.rift.Rift;
import kr.rift.block.PropBlock;
import kr.rift.block.RiftBlocks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 경보 때 사거리에 나는 상처. 도로를 가르고 모퉁이 건물의 지붕을 뜯는다.
 * 바꾸기 전의 모습을 월드에 적어 두었다가 나중에 그대로 메운다. 서버가 도중에 꺼져도 다시 켤 때 메워진다.
 */
final class Scar {
	private static final int Y = GROUND + 1, R = 19;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	/** 거인이 설 자리에서 치우는 길가의 것들. */
	private static final Set<String> ROADSIDE = Set.of("trunk", "trunk_base", "leaves", "lamp_base", "lamp_pole", "lamp_head", "guard_fence");

	private record Patch(BlockPos at, BlockState was) {
		static final Codec<Patch> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("at").forGetter(Patch::at), BlockState.CODEC.fieldOf("was").forGetter(Patch::was)).apply(i, Patch::new));
	}

	private static final AttachmentType<List<Patch>> SAVED = AttachmentRegistry.create(Rift.id("scar"), b -> b.persistent(Patch.CODEC.listOf()));

	private final ServerLevel level;
	private final int cx, cz, arm;
	private final Map<BlockPos, BlockState> want = new LinkedHashMap<>();
	private final List<BlockPos> order;
	private int done;

	static void touch() {
	}

	/** 교차로 (i, j) 에서 arm 쪽으로 뻗는 상처를 그린다. 아직 아무것도 바꾸지 않는다. */
	Scar(ServerLevel level, int i, int j, int arm) {
		this.level = level;
		this.arm = arm;
		cx = Roads.x(i);
		cz = Roads.z(j);
		ground();
		roof();
		sky();
		guard();
		Vec3 c = new Vec3(cx, Y, cz);
		order = want.keySet().stream().sorted(Comparator.comparingDouble(b -> Vec3.atCenterOf(b).subtract(c).horizontalDistance())).toList();
	}

	// ---------------------------------------------------------------- 좌표: 북쪽으로 그린 것을 arm 쪽으로 돌린다

	private BlockPos at(int u, int y, int v) {
		// 길은 -5..4 라서 칸을 돌릴 때 한 칸 어긋난다
		return switch (arm) {
			case 1 -> new BlockPos(cx - 1 - v, y, cz + u);
			case 2 -> new BlockPos(cx - 1 - u, y, cz - 1 - v);
			case 3 -> new BlockPos(cx + v, y, cz - 1 - u);
			default -> new BlockPos(cx + u, y, cz + v);
		};
	}

	Vec3 spot(double u, double y, double v) {
		return switch (arm) {
			case 1 -> new Vec3(cx - v, y, cz + u);
			case 2 -> new Vec3(cx - u, y, cz - v);
			case 3 -> new Vec3(cx + v, y, cz - u);
			default -> new Vec3(cx + u, y, cz + v);
		};
	}

	private Direction turn(Direction d) {
		for (int k = 0; k < arm && d.getAxis().isHorizontal(); k++) {
			d = d.getClockWise();
		}
		return d;
	}

	private BlockState now(BlockPos p) {
		return want.getOrDefault(p, level.getBlockState(p));
	}

	private void prop(BlockPos p, String name, Direction d) {
		want.put(p, Canvas.block(name).setValue(PropBlock.FACING, turn(d)));
	}

	/** 비어 있을 때만 놓는다. */
	private void lay(int u, int y, int v, String name, Direction d) {
		BlockPos p = at(u, y, v);
		if (now(p).isAir()) {
			prop(p, name, d);
		}
	}

	private boolean full(BlockPos p) {
		return level.getBlockState(p).isCollisionShapeFullBlock(level, p);
	}

	// ---------------------------------------------------------------- 땅

	private void ground() {
		for (int u = -R; u <= R; u++) {
			for (int v = -R; v <= R; v++) {
				RiftShape.Ground g = RiftShape.scar(u, v);
				if (g.out() > 2.6) {
					continue;
				}
				BlockPos top = at(u, GROUND, v), on = top.above();
				BlockState above = level.getBlockState(on);
				boolean bare = above.isAir() || above.getCollisionShape(level, on).isEmpty();
				int dug = bare ? g.dug() : 0;
				// 밑이 지하철이면 바닥을 남긴다
				while (dug > 0 && !full(top.below(dug))) {
					dug--;
				}
				if (dug > 0) {
					if (!above.isAir()) {
						want.put(on, AIR);
					}
					for (int k = 0; k < dug; k++) {
						want.put(top.below(k), AIR);
					}
					boolean core = g.out() < -g.half() * 0.55 && g.depth() > 2;
					want.put(top.below(dug), Canvas.block(core ? "rift_arc" : "rift_rock"));
				} else if (g.out() < 2) {
					for (int k = 1; k <= 7; k++) {
						if (full(top.below(k))) {
							want.put(top.below(k), Canvas.block("rift_rock"));
						}
					}
					boolean drive = u >= -5 && u < 5 || v >= -5 && v < 5;
					if (!drive || !bare) {
						continue;
					}
					int h = hash(u, v, 21);
					if (g.out() < 1.1) {
						want.put(top, Canvas.block("asphalt_broken"));
						if (!above.isAir()) {
							want.put(on, AIR);
						}
					}
					if (g.out() < 0.9 && h % 5 < 2) {
						prop(on, h % 2 == 0 ? "slab_a" : "slab_b", Direction.getApproximateNearest(-g.nx(), 0, -g.nz()));
					} else if (g.out() > 1.1 && h % 7 == 0) {
						prop(on, "crack_road" + h % 3, Direction.getApproximateNearest(g.nx(), 0, g.nz()));
					}
				}
			}
		}
		// 바닥에서 자란 결정
		for (int[] k : new int[][] {{-1, -2, 1}, {0, 1, 1}, {2, 5, 1}, {3, 9, 1}, {1, -8, 1}, {-5, 1, 1}, {1, -5, 1}, {1, 3, 0}, {-2, 1, 0}, {2, -12, 0}, {6, 2, 0}, {-9, 0, 0}, {0, -3, 0}, {4, 12, 0}, {3, 7, 0}}) {
			int dug = 0;
			while (dug < 7 && now(at(k[0], GROUND - dug, k[1])).isAir()) {
				dug++;
			}
			if (dug > 0) {
				prop(at(k[0], GROUND - dug + 1, k[1]), k[2] == 1 ? "crystal_ground" : "crystal_small", Direction.from2DDataValue(k[0] & 3));
			}
		}
		for (int[] k : new int[][] {{-4, -4}, {5, 6}, {-3, 5}, {4, -4}, {-8, 4}, {9, -1}, {-2, -11}}) {
			lay(k[0], Y, k[1], (k[0] & 1) == 0 ? "rubble_low" : "rubble", Direction.from2DDataValue(k[1] & 3));
		}
	}

	// ---------------------------------------------------------------- 모퉁이 건물

	/** 네 모퉁이 가운데 낮은 건물의 지붕 모서리를 뜯고 결정을 세운다. */
	private void roof() {
		int[] best = null;
		for (int[] s : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
			for (int t = CityPlan.EDGE - 1; t < 20; t++) {
				int u = s[0] < 0 ? -t - 1 : t, v = s[1] < 0 ? -t - 1 : t, top = 0;
				for (int y = Y + 4; y < Y + 34; y++) {
					if (full(at(u, y, v))) {
						top = y;
					}
				}
				if (top > 0) {
					if (top < Y + 24 && (best == null || top < best[2] - 6)) {
						best = new int[] {u, v, top, s[0], s[1]};
					}
					break;
				}
			}
		}
		if (best == null) {
			return;
		}
		int top = best[2], su = best[3], sv = best[4], bu = best[0] + su, bv = best[1] + sv;
		for (int u = -5; u <= 5; u++) {
			for (int v = -5; v <= 5; v++) {
				for (int y = -4; y <= 4; y++) {
					BlockPos p = at(bu + u, top + y, bv + v);
					BlockState was = level.getBlockState(p);
					double d = Math.sqrt(u * u + v * v + (y > 0 ? 0 : y * y * 1.6)) + hash(u, y, v + 40) % 10 * 0.11;
					if (was.isAir() || d > 4.1) {
						continue;
					}
					if (d < 3.3) {
						want.put(p, AIR);
					} else if (full(p) && y <= 0) {
						want.put(p, Canvas.block(hash(u, y, v) % 3 == 0 ? "asphalt_broken" : "rift_rock"));
					}
				}
			}
		}
		Direction in = su < 0 ? Direction.WEST : Direction.EAST;
		prop(at(bu + su * 2, top - 2, bv + sv * 2), "crystal_crown", in);
		prop(at(bu - su, top - 2, bv + sv * 2), "crystal_ground", in);
		prop(at(bu + su * 3, top - 1, bv - sv), "crystal_ground", in.getOpposite());
		prop(at(bu + su * 4, top + 1, bv + sv * 4), "crystal_small", in);
		// 두 벽을 타고 내려오는 금
		for (int k = 0; k < 7; k++) {
			int off = 2 + k * 2 % 9, y = top - 1 - k * 2 % 6;
			wall(best[0] + su * off, y, best[1], 0, -sv, k);
			wall(best[0], y, best[1] + sv * off, -su, 0, k + 1);
		}
		for (int k = 0; k < 3; k++) {
			lay(best[0] - su * (k == 1 ? 2 : 1) + su * k * 2, Y, best[1] - sv * (k == 1 ? 1 : 2), k == 1 ? "rubble" : "rubble_low", in);
		}
	}

	/** 길에서 안쪽으로 들어가며 처음 만나는 벽에 금을 붙인다. (du, dv) 는 벽이 보는 쪽. */
	private void wall(int u, int y, int v, int du, int dv, int k) {
		for (int t = 8; t >= -3; t--) {
			BlockPos p = at(u + du * t, y, v + dv * t), behind = at(u + du * (t - 1), y, v + dv * (t - 1));
			if (full(behind)) {
				if (level.getBlockState(p).isAir()) {
					Direction face = du > 0 ? Direction.EAST : du < 0 ? Direction.WEST : dv > 0 ? Direction.SOUTH : Direction.NORTH;
					prop(p, "crack_wall_" + (k % 2 == 0 ? "l" : "r") + k % 3, face);
				}
				return;
			}
		}
	}

	// ---------------------------------------------------------------- 하늘과 통제선

	private void sky() {
		int[][] big = {{-17, 24, -9, 0}, {16, 27, -16, 0}, {-6, 33, -20, 1}, {7, 21, -9, 1}, {-25, 19, 3, 1}, {24, 20, 2, 1}, {2, 38, -30, 0}};
		for (int[] k : big) {
			lay(k[0], Y + k[1], k[2], k[3] == 0 ? "sky_rock_a" : "sky_rock_b", Direction.from2DDataValue(k[0] & 3));
		}
		int[][] small = {{-4, 13, -4}, {6, 18, -14}, {-10, 17, -14}, {12, 22, -4}, {-1, 24, -18}, {-14, 29, -18}, {9, 31, -22}, {3, 15, 5}};
		for (int[] k : small) {
			lay(k[0], Y + k[1], k[2], "rift_debris", Direction.from2DDataValue(k[2] & 3));
		}
	}

	private void guard() {
		for (int s = -1; s <= 1; s += 2) {
			lay(s * 3, Y, 21, "alarm_barrier", Direction.SOUTH);
			lay(s * 3, Y, -22, "alarm_barrier", Direction.NORTH);
			lay(21, Y, s * 3, "alarm_barrier", Direction.EAST);
			lay(-22, Y, s * 3, "alarm_barrier", Direction.WEST);
		}
		for (int[] k : new int[][] {{0, 21}, {0, -22}, {21, 0}, {-22, 0}, {-4, 19}, {19, 4}, {-20, -4}}) {
			lay(k[0], Y, k[1], "cone", Direction.NORTH);
		}
	}

	/** 거인이 딛고 설 자리의 나무와 가로등을 치운다. */
	void clear(Vec3 c, int r) {
		BlockPos o = BlockPos.containing(c);
		Map<BlockPos, BlockState> gone = new LinkedHashMap<>();
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, 0, -r), o.offset(r, 14, r))) {
			BlockState s = level.getBlockState(p);
			if (!s.isAir() && ROADSIDE.stream().anyMatch(n -> s.is(RiftBlocks.get(n)))) {
				gone.put(p.immutable(), AIR);
			}
		}
		change(List.copyOf(gone.keySet()), gone);
	}

	// ---------------------------------------------------------------- 바꾸기와 메우기

	/** 가운데에서 r 까지 갈라진다. 다 갈라졌으면 true. */
	boolean open(double r) {
		Vec3 c = new Vec3(cx, Y, cz);
		int from = done;
		while (done < order.size() && Vec3.atCenterOf(order.get(done)).subtract(c).horizontalDistance() <= r) {
			done++;
		}
		change(order.subList(from, done), want);
		return done == order.size();
	}

	private void change(List<BlockPos> at, Map<BlockPos, BlockState> to) {
		if (at.isEmpty()) {
			return;
		}
		List<Patch> saved = new ArrayList<>(level.getAttachedOrElse(SAVED, List.of()));
		for (BlockPos p : at) {
			saved.add(new Patch(p, level.getBlockState(p)));
		}
		level.setAttached(SAVED, List.copyOf(saved));
		at.forEach(p -> level.setBlock(p, to.get(p), FLAGS));
	}

	/** 남아 있는 상처를 모두 메운다. */
	static void mend(ServerLevel level) {
		List<Patch> saved = level.getAttachedOrElse(SAVED, List.of());
		for (Patch p : saved.reversed()) {
			level.setBlock(p.at, p.was, FLAGS);
		}
		level.removeAttached(SAVED);
		// 구덩이에 서 있던 사람을 길 위로 올린다
		Set<BlockPos> filled = saved.stream().map(Patch::at).collect(java.util.stream.Collectors.toSet());
		for (net.minecraft.server.level.ServerPlayer p : level.players()) {
			BlockPos at = p.blockPosition();
			if (at.getY() < Y && (filled.contains(at) || filled.contains(at.above()))) {
				p.teleportTo(p.getX(), Y, p.getZ());
				p.resetFallDistance();
			}
		}
	}

	static boolean any(ServerLevel level) {
		return !level.getAttachedOrElse(SAVED, List.of()).isEmpty();
	}
}
