package com.shatteredpixel.shatteredpixeldungeon.api;

/**
 * 命令实现。在渲染线程上执行，返回的载荷由 {@link Registry} 包成 {@link Result}；
 * 抛出的异常就是失败原因，不需要自己处理。
 */
@FunctionalInterface
public interface Action {

	Object run(Command command) throws Exception;

}
