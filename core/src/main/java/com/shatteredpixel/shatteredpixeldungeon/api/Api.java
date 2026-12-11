package com.shatteredpixel.shatteredpixeldungeon.api;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.watabou.utils.DeviceCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 游戏能力接口的统一入口。
 *
 * 谁在调用它不影响实现：游戏内部（已经在渲染线程上）直接同步执行；外部传输
 * （HTTP、ADB、以后的任何通道）从别的线程进来，切到渲染线程执行后等结果。
 * 传输层因此只是薄薄一层适配，命令本身只写一遍。
 */
public final class Api {

	/** 权限上限取构建性质：正式包没有调试级命令的位置。 */
	private static final Registry registry =
			new Registry(DeviceCompat.isDebug() ? Access.DEBUG : Access.PLAYER);

	/** 渲染线程身份，用于判断调用方要不要切线程。 */
	private static volatile Thread renderThread;

	private Api() {
	}

	/** 由启动流程在渲染线程上调用一次。 */
	public static void bindRenderThread() {
		renderThread = Thread.currentThread();
	}

	public static Access ceiling() {
		return registry.ceiling();
	}

	public static void register(Access access, String name, Action action) {
		registry.register(access, name, action);
	}

	public static Set<String> commands() {
		return registry.names();
	}

	public static boolean knows(String name) {
		return registry.knows(name);
	}

	/** 在渲染线程上执行一条命令；其它线程调用会自动切过去并等待结果。 */
	public static Result execute(Command command) {
		if (command == null) return Result.fail("empty command");
		if (Thread.currentThread() == renderThread) return registry.dispatch(command);
		return executeOnRenderThread(command);
	}

	public static Result execute(String line) {
		Command command = Command.parse(line);
		return command == null ? Result.fail("empty command") : execute(command);
	}

	/** 一批命令在同一个渲染帧内跑完，中间不会插进动画或回合推进。 */
	public static List<Result> executeAll(List<Command> commands) {
		if (Thread.currentThread() == renderThread) return dispatchAll(commands);
		List<Result> results = new ArrayList<>(commands.size());
		CountDownLatch latch = new CountDownLatch(1);
		ShatteredPixelDungeon.runOnRenderThread(() -> {
			try {
				results.addAll(dispatchAll(commands));
			} finally {
				latch.countDown();
			}
		});
		try {
			latch.await();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return results;
	}

	private static List<Result> dispatchAll(List<Command> commands) {
		List<Result> results = new ArrayList<>(commands.size());
		for (Command command : commands) results.add(registry.dispatch(command));
		return results;
	}

	private static Result executeOnRenderThread(Command command) {
		AtomicReference<Result> result = new AtomicReference<>();
		CountDownLatch latch = new CountDownLatch(1);
		ShatteredPixelDungeon.runOnRenderThread(() -> {
			try {
				result.set(registry.dispatch(command));
			} finally {
				latch.countDown();
			}
		});
		try {
			latch.await();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return Result.fail("interrupted");
		}
		Result r = result.get();
		return r == null ? Result.fail("no result") : r;
	}

}
