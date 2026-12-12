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

import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GhoulSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.audio.Sample;

public class Ghoul extends Mob {

    {
        spriteClass = GhoulSprite.class;

        HP = HT = 50;
        defenseSkill = 20;

        EXP = 8; // 自然生成的矮人提供1.5倍经验（原本是5，现在是8）
        maxLvl = 20;

        SLEEPING = new Sleeping();
        WANDERING = new Wandering();
        state = SLEEPING;

        loot = Gold.class;
        lootChance = 0.3f; // 自然生成的矮人提供1.5倍战利品几率（原本是0.2，现在是0.3）

        num_of_escape = 1;

        properties.add(Property.UNDEAD);
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange(16, 22);
    }

    @Override
    public int attackSkill(Char target) {
        return 24;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(0, 4);
    }

    @Override
    public float spawningWeight() {
        return 0.5f;
    }

    @Override
    public float lootChance() {
        // 被召唤的矮人不提供战利品
        if (isSummoned) {
            return 0;
        }
        // 自然生成的矮人提供1.5倍战利品几率
        return super.lootChance();
    }

    private int timesDowned = 0;
    protected int partnerID = -1;
    protected int turnsWithoutPartner = 0; // 失去partner后的等待回合数
    protected boolean canCreatePartner = true; // 是否可以创建partner，被召唤的矮人应该设为false
    protected boolean isSummoned = false; // 是否是被召唤的（通过partner机制创建的）

