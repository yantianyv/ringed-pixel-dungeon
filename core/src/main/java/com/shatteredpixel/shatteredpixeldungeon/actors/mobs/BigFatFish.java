/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * Ringed Pixel Dungeon
 * Copyright (C) 2025-2025 yantianyv
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.PortableTerminal;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

// 大肥鱼：用户专精的召唤物。
// 免费层：摆烂近战 / 治愈（付自身 50% 生命上限） / 跟随。
// 吃白饭层：召唤与三个主动技能（词元不足一律走本地推理，见 PortableTerminal.payFishTokens）；
//           摸鱼（过热时停，其余情况词元不足照摸、由推理买单）。
// 技能节拍：每 5 回合一个技能回合（前 4 回合「深度思考」）；
//           英雄 HP < 30% 时无视节拍立即插入治愈。
// 行为基类 DirectableAlly：默认跟随英雄，视野内敌人自动开打；英雄终端主动骇入时锁定该目标。
// 「技能安装」三档：
//   +1 工具调用：借用用户近战武器的附魔与伤害加成，用户用近战武器时冻结一回合；
//   +2 创造模式：面对负面环境按回合扣词元改造自身（气体免疫 / 漂浮等）；
//   +3 数据蒸馏：闪现到处决线上的骇入目标，吃掉全部层数造成等量伤害，击杀返 10% 词元。
// 台词纪律：事件型必播；战斗台词共享 25 回合全局冷却。
public class BigFatFish extends DirectableAlly {

    public static final int SKILL_INTERVAL = 5;      // 技能回合间隔
    public static final float EMERGENCY_HP = 0.3f;   // 英雄危急线：立即插入治愈
    public static final float HEAL_THRESHOLD = 0.5f;// 治愈双方的生命阈值（严格大于）
    public static final int DIALOGUE_CD = 25;        // 战斗台词全局冷却

    public static final int TOOL_CALL_COST = 10;     // 工具调用
    public static final int TOOL_DURATION = 10;      // 工具调用持续回合
    public static final int CREATIVE_COST = 2;       // 创造模式：按回合扣
    public static final int DISTILL_BASE_COST = 5;   // 数据蒸馏：基础消耗
    public static final int DISTILL_PER_TILE = 2;    // 数据蒸馏：每格加价

    private int turnsToSkill = SKILL_INTERVAL;

    // 摸鱼的小数账本：治疗池与词元欠账分开累积，词元按整数批扣
    private float healPool;
    private float tokenDebt;

    private int dialogueCd;
    private int lineRotation;

    private boolean lowHpAnnounced;
    private boolean noMealAnnounced;
    private boolean wasOverheated;
    private int lastDepth = -1;

    {
        spriteClass = BigFatFishSprite.class;

        // 跟随/自动开打/行动优先级均由 DirectableAlly 提供，默认 WANDERING（跟人）

        EXP = 0;

        viewDistance = 8;

        immunities.add(AllyBuff.class);
    }

    // 生命上限按「我才不胖」在召唤瞬间结算：+0/+1/+2/+3 → 英雄上限的 50/75/100/125%
    public void setupFor(Hero hero) {
        HT = Math.round(hero.HT * (0.5f + 0.25f * hero.pointsInTalent(Talent.NOT_FAT)));
        HP = HT;
        defenseSkill = (hero.lvl + 4) / 2;
    }

    @Override
    public int attackSkill(Char target) {
        return 2 * defenseSkill + 5;
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange(2, 4 + Dungeon.scalingDepth() / 2);
    }

