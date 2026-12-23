package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.Adventure;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.DungeonUi;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.Tactics;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.UiFrame;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.WindowUi;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;

/** 回调只提交答复，输入在下一次场景更新中重验后派发。 */
public final class Autoplay {
	private static Autoplay current;

	private final Hero hero = Dungeon.hero;
	private final long pointer = PointerEvent.presses(), key = KeyEvent.presses();
	private final Adventure memory = new Adventure();
	private final ActionHistory history = new ActionHistory();
	private Request pending;
	private int steps, failures, stale;
	private float nextAt, waiting;
	private String correction = "";

	private Autoplay() {}

	public static boolean active() { return current != null; }

	public static String status() {
		Autoplay s = current;
		if (s == null) return "";
		return msg(s.pending == null ? "playing" : "thinking", s.steps);
	}

	public static void toggle() {
		if (active()) stop(null);
		else start();
	}

	public static void start() {
		if (active()) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			GameScene.show(new WndMessage(msg("no_hero")));
			return;
		}
		if (SPDSettings.aiApiKey().isEmpty() || SPDSettings.aiModel().isEmpty()) {
			GameScene.show(new WndMessage(msg("no_config")));
			return;
		}
		Usage.reset();
		current = new Autoplay();
		GLog.update.add(current.history);
		//战术记录与本会话的历史绑定，停机时解绑，不跨局写入。
		Tactics.attach(current.history::record);
		FloatingText.show(hero.sprite.x + hero.sprite.width / 2f, hero.sprite.y - 3,
				msg("started"), 0x44ff88);
	}

	public static void stop(String reason) {
		Autoplay session = current;
		if (session == null) return;
		current = null;
		session.pending = null;
		//先让战术把自己的结束原因写进历史，再解绑。
		Tactics.halt(reason == null ? "托管结束" : msg("stopped", reason));
		Tactics.detach();
		GLog.update.remove(session.history);
		DeviceCompat.log("Autoplay", "actions=" + session.steps + " stale=" + session.stale + " " + Usage.summary());
		String rate = Usage.current().cacheRate();
		if (rate != null) GLog.i(msg("cache", rate));
		if (reason != null) GLog.w(msg("stopped", reason));
	}

	private static String msg(String key, Object... args) {
		return Messages.get(Autoplay.class, key, args);
	}

	public static void tick() {
		if (current != null) current.update();
	}

	private boolean interrupted() {
		return hero != Dungeon.hero || pointer != PointerEvent.presses() || key != KeyEvent.presses();
	}

	private void update() {
		if (interrupted()) { stop(null); return; }
		if (!hero.isAlive()) { stop(msg("hero_dead")); return; }
		Tactics.tick();
		if (current != this) return;
		if (Tactics.active()) {
			//战术正在派发输入：不请求模型，也不结算拟真动作，避免把战术结果算给上一条命令。
			pending = null;
			failures = 0;
			correction = "";
			waiting = 0;
			history.cancel();
			return;
		}
		if (Game.timeTotal < nextAt) return;
		if (pending != null && !pending.done) {
			if (System.nanoTime() - pending.started > 30_000_000_000L) stop(msg("model_timeout"));
			return;
		}
		Snapshot now = observe();
		if (now == null) {
			pending = null;
			waiting += Game.elapsed;
			if (waiting > 30) stop(msg("timeout"));
			return;
		}
		waiting = 0;
		if (!now.frame.enabled()) {
			DeviceCompat.log("Autoplay", "unsupported: " + now.frame.reason());
			stop(msg("unsupported"));
			return;
		}
		if (pending != null) {
			Request result = pending;
			pending = null;
			if (!result.before.matches(now)) {
				stale++;
				retry("局面已变化，重新选择", msg("changed"));
			} else if (result.error != null) {
				retry("", result.error);
			} else {
				dispatch(now, result.reply);
			}
			return;
		}
		if (history.settle(now)) {
			stop(msg("stuck", history.lastAction()));
			return;
		}
		pending = new Request(now);
		AiApi.complete(Guide.system(), history.prompt(now.frame, correction), pending);
	}

	private Snapshot observe() {
		if (Dungeon.level == null || !(Game.scene() instanceof GameScene)) return null;
		UiFrame f = new UiFrame(Dungeon.level.width(), Dungeon.level.height());
		f.bind(Game.scene());
		f.bind(Dungeon.level);
		boolean modal = WindowUi.describe(f);
		if (!modal && GameScene.showingWindow()) f.blocked("window");
		else if (!modal && !DungeonUi.describe(f)) return null;
		if (f.enabled()) f.line(memory.observe(modal, f));
		return new Snapshot(f);
	}

	private void retry(String hint, String reason) {
		if (++failures >= 3) { stop(reason); return; }
		correction = hint.isEmpty() ? "" : hint + "\n";
		nextAt = Game.timeTotal + failures;
	}

	private void dispatch(Snapshot now, String reply) {
		UiFrame.Action action = now.frame.parse(reply);
		if (action == null) {
			retry("上次格式或目标无效，仅回复当前可用的点 N 或格子 X Y", msg("no_command"));
			return;
		}
		if (interrupted()) { stop(null); return; }
		failures = 0;
		correction = "";
		history.begin(now, action.label);
		steps++;
		DeviceCompat.log("Autoplay", "#" + steps + " " + reply.trim() + " " + Usage.summary());
		nextAt = Game.timeTotal + 0.25f;
		action.run.run();
	}

	static final class Snapshot {
		final UiFrame frame;
		final int hp = Dungeon.hero.HP, pos = Dungeon.hero.pos, depth = Dungeon.depth;
		final float turn = Statistics.duration + Actor.now();

		Snapshot(UiFrame frame) { this.frame = frame; }

		boolean matches(Snapshot other) {
			return hp == other.hp && pos == other.pos && depth == other.depth && turn == other.turn
					&& frame.sameAs(other.frame);
		}
	}

	private static final class Request implements AiApi.TextCallback {
		final Snapshot before;
		final long started = System.nanoTime();
		String reply, error;
		boolean done;

		Request(Snapshot before) { this.before = before; }
		@Override public void onText(String text) { reply = text; done = true; }
		@Override public void onFailure(String reason) { error = reason; done = true; }
	}
}