    private static final String PARTNER_ID = "partner_id";
    private static final String TIMES_DOWNED = "times_downed";
    private static final String TURNS_WITHOUT_PARTNER = "turns_without_partner";
    private static final String CAN_CREATE_PARTNER = "can_create_partner";
    private static final String IS_SUMMONED = "is_summoned";
    private static final int TURNS_TO_WAIT_FOR_NEW_PARTNER = 10; // 需要等待的回合数

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(PARTNER_ID, partnerID);
        bundle.put(TIMES_DOWNED, timesDowned);
        bundle.put(TURNS_WITHOUT_PARTNER, turnsWithoutPartner);
        bundle.put(CAN_CREATE_PARTNER, canCreatePartner);
        bundle.put(IS_SUMMONED, isSummoned);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        partnerID = bundle.getInt(PARTNER_ID);
        timesDowned = bundle.getInt(TIMES_DOWNED);
        if (bundle.contains(TURNS_WITHOUT_PARTNER)) {
            turnsWithoutPartner = bundle.getInt(TURNS_WITHOUT_PARTNER);
        } else {
            turnsWithoutPartner = 0;
        }
        if (bundle.contains(CAN_CREATE_PARTNER)) {
            canCreatePartner = bundle.getBoolean(CAN_CREATE_PARTNER);
        } else {
            canCreatePartner = true;
        }
        if (bundle.contains(IS_SUMMONED)) {
            isSummoned = bundle.getBoolean(IS_SUMMONED);
        } else {
            isSummoned = false;
        }
    }

    @Override
    protected boolean act() {
        // 如果不允许创建partner（例如被召唤的矮人），跳过所有partner逻辑
        if (!canCreatePartner) {
            return super.act();
        }

        // 检查partner是否还存在
        if (partnerID != -1) {
            Ghoul partner = (Ghoul) Actor.findById(partnerID);
            if (partner == null) {
                // partner已死亡，开始等待新partner
                partnerID = -1;
                turnsWithoutPartner = 0;
                // 播放蜷缩动画
                if (sprite instanceof GhoulSprite) {
                    ((GhoulSprite) sprite).crumple();
                }

                // 传送前先获得隐身buff
                Buff.affect(this, Invisibility.class, 1.01f);

                // partner死亡时传送一次到附近随机位置
                ArrayList<Integer> teleportCandidates = new ArrayList<>();
                int[] neighbours = {
                    pos - Dungeon.level.width() - 1, pos - Dungeon.level.width(), pos - Dungeon.level.width() + 1,
                    pos - 1, pos + 1,
                    pos + Dungeon.level.width() - 1, pos + Dungeon.level.width(), pos + Dungeon.level.width() + 1,
                    pos - Dungeon.level.width() * 2 - 2, pos - Dungeon.level.width() * 2 - 1, pos - Dungeon.level.width() * 2, pos - Dungeon.level.width() * 2 + 1, pos - Dungeon.level.width() * 2 + 2,
                    pos - 2, pos + 2,
                    pos + Dungeon.level.width() * 2 - 2, pos + Dungeon.level.width() * 2 - 1, pos + Dungeon.level.width() * 2, pos + Dungeon.level.width() * 2 + 1, pos + Dungeon.level.width() * 2 + 2,
                    pos - Dungeon.level.width() * 3 - 3, pos - Dungeon.level.width() * 3 - 2, pos - Dungeon.level.width() * 3 - 1, pos - Dungeon.level.width() * 3, pos - Dungeon.level.width() * 3 + 1, pos - Dungeon.level.width() * 3 + 2, pos - Dungeon.level.width() * 3 + 3,
                    pos - 3, pos + 3,
                    pos + Dungeon.level.width() * 3 - 3, pos + Dungeon.level.width() * 3 - 2, pos + Dungeon.level.width() * 3 - 1, pos + Dungeon.level.width() * 3, pos + Dungeon.level.width() * 3 + 1, pos + Dungeon.level.width() * 3 + 2, pos + Dungeon.level.width() * 3 + 3
                };

                for (int n : neighbours) {
                    if (Dungeon.level.insideMap(n)
                            && Dungeon.level.passable[n]
                            && Actor.findChar(n) == null
                            && (!Char.hasProp(this, Property.LARGE) || Dungeon.level.openSpace[n])) {
                        teleportCandidates.add(n);
                    }
                }

                if (!teleportCandidates.isEmpty()) {
                    int newPos = Random.element(teleportCandidates);
                    if (newPos != pos) {
                        Actor.add(new Pushing(this, pos, newPos));
                        pos = newPos;
                        Dungeon.level.occupyCell(this);
                    }
                }
            }
        }

        // 如果正在等待新partner
        if (partnerID == -1 && turnsWithoutPartner < TURNS_TO_WAIT_FOR_NEW_PARTNER) {
            turnsWithoutPartner++;
            // 每回合获得1.01回合的隐身buff
            Buff.affect(this, Invisibility.class, 1.01f);
            spend(TICK);
            return true;
        }

        // 等待完成或初次生成，创建新的partner
        if (partnerID == -1) {

            ArrayList<Integer> candidates = new ArrayList<>();

            int[] neighbours = {pos + 1, pos - 1, pos + Dungeon.level.width(), pos - Dungeon.level.width()};
            for (int n : neighbours) {
                if (Dungeon.level.insideMap(n)
                        && Dungeon.level.passable[n]
                        && Actor.findChar(n) == null
                        && (!Char.hasProp(this, Property.LARGE) || Dungeon.level.openSpace[n])) {
                    candidates.add(n);
                }
            }

            if (!candidates.isEmpty()) {
                Ghoul child = new Ghoul();
                child.isSummoned = true; // 标记为被召唤的，不提供经验和战利品
                child.canCreatePartner = false; // 只有自然生成的矮人配对，避免复活期间链式增殖
                child.partnerID = this.id();
                this.partnerID = child.id();
                this.turnsWithoutPartner = 0; // 重置计数器
                if (state != SLEEPING) {
                    child.state = child.WANDERING;
                }

                child.pos = Random.element(candidates);

                GameScene.add(child);
                Dungeon.level.occupyCell(child);

                if (sprite.visible) {
                    Actor.add(new Pushing(child, pos, child.pos));
                }

                // 恢复站立动画
                sprite.idle();

                // 移除等待期间获得的隐身buff
                Invisibility.dispel(this);

                //champion buff, mainly
                for (Buff b : buffs()) {
                    if (b.revivePersists) {
                        if (b instanceof Hacked) {
                            // 骇入：子体静默继承层数（避免 attachTo 默认 1 层叠加与伤害流程）
                            Hacked h = new Hacked();
                            h.silent = true;
                            h.layers = ((Hacked) b).layers;
                            h.kernelBreachCharges = ((Hacked) b).kernelBreachCharges;
                            h.fancyInvasionCharges = ((Hacked) b).fancyInvasionCharges;
                            h.turnsSinceKernelBreach = ((Hacked) b).turnsSinceKernelBreach;
                            h.attachTo(child);
                        } else {
                            Buff.affect(child, b.getClass());
                        }
                    }
                }

            }

        }
        return super.act();
    }

    private boolean beingLifeLinked = false;

    @Override
    public void die(Object cause) {
        //濒死：被同类活矮人拉起，不算真死。坠崖、深坑、Boss 召唤物、次数用尽一律走真死
        if (canBeLifeLinked(cause)) {
            Ghoul nearby = GhoulLifeLink.searchForHost(this);
            if (nearby != null) {
                beingLifeLinked = true;
                timesDowned++;
                losePartner();
                Actor.remove(this);
                Dungeon.level.mobs.remove(this);
                Buff.append(nearby, GhoulLifeLink.class).set(timesDowned * 5, this);
                ((GhoulSprite) sprite).crumple();
                return;
            }
        }

        beFound();
        invisibility_cooldown = 200;
        losePartner();

        // 被召唤的矮人不提供经验值
        if (isSummoned) {
            int originalEXP = EXP;
            EXP = 0;
            super.die(cause);
            EXP = originalEXP;
            return;
        }

        super.die(cause);
    }

    /**
     * 能不能进入濒死状态。坠落与深坑必死；Boss 召唤物不复活（矮人王战中会变成无限增援）。
     * 次数不限，与上游一致。
     */
    private boolean canBeLifeLinked(Object cause) {
        if (cause == Chasm.class || cause == GhoulLifeLink.class) return false;
        if (Dungeon.level == null || !Dungeon.level.insideMap(pos) || Dungeon.level.pit[pos]) return false;
        if (properties.contains(Property.BOSS_MINION)) return false;
        return sprite != null;
    }

    /**
     * 被拉起过的矮人不再转进逃跑状态：残血 → 隐身遁走 → 回血 → 再被拉起，这一串叠起来
     * 会让尸群彻底无解。自愈本身保留。
     */
    @Override
    protected boolean canEscape() {
        return timesDowned == 0;
    }
    
    public int downedTimes() { return timesDowned; }
    public int partnerId() { return partnerID; }
    public boolean canPair() { return canCreatePartner; }

    private void losePartner() {
        if (partnerID != -1) {
            Ghoul partner = (Ghoul) Actor.findById(partnerID);
            if (partner != null) {
                partner.partnerID = -1;
            }
            partnerID = -1;
        }
    }

    @Override
    public boolean isAlive() {
        return super.isAlive() || beingLifeLinked;
    }

    @Override
    public boolean isActive() {
        return !beingLifeLinked && isAlive();
    }

    @Override
    protected synchronized void onRemove() {
        if (beingLifeLinked) {
            for (Buff buff : buffs()) {
                if (buff instanceof SacrificialFire.Marked) {
                    //don't remove and postpone so marked stays on
                    Buff.prolong(this, SacrificialFire.Marked.class, timesDowned * 5);
                } else if (buff.revivePersists) {
                    //don't remove
                } else {
                    buff.detach();
                }
            }
        } else {
            super.onRemove();
        }
    }

    @Override
    protected void ringpd_extra(boolean enemyInFOV) {
        //濒死的矮人不参与逃跑判定，避免在摘除与复活之间切状态
        if (beingLifeLinked) return;
        super.ringpd_extra(enemyInFOV);
    }

    private class Sleeping extends Mob.Sleeping {

        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            Ghoul partner = (Ghoul) Actor.findById(partnerID);
            if (partner != null && partner.state != partner.SLEEPING) {
                state = WANDERING;
                target = partner.pos;
                return true;
            }
            // partner死亡后的处理已移至act()方法统一管理
            return super.act(enemyInFOV, justAlerted);
        }
    }

    private class Wandering extends Mob.Wandering {

        @Override
        protected boolean continueWandering() {
            enemySeen = false;

            Ghoul partner = (Ghoul) Actor.findById(partnerID);
            if (partner != null && (partner.state != partner.WANDERING || Dungeon.level.distance(pos, partner.target) > 1)) {
                target = partner.pos;
                int oldPos = pos;
                if (getCloser(target)) {
                    spend(1 / speed());
                    return moveSprite(oldPos, pos);
                } else {
                    spend(TICK);
                    return true;
                }
            }
            // partner死亡后的处理已移至act()方法统一管理
            return super.continueWandering();
        }
    }

    public static class GhoulLifeLink extends Buff {

        private Ghoul ghoul;
        private int turnsToRevive;

        @Override
        public boolean act() {
            if (target.alignment != ghoul.alignment) {
                detach();
                return true;
            }

            //濒死的矮人必须还在本层、坐标还合法：换层后旧坐标会直接越界
            if (Dungeon.level == null || !Dungeon.level.insideMap(ghoul.pos) || depth != Dungeon.depth) {
                drop();
                detach();
                return true;
            }

            if (target.fieldOfView == null) {
                target.fieldOfView = new boolean[Dungeon.level.length()];
                Dungeon.level.updateFieldOfView(target, target.fieldOfView);
            }

            if (!target.fieldOfView[ghoul.pos] && Dungeon.level.distance(ghoul.pos, target.pos) >= 4) {
                detach();
                return true;
            }

            if (Dungeon.level.pit[ghoul.pos]) {
                super.detach();
                ghoul.beingLifeLinked = false;
                ghoul.die(this);
                return true;
            }

            //have to delay this manually here are a downed ghouls can't be directly frozen otherwise
            if (target.buff(Challenge.DuelParticipant.class) == null) {
                turnsToRevive--;
            }
            if (turnsToRevive <= 0) {
                if (Actor.findChar(ghoul.pos) != null) {
                    ArrayList<Integer> candidates = new ArrayList<>();
                    for (int n : PathFinder.NEIGHBOURS8) {
                        int cell = ghoul.pos + n;
                        if (Dungeon.level.passable[cell]
                                && Actor.findChar(cell) == null
                                && (!Char.hasProp(ghoul, Property.LARGE) || Dungeon.level.openSpace[cell])) {
                            candidates.add(cell);
                        }
                    }
                    if (!candidates.isEmpty()) {
                        int newPos = Random.element(candidates);
                        Actor.add(new Pushing(ghoul, ghoul.pos, newPos));
                        ghoul.pos = newPos;

                    } else {
                        spend(TICK);
                        return true;
                    }
                }
                ghoul.HP = Math.round(ghoul.HT / 10f);
                ghoul.beingLifeLinked = false;
                //濒死前可能正处于逃跑状态，复活后从游荡重新开始
                if (ghoul.state == ghoul.ESCAPING) {
                    ghoul.state = ghoul.WANDERING;
                }
                ghoul.invisibility_cooldown = 0;
                Actor.add(ghoul);
                ghoul.timeToNow();
                Dungeon.level.mobs.add(ghoul);
                Dungeon.level.occupyCell(ghoul);
                ghoul.sprite.idle();
                ghoul.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(Math.round(ghoul.HT / 10f)), FloatingText.HEALING);
                super.detach();
                return true;
            }

            spend(TICK);
            return true;
        }

        public void updateVisibility() {
            if (ghoul != null && ghoul.sprite != null
                    && Dungeon.level != null && Dungeon.level.insideMap(ghoul.pos)) {
                ghoul.sprite.visible = Dungeon.level.heroFOV[ghoul.pos];
            }
        }

        public int downedTimes() { return ghoul == null ? -1 : ghoul.timesDowned; }
        public int escapesLeft() {
            try {
                java.lang.reflect.Field f = Mob.class.getDeclaredField("num_of_escape");
                f.setAccessible(true);
                return (int) f.get(ghoul);
            } catch (Exception e) {
                return -1;
            }
        }
        public String stateName() { return ghoul == null ? "null" : ghoul.state.toString(); }
        public int turnsLeft() { return turnsToRevive; }
        public int targetPos() { return ghoul == null ? -1 : ghoul.pos; }

        public void set(int turns, Ghoul ghoul) {
            this.ghoul = ghoul;
            //一圈里死了又立即被拉起来，等于打不死
            turnsToRevive = Math.max(5, turns);
            depth = Dungeon.depth;
        }

        @Override
        public void fx(boolean on) {
            if (on && ghoul != null && ghoul.sprite == null) {
                GameScene.addSprite(ghoul);
                ((GhoulSprite) ghoul.sprite).crumple();
            }
        }

        @Override
        public void detach() {
            super.detach();
            Ghoul newHost = searchForHost(ghoul);
            if (newHost != null) {
                attachTo(newHost);
                timeToNow();
            } else {
                ghoul.beingLifeLinked = false;
                // 只有在ghoul还存活时才调用die，避免重复死亡
                if (ghoul.isAlive() && !ghoul.beingLifeLinked) {
                    ghoul.die(this);
                }
            }
        }

        private static final String GHOUL = "ghoul";
        private static final String LEFT = "left";
        private static final String DEPTH = "depth";

        private int depth = -1;

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(GHOUL, ghoul);
            bundle.put(LEFT, turnsToRevive);
            bundle.put(DEPTH, depth);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            ghoul = (Ghoul) bundle.get(GHOUL);
            ghoul.beingLifeLinked = true;
            turnsToRevive = bundle.getInt(LEFT);
            depth = bundle.contains(DEPTH) ? bundle.getInt(DEPTH) : Dungeon.depth;
        }

        /** 结束濒死：摘掉幽灵精灵，标记真死。 */
        private void drop() {
            if (ghoul == null) return;
            ghoul.beingLifeLinked = false;
            if (ghoul.sprite != null) {
                ghoul.sprite.killAndErase();
            }
        }

        public static Ghoul searchForHost(Ghoul dieing) {

            for (Char ch : Actor.chars()) {
                //don't count hero ally ghouls or duel frozen ghouls
                if (ch != dieing && ch instanceof Ghoul
                        && ch.alignment == dieing.alignment
                        && ch.buff(Challenge.SpectatorFreeze.class) == null
                        && (ch.buff(GhoulLifeLink.class) == null
                        || ch.buff(GhoulLifeLink.class).ghoul == dieing)) {
                    if (ch.fieldOfView == null) {
                        ch.fieldOfView = new boolean[Dungeon.level.length()];
                        Dungeon.level.updateFieldOfView(ch, ch.fieldOfView);
                    }
                    if (ch.fieldOfView[dieing.pos] || Dungeon.level.distance(ch.pos, dieing.pos) < 4) {
                        return (Ghoul) ch;
                    }
                }
            }
            return null;
        }
    }
}