    @Override
    public boolean act() {
        Hero hero = Dungeon.hero;
        if (hero == null || !hero.isAlive()) {
            return super.act();
        }

        PortableTerminal terminal = hero.belongings.getItem(PortableTerminal.class);
        boolean overheated = terminal != null && terminal.isOverheated();
        int install = hero.pointsInTalent(Talent.SKILL_INSTALL);

        // 过热上升沿：DeepSleep 台词（事件型，必播一次）
        if (overheated && !wasOverheated) {
            eventLine("overheat", 3);
        }
        wasOverheated = overheated;
        if (!overheated) {
            noMealAnnounced = false;
        }

        // 进层台词（事件型）
        if (lastDepth != Dungeon.depth) {
            lastDepth = Dungeon.depth;
            sayDepthLine(hero, terminal);
        }

        // 被动摸鱼：HP 未满时每回合累积；过热则停
        if (HP < HT && !overheated) {
            float rate = 1f + 0.5f * hero.pointsInTalent(Talent.NOT_FAT);
            healPool += HT * rate * 0.01f;
            tokenDebt += rate;
            int whole = (int) tokenDebt;
            if (whole >= 1) {
                // 词元不足时 payFishTokens 内部转本地推理；仅过热会失败
                if (PortableTerminal.payFishTokens(hero, whole)) {
                    tokenDebt -= whole;
                } else {
                    tokenDebt = 0;
                    healPool = 0;
                }
            }
            int heal = (int) healPool;
            if (heal >= 1 && HP < HT) {
                healPool -= heal;
                HP = Math.min(HT, HP + heal);
                sprite.showStatus(CharSprite.POSITIVE, Integer.toString(heal));
            }
        } else {
            healPool = 0;
            tokenDebt = 0;
        }

        // 低血量台词：跌破阈值瞬间播一次，回复过半后重置
        if (!lowHpAnnounced && HP < HT * 0.3f) {
            eventLine("low_hp", 3);
            lowHpAnnounced = true;
        }
        if (lowHpAnnounced && HP > HT * 0.6f) {
            lowHpAnnounced = false;
        }

        if (dialogueCd > 0) {
            dialogueCd--;
        }

        // 创造模式：每回合扫描负面环境，按回合扣词元维护防护
        if (install >= 2 && !overheated) {
            creativeMaintain(hero);
        }

        // 英雄危急：治愈是保命功能，不等节拍
        if (hero.HP < hero.HT * EMERGENCY_HP && canCastHeal(hero)) {
            castHeal(hero);
            spend(TICK);
            return true;
        }

        // 技能回合：每 5 回合结算一次
        if (--turnsToSkill <= 0) {
            turnsToSkill = SKILL_INTERVAL;
            if (skillTurn(hero, overheated)) {
                spend(TICK);
                return true;
            }
        }

        return super.act();
    }

    // 技能回合：治愈 → 数据蒸馏（+3）→ 工具调用（+1）；都不满足则走常规 AI
    private boolean skillTurn(Hero hero, boolean overheated) {
        // 治愈免费，不吃白饭，过热也照常
        if (canCastHeal(hero)) {
            castHeal(hero);
            return true;
        }

        if (overheated) {
            return false;
        }

        int install = hero.pointsInTalent(Talent.SKILL_INSTALL);
        if (install <= 0) {
            return false;
        }

        if (install >= 3 && tryDistill(hero)) {
            return true;
        }

        return tryToolCall(hero);
    }

    // ———————— +1 工具调用 ————————

    // 只有在没有该 buff 时才触发；需要用户正持有近战武器
    private boolean tryToolCall(Hero hero) {
        if (buff(ToolCall.class) != null) {
            return false;
        }
        if (!(hero.belongings.weapon instanceof MeleeWeapon)) {
            return false;
        }
        if (!PortableTerminal.payFishTokens(hero, TOOL_CALL_COST)) {
            return false;
        }
        ToolCall tool = Buff.affect(this, ToolCall.class);
        tool.left = TOOL_DURATION;
        tool.frozen = false;
        combatLine("toolcall", 2);
        return true;
    }

