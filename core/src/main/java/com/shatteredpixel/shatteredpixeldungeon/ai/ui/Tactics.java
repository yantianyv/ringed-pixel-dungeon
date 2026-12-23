package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;

import java.util.HashSet;
import java.util.Set;

/**
 * 短期战术执行器：把模型选中的一项战术拆成若干次真实输入，按英雄实际重新就绪的时机逐步派发。
 *
 * 约定：
 * <ul>
 * <li>{@link #start} 同步执行首步；之后每一步都要等到「新的就绪帧 + 上一步已结算」才派发，绝不排队重放点击。</li>
 * <li>步骤自己执行输入，返回 null 表示已派发一次，返回字符串表示做不了、作为结束原因。</li>
 * <li>玩家输入、换层、受伤、异常状态、新敌人、危险预警、弹窗与选格、行动未推进、次数上限都会结束战术，
 * 并把计数、可见结果与原因写进历史；执行次数不是命中次数，没有可见证据时不写成功。</li>
 * <li>所有状态在一次战术结束后清空，不跨会话、不跨楼层残留。</li>
 * </ul>
 */
public final class Tactics {
	/** 一步操作：执行一次真实输入返回 null；不能执行时返回结束原因。done 是已经执行的次数，首次为 0。 */
	public interface Step {
		String run(int done);
	}

	/** 历史出口；没有会话时只写调试日志。 */
	public interface Log {
		void line(String text);
	}

	//回合动画通常在一两帧内结束；这条底线只用来区分「还在结算」和「这一步没生效」。
	private static final float SETTLE_DELAY = 0.1f;
	private static final long SETTLE_TIMEOUT = 30_000_000_000L;
	private static final int LABEL_LIMIT = 24;
	private static final int LINE_LIMIT = 160;

	private static Step step;
	private static String label = "";
	private static int max, done;
	private static boolean awaiting;
	private static long awaitSince, awaySince;
	private static float awaitAt;
	private static Watch watch;
	private static Log sink;
	private static String lastNote = "";

	private Tactics() {}

