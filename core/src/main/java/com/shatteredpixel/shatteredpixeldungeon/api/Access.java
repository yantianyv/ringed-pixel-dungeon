package com.shatteredpixel.shatteredpixeldungeon.api;

/**
 * 命令的执行权限级别。声明顺序即权限高低，判断用 {@link #compareTo}。
 */
public enum Access {

	/** 只做玩家做得到的事，只读玩家看得到的信息。 */
	PLAYER,

	/** 越过游戏规则：直接改状态、生成怪物、跨层跳转。只在调试构建中注册。 */
	DEBUG

}