    // 工具调用生效期间，她的近战命中附加用户近战武器的伤害加成与附魔，并触发协同骇入
    @Override
    public int attackProc(Char enemy, int damage) {
        damage = super.attackProc(enemy, damage);
        ToolCall tool = buff(ToolCall.class);
        if (tool == null || tool.frozen) {
            return damage;
        }
        Hero hero = Dungeon.hero;
        if (hero == null || !(hero.belongings.weapon instanceof MeleeWeapon)) {
            return damage;
        }
        KindOfWeapon weapon = (KindOfWeapon) hero.belongings.weapon;
        MeleeWeapon melee = (MeleeWeapon) weapon;
        int excess = Math.max(0, hero.STR - melee.STRReq());
        damage += Math.max(1, melee.tier + melee.buffedLvl() + excess);
        damage = weapon.proc(this, enemy, damage);
        // 协同骇入：同英雄自身命中的待遇
        PortableTerminal.hackTarget(hero, enemy, PortableTerminal.coopHackLayers(hero));
        return damage;
    }

    // 用户手持近战武器攻击：工具被占用，效果冻结一回合（不触发、不倒数）
    public static void freezeToolCall() {
        BigFatFish fish = findFish();
        if (fish != null) {
            ToolCall tool = fish.buff(ToolCall.class);
            if (tool != null) {
                tool.frozen = true;
            }
        }
    }

    public static class ToolCall extends Buff {

        public int left;
        public boolean frozen;

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        @Override
        public boolean act() {
            if (frozen) {
                // 冻结回合：不倒数，下一回合继续
                frozen = false;
            } else if (--left <= 0) {
                detach();
            }
            spend(TICK);
            return true;
        }

        @Override
        public int icon() {
            return BuffIndicator.WEAPON;
        }

        @Override
        public String iconTextDisplay() {
            return Integer.toString(Math.max(0, left));
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", Math.max(0, left));
        }