	/**
	 * 开始一段短期战术。首步同步执行，后续步骤等英雄在下一帧真正就绪且上一步结算后再继续。
	 * 已经在跑的战术会被替换，并记下替换原因。
	 */
	public static void start(String label, int max, Step step) {
		if (Tactics.step != null) finish("被新的战术替换");
		String name = clean(label);
		if (step == null) {
			record("战术 " + name + " 未开始：没有步骤");
			return;
		}
		if (max <= 0) {
			record("战术 " + name + " 未开始：次数上限为 0");
			return;
		}
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			record("战术 " + name + " 未开始：没有可行动的英雄");
			return;
		}
		String blocked = blocked(hero);
		if (blocked != null) {
			record("战术 " + name + " 未开始：" + blocked);
			return;
		}
		Tactics.step = step;
		Tactics.label = name;
		Tactics.max = max;
		Tactics.done = 0;
		Tactics.awaiting = false;
		Tactics.awaySince = 0;
		Tactics.lastNote = "";
		record("战术 " + name + " 开始，上限 " + max + " 次");
		advance();
	}

	/** 外部停止（会话结束、玩家接管、界面换人）；没有战术在跑时什么也不做。 */
	public static void halt(String reason) {
		if (step == null) return;
		finish(reason);
	}

	/** 可选反馈：追加一行玩家可见的说明，不改变进度与中断判定。连续重复的同一句只记一次。 */
	public static void note(String message) {
		if (message == null) return;
		String text = message.trim();
		if (text.isEmpty() || text.equals(lastNote)) return;
		lastNote = text;
		record(step == null ? text : "战术 " + label + "：" + text);
	}

	/**
	 * 由场景更新驱动：只在确认处于可输入的地牢界面时推进或结算。
	 * 每帧检查中断条件，命中就结束并交回决策权。
	 */
	public static void tick() {
		if (step == null) return;
		Hero hero = Dungeon.hero;
		if (hero == null || hero != watch.hero) { finish("换了对局"); return; }
		Level level = Dungeon.level;
		if (level == null || level != watch.floor || Dungeon.depth != watch.depth) { finish("换了楼层"); return; }
		if (!hero.isAlive()) { finish("英雄阵亡"); return; }
		if (!(Game.scene() instanceof GameScene)) { away(); return; }
		awaySince = 0;
		if (watch.presses != PointerEvent.presses() || watch.keys != KeyEvent.presses()) {
			finish("玩家接管");
			return;
		}
		//窗口与选格器不属于战术的单步输入：需要选择时立刻交回，不替模型点确。
		if (GameScene.showingWindow()) { finish("有弹窗待处理"); return; }
		if (GameScene.targeting() != null) { finish("需要选择目标格"); return; }
		if (GameScene.interfaceBlockingHero()) { finish("界面正在接管输入"); return; }
		if (awaiting && System.nanoTime() - awaitSince > SETTLE_TIMEOUT) {
			finish("等待结算超时");
			return;
		}
		// 角色线程结算期间可能增删怪物，等英雄重新就绪后再遍历。
		if (!hero.ready || Game.timeTotal < awaitAt) return;
		Watch now = sample();
		if (now == null) { finish("无法观察局面"); return; }
		String alert = alert(hero, now);
		if (alert != null) {
			if (awaiting) settleRecord(now);
			else watch = now;
			finish(alert);
			return;
		}
		if (awaiting) {
			String change = describe(watch, now);
			awaiting = false;
			watch = now;
			if (change == null) { finish("行动未推进"); return; }
			record("战术 " + label + " 第" + done + "次：" + change);
			advance();
			return;
		}
		watch = now;
		if (!hero.ready) return;
		advance();
	}

	/** 当前有没有战术在跑。 */
	public static boolean active() { return step != null; }

	public static String label() { return step == null ? "" : label; }

	/** 已经派发的输入次数。 */
	public static int done() { return done; }

	public static int max() { return max; }

	/** 一句话状态，供界面描述使用；没有战术时返回空串。 */
	public static String line() {
		if (step == null) return "";
		return "战术 " + label + " " + done + "/" + max + (awaiting ? "（等待结算）" : "");
	}

	/** 绑定历史出口；解绑后战术记录只进调试日志。 */
	public static void attach(Log target) {
		sink = target;
	}

	/** 会话结束时解绑，避免把记录写进下一局。 */
	public static void detach() {
		sink = null;
	}

	private static void advance() {
		if (step == null) return;
		if (done >= max) { finish("已达到次数上限"); return; }
		Watch before = sample();
		if (before == null) { finish("无法观察局面"); return; }
		//先记下这一步之前的可见状态：结算时只认这之后的变化，不读敌人行动队列。
		awaiting = true;
		awaitSince = System.nanoTime();
		awaitAt = Game.timeTotal + SETTLE_DELAY;
		String reason;
		try {
			reason = step.run(done);
		} catch (RuntimeException e) {
			awaiting = false;
			finish("步骤出错：" + e.getClass().getSimpleName());
			return;
		}
		if (reason != null) {
			awaiting = false;
			finish(reason);
			return;
		}
		if (step == null) return;
		watch = before;
		done++;
		DeviceCompat.log("Tactics", "#" + done + "/" + max + " " + label);
	}

	/** 记录已发生的变化；只陈述看得见的结果，不推断命中或击杀。 */
	private static void settleRecord(Watch now) {
		String change = describe(watch, now);
		watch = now;
		if (change != null) record("战术 " + label + " 第" + done + "次：" + change);
	}

	private static String describe(Watch before, Watch after) {
		StringBuilder out = new StringBuilder();
		if (after.pos != before.pos) out.append("位置改变 ");
		if (after.hp != before.hp) out.append("生命").append(before.hp).append('→').append(after.hp).append(' ');
		if (after.turn != before.turn) out.append("时间推进 ");
		if (!after.enemies.equals(before.enemies)) out.append("可见敌人变化 ");
		if (!after.debuffs.equals(before.debuffs)) out.append("状态变化 ");
		return out.length() == 0 ? null : out.toString().trim();
	}

	/** 公共中断：只看玩家可见的信息。危险预警取生命跌到四分之一以下或敌人贴身。 */
	private static String alert(Hero hero, Watch now) {
		if (now.hp < watch.hp) return "受到伤害，生命 " + watch.hp + "→" + now.hp;
		for (Mob enemy : now.enemies) if (!watch.enemies.contains(enemy)) return "出现新敌人";
		if (!watch.contact && now.contact) return "敌人贴身";
		for (String buff : now.debuffs) if (!watch.debuffs.contains(buff)) return "异常状态：" + buff;
		float edge = hero.HT / 4f;
		if (hero.HT > 0 && watch.hp > edge && now.hp <= edge) return "危险预警：生命过低";
		return null;
	}

	private static String blocked(Hero hero) {
		if (Dungeon.level == null || !(Game.scene() instanceof GameScene)) return "当前不在可操作的地牢界面";
		if (GameScene.showingWindow()) return "有弹窗待处理";
		if (GameScene.targeting() != null) return "当前需要选择目标格";
		if (GameScene.interfaceBlockingHero()) return "界面正在接管输入";
		if (!hero.ready) return "英雄尚未就绪";
		return null;
	}

	private static void away() {
		if (awaySince == 0) {
			awaySince = System.nanoTime();
			return;
		}
		if (System.nanoTime() - awaySince > SETTLE_TIMEOUT) finish("场景已离开地牢");
	}

	private static void finish(String reason) {
		if (step == null) return;
		String text = reason == null ? "" : reason.trim();
		record("战术 " + label + " 结束：" + done + "/" + max + " 次，" + (text.isEmpty() ? "结束" : text));
		DeviceCompat.log("Tactics", "end " + label + " " + done + "/" + max + " " + text);
		step = null;
		label = "";
		max = 0;
		done = 0;
		awaiting = false;
		awaitSince = 0;
		awaySince = 0;
		awaitAt = 0;
		watch = null;
		lastNote = "";
	}

	private static void record(String text) {
		if (text == null) return;
		String line = text.length() > LINE_LIMIT ? text.substring(0, LINE_LIMIT) + "…" : text;
		DeviceCompat.log("Tactics", line);
		Log target = sink;
		if (target != null) target.line(line);
	}

	private static String clean(String text) {
		if (text == null) return "未命名";
		String name = text.replace('\n', ' ').trim();
		if (name.isEmpty()) return "未命名";
		return name.length() > LABEL_LIMIT ? name.substring(0, LABEL_LIMIT) + "…" : name;
	}

	/** 这一步之前/之后的玩家可见状态；只采样看得见的东西。 */
	private static Watch sample() {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null) return null;
		Watch w = new Watch(hero, level);
		w.depth = Dungeon.depth;
		w.hp = hero.HP;
		w.pos = hero.pos;
		w.turn = Statistics.duration + Actor.now();
		w.presses = PointerEvent.presses();
		w.keys = KeyEvent.presses();
		for (Mob mob : level.mobs) {
			if (mob.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, mob)) continue;
			w.enemies.add(mob);
			if (level.adjacent(hero.pos, mob.pos)) w.contact = true;
		}
		for (Buff buff : hero.buffs()) {
			if (buff.icon() == BuffIndicator.NONE || buff.type != Buff.buffType.NEGATIVE) continue;
			w.debuffs.add(buff.name());
		}
		return w;
	}

	private static final class Watch {
		final Hero hero;
		final Level floor;
		int depth, hp, pos;
		float turn;
		long presses, keys;
		boolean contact;
		final Set<Mob> enemies = new HashSet<>();
		final Set<String> debuffs = new HashSet<>();

		Watch(Hero hero, Level floor) {
			this.hero = hero;
			this.floor = floor;
		}
	}
}