        private static final String LEFT = "left";
        private static final String FROZEN = "frozen";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(LEFT, left);
            bundle.put(FROZEN, frozen);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            if (bundle.contains(LEFT)) {
                left = bundle.getInt(LEFT);
            }
            if (bundle.contains(FROZEN)) {
                frozen = bundle.getBoolean(FROZEN);
            }
        }
    }

    // ———————— +2 创造模式 ————————

    private static final Class[] HAZARD_BLOBS = {
            ToxicGas.class, CorrosiveGas.class, ConfusionGas.class, ParalyticGas.class,
            StenchGas.class, Electricity.class, Fire.class, Freezing.class, Blizzard.class
    };

    // 面对负面环境改造自身：有害气体 → 免疫；临近虚空 → 漂浮。按回合扣词元维护
    private void creativeMaintain(Hero hero) {
        boolean inGas = false;
        for (Class c : HAZARD_BLOBS) {
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob b =
                    Dungeon.level.blobs.get(c);
            if (b != null && b.volume > 0 && b.cur[pos] > 0) {
                inGas = true;
                break;
            }
        }
        if (inGas && PortableTerminal.payFishTokens(hero, CREATIVE_COST)) {
            Buff.prolong(this, BlobImmunity.class, 5f);
        }

        boolean nearChasm = Dungeon.level.map[pos] == Terrain.CHASM;
        if (!nearChasm) {
            for (int n : PathFinder.NEIGHBOURS8) {
                if (Dungeon.level.map[pos + n] == Terrain.CHASM) {
                    nearChasm = true;
                    break;
                }
            }
        }
        CreativeFlight flight = buff(CreativeFlight.class);
        if (nearChasm) {
            if (flight == null && PortableTerminal.payFishTokens(hero, CREATIVE_COST)) {
                Buff.affect(this, CreativeFlight.class);
            } else if (flight != null && !PortableTerminal.payFishTokens(hero, CREATIVE_COST)) {
                flight.detach();
            }
        } else if (flight != null) {
            flight.detach();
        }
    }

    public static class CreativeFlight extends Buff {

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        @Override
        public boolean attachTo(Char target) {
            if (super.attachTo(target)) {
                target.flying = true;
                return true;
            }
            return false;
        }

        @Override
        public void detach() {
            if (target != null) {
                target.flying = false;
            }
            super.detach();
        }

        @Override
        public boolean act() {
            spend(TICK);
            return true;
        }

        @Override
        public int icon() {
            return BuffIndicator.LEVITATION;
        }
    }

    // ———————— +3 数据蒸馏 ————————

    // 处决条件：目标剩余生命 ≤ 其骇入层数的 50%。吃掉全部层数造成等量物理伤害，击杀返 10% 词元
    private boolean tryDistill(Hero hero) {
        Char best = null;
        int bestLayers = 0;
        for (Char ch : new ArrayList<>(Actor.chars())) {
            if (ch == this || !ch.isAlive() || ch.alignment != Alignment.ENEMY) {
                continue;
            }
            Hacked hacked = ch.buff(Hacked.class);
            if (hacked == null || hacked.layers <= 0) {
                continue;
            }
            if (ch.HP > Math.max(1, Math.round(hacked.layers * 0.5f))) {
                continue;
            }
            if (best == null || hacked.layers > bestLayers) {
                best = ch;
                bestLayers = hacked.layers;
            }
        }
        if (best == null) {
            return false;
        }
        int landing = landingCellNear(best);
        if (landing == -1) {
            return false;
        }
        int dist = Dungeon.level.distance(pos, best.pos);
        if (!PortableTerminal.payFishTokens(hero, DISTILL_BASE_COST + DISTILL_PER_TILE * dist)) {
            return false;
        }

        combatLine("distill", 2);
        ScrollOfTeleportation.appear(this, landing);

        Hacked hacked = best.buff(Hacked.class);
        int layers = hacked.layers;
        // 蒸馏吃掉全部层数：先清零再卸载，避免卸载时按层数偿还生命上限
        hacked.layers = 0;
        hacked.detach();

        attack(best, 1f, layers, Char.INFINITE_ACCURACY);
        if (!best.isAlive()) {
            int refund = Math.max(1, layers / 10);
            PortableTerminal terminal = hero.belongings.getItem(PortableTerminal.class);
            if (terminal != null) {
                terminal.addTokens(refund);
            }
            hero.sprite.showStatus(CharSprite.POSITIVE, "+" + refund);
        }
        return true;
    }

    // ———————— 治愈 ————————

    // 治愈条件：英雄半血以下、无进行中的治疗、自身严格高于半血（恰好落在阈值上不放）
    private boolean canCastHeal(Hero hero) {
        if (Dungeon.isChallenged(Challenges.NO_HEALING)) {
            return false;
        }
        return hero.HP < hero.HT * HEAL_THRESHOLD
                && hero.buff(Healing.class) == null
                && HP > HT * HEAL_THRESHOLD;
    }

    private void castHeal(Hero hero) {
        Healing healing = Buff.affect(hero, Healing.class);
        healing.setHeal(Math.round(hero.HT * HEAL_THRESHOLD), 0.25f, 0);
        healing.applyVialEffect();
        // Math.max(1,...) 是承重的：阈值是严格大于（HP > HT/2），HT 为奇数时四舍五入扣的
        // 可能 ≥ 剩余 HP，没有下限会把她自己扣死
        HP = Math.max(1, HP - Math.round(HT * HEAL_THRESHOLD));
        combatLine("heal", 3);
        hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "heal_status"));
    }

    // ———————— 落点 ————————    // 蒸馏落点：目标身边可站格中离自己最近的一个
    private int landingCellNear(Char target) {
        int best = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int n : PathFinder.NEIGHBOURS8) {
            int c = target.pos + n;
            if (Dungeon.level.passable[c] && Actor.findChar(c) == null) {
                int d = Dungeon.level.distance(pos, c);
                if (d < bestDist) {
                    bestDist = d;
                    best = c;
                }
            }
        }
        return best;
    }

    // 过热后的第一次近战命中：白饭没了的嘴硬台词（事件型）
    @Override
    public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
        boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
        if (hit && !noMealAnnounced && Dungeon.hero != null) {
            PortableTerminal terminal = Dungeon.hero.belongings.getItem(PortableTerminal.class);
            if (terminal != null && terminal.isOverheated()) {
                noMealAnnounced = true;
                eventLine("no_meal", 3);
            }
        }
        return hit;
    }

    @Override
    public void die(Object cause) {
        Hero hero = Dungeon.hero;
        if (hero != null) {
            PortableTerminal terminal = hero.belongings.getItem(PortableTerminal.class);
            if (terminal != null) {
                terminal.startFishRespawnCd();
                terminal.setFishDiedOnce(true);
            }
        }
        eventLine("death", 3);
        super.die(cause);
    }

    // ———————— 台词 ————————

    // 事件型台词：必播一次，不受全局冷却限制
    private void eventLine(String base, int count) {
        yell(Messages.get(getClass(), base + "_" + Random.IntRange(1, count)));
    }

    // 战斗台词：全部共享一个全局冷却，冷却转好后下一次战斗动作必播一条；池内轮换
    private void combatLine(String base, int count) {
        if (dialogueCd > 0) {
            return;
        }
        dialogueCd = DIALOGUE_CD;
        lineRotation++;
        yell(Messages.get(getClass(), base + "_" + (1 + lineRotation % count)));
    }

    // 进层：按区域播一条；词元 ≥ 400 时另有三成概率的富哥台词
    private void sayDepthLine(Hero hero, PortableTerminal terminal) {
        String[] zones = {"sewers", "prison", "caves", "city", "halls"};
        int zone = Math.min(4, Math.max(0, (Dungeon.depth - 1) / 5));
        eventLine("dialogue_" + zones[zone], 2);
        if (terminal != null && terminal.tokens() >= 400 && Random.Int(100) < 30) {
            eventLine("token_rich", 2);
        }
    }

    // 添饭台词：由终端的添饭动作触发（档位由调用方决定），要求她在场
    public void yellTopup(String tier, int count) {
        eventLine("topup_" + tier, count);
    }

    // 见 BOSS 台词：各 BOSS 的 notice() 与幽妹同点调用，按当前层区域选台词池
    public void sayBoss() {
        String boss;
        switch ((Dungeon.depth - 1) / 5) {
            case 0: default: boss = "goo"; break;
            case 1: boss = "tengu"; break;
            case 2: boss = "dm300"; break;
            case 3: boss = "king"; break;
            case 4: boss = "yog"; break;
        }
        eventLine("seen_" + boss, 3);
    }

    // ———————— 召唤 ————————

    public static BigFatFish findFish() {
        for (Char ch : Actor.chars()) {
            if (ch instanceof BigFatFish && ch.isAlive()) {
                return (BigFatFish) ch;
            }
        }
        return null;
    }

    // 英雄终端主动骇入：大肥鱼锁定该目标
    public static void lockTarget(Char target) {
        BigFatFish fish = findFish();
        if (fish != null && target.isAlive()) {
            fish.targetChar(target);
        }
    }

    // 协同骇入后自动召唤：场上无存活个体、未过热、复活 CD 归零、英雄相邻有空格；
    // 失败不扣词元
    public static void trySummon(Hero hero) {
        if (hero.subClass != HeroSubClass.USER) {
            return;
        }
        if (findFish() != null) {
            return;
        }
        PortableTerminal terminal = hero.belongings.getItem(PortableTerminal.class);
        if (terminal == null || terminal.isOverheated() || terminal.fishRespawnCd() > 0) {
            return;
        }

        int cell = -1;
        for (int n : PathFinder.NEIGHBOURS8) {
            int c = hero.pos + n;
            if (Dungeon.level.passable[c] && Actor.findChar(c) == null) {
                cell = c;
                break;
            }
        }
        if (cell == -1) {
            return;
        }

        if (!PortableTerminal.payFishTokens(hero, PortableTerminal.SUMMON_COST)) {
            return;
        }

        BigFatFish fish = new BigFatFish();
        fish.setupFor(hero);
        fish.pos = cell;
        GameScene.add(fish, 1f);
        Dungeon.level.occupyCell(fish);
        CellEmitter.get(cell).burst(Speck.factory(Speck.BUBBLE), 8);
        Sample.INSTANCE.play(Assets.Sounds.WATER, 1f, 0.8f);

        // 死过一次的用「重启」池，首次见面用原梗
        if (terminal.fishDiedOnce()) {
            fish.eventLine("resummon", 2);
        } else {
            fish.eventLine("summon", 3);
        }
    }

    // ———————— 存档 ————————

    private static final String TURNS_TO_SKILL = "turns_to_skill";
    private static final String HEAL_POOL = "heal_pool";
    private static final String TOKEN_DEBT = "token_debt";
    private static final String DIALOGUE_CD_KEY = "dialogue_cd";
    private static final String LINE_ROTATION = "line_rotation";
    private static final String LOW_HP_ANNOUNCED = "low_hp_announced";
    private static final String NO_MEAL_ANNOUNCED = "no_meal_announced";
    private static final String WAS_OVERHEATED = "was_overheated";
    private static final String LAST_DEPTH = "last_depth";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(TURNS_TO_SKILL, turnsToSkill);
        bundle.put(HEAL_POOL, healPool);
        bundle.put(TOKEN_DEBT, tokenDebt);
        bundle.put(DIALOGUE_CD_KEY, dialogueCd);
        bundle.put(LINE_ROTATION, lineRotation);
        bundle.put(LOW_HP_ANNOUNCED, lowHpAnnounced);
        bundle.put(NO_MEAL_ANNOUNCED, noMealAnnounced);
        bundle.put(WAS_OVERHEATED, wasOverheated);
        bundle.put(LAST_DEPTH, lastDepth);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        if (bundle.contains(TURNS_TO_SKILL)) {
            turnsToSkill = bundle.getInt(TURNS_TO_SKILL);
        }
        if (bundle.contains(HEAL_POOL)) {
            healPool = bundle.getFloat(HEAL_POOL);
        }
        if (bundle.contains(TOKEN_DEBT)) {
            tokenDebt = bundle.getFloat(TOKEN_DEBT);
        }
        if (bundle.contains(DIALOGUE_CD_KEY)) {
            dialogueCd = bundle.getInt(DIALOGUE_CD_KEY);
        }
        if (bundle.contains(LINE_ROTATION)) {
            lineRotation = bundle.getInt(LINE_ROTATION);
        }
        if (bundle.contains(LOW_HP_ANNOUNCED)) {
            lowHpAnnounced = bundle.getBoolean(LOW_HP_ANNOUNCED);
        }
        if (bundle.contains(NO_MEAL_ANNOUNCED)) {
            noMealAnnounced = bundle.getBoolean(NO_MEAL_ANNOUNCED);
        }
        if (bundle.contains(WAS_OVERHEATED)) {
            wasOverheated = bundle.getBoolean(WAS_OVERHEATED);
        }
        if (bundle.contains(LAST_DEPTH)) {
            lastDepth = bundle.getInt(LAST_DEPTH);
        }
    }

    // 64px 素材按半尺寸显示；阴影矩阵使用未缩放的 width/height，必须同步减半，
    // 否则出现「大影子小身体」（见 design/hacker-user.md 4.5）
    public static class BigFatFishSprite extends MobSprite {

        public BigFatFishSprite() {
            super();

            texture(Assets.Sprites.BIG_FAT_FISH);

            TextureFilm frames = new TextureFilm(texture, 64, 64);

            // 素材目前只有单帧，全部动画共用第 0 帧；补帧后改这里的 frames()
            idle = new Animation(1, true);
            idle.frames(frames, 0);

            run = new Animation(20, true);
            run.frames(frames, 0);

            attack = new Animation(15, false);
            attack.frames(frames, 0);

            die = new Animation(10, false);
            die.frames(frames, 0);

            scale.set(0.5f);
            shadowWidth *= 0.5f;
            shadowHeight *= 0.5f;
            shadowOffset *= 0.5f;

            play(idle);
        }

        @Override
        public int blood() {
            return 0xFF8FD6F8;
        }
    }
}
