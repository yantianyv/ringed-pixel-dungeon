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
package com.shatteredpixel.shatteredpixeldungeon.actors.hero;


import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Collections;
import java.util.LinkedHashMap;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Cheat;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Callback;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdBonus;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdrenalineSurge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AliceThresholdBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Foresight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HoldFast;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Overclock;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdBonus.AdType;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LingeringMagicTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HallowedGround;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CheckedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.BloomingRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.OriginGem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAgility;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDefender;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDiscount;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKungfu;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfNahida;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTimetraveler;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.specialrings.IronRing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class Hero extends Char {

    {
        actPriority = HERO_PRIO;

        alignment = Alignment.ALLY;
    }

    public static final int MAX_LEVEL = 30;

    public static final int STARTING_STR = 10;

    private static final float TIME_TO_REST = 1f;
    private static final float TIME_TO_SEARCH = 2f;
    private static final float HUNGER_FOR_SEARCH = 6f;

    public HeroClass heroClass = HeroClass.ROGUE;
    public HeroSubClass subClass = HeroSubClass.NONE;
    public ArmorAbility armorAbility = null;
    public ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
    public LinkedHashMap<Talent, Talent> metamorphedTalents = new LinkedHashMap<>();

    private int attackSkill = 10;
    private int defenseSkill = 5;

    // 追踪每层使用神意启发药剂的次数
    public int[] divineInspirationUses = new int[5];

    public boolean ready = false;
    public boolean damageInterrupt = true;
    public HeroAction curAction = null;
    public HeroAction lastAction = null;

	//reference to the enemy the hero is currently in the process of attacking
    private Char attackTarget;

    public boolean resting = false;

    public Belongings belongings;

    public int STR;

    public float awareness;

    public int lvl = 1;
    public int exp = 0;

    public int HTBoost = 0;

    private ArrayList<Mob> visibleEnemies;

    //This list is maintained so that some logic checks can be skipped
    // for enemies we know we aren't seeing normally, resulting in better performance
    public ArrayList<Mob> mindVisionEnemies = new ArrayList<>();

    public Hero() {
        super();

        HP = HT = 20;
        STR = STARTING_STR;

        belongings = new Belongings(this);

        visibleEnemies = new ArrayList<>();
    }

    public void updateHT(boolean boostHP) {
        int curHT = HT;
        // 计算基础生命上限
        HT = STR * STR / 5 + 5 * (lvl - 1) + HTBoost;
        // 计算江东铁壁之戒提供的基础生命上限
        float addition = RingOfDefender.HTAddition(this);
        HT = Math.round(HT + addition);
        // 计算永绽玫瑰提供的生命上限
        HT += BloomingRose.htBoost(this);
        // 计算蓄意轰拳之戒提供的生命上限倍增
        float multiplier = RingOfKungfu.HTMultiplier(this);
        HT = Math.round(multiplier * HT);
        // 计算药水提供的额外生命上限
        if (buff(ElixirOfMight.HTBoost.class) != null) {
            HT += buff(ElixirOfMight.HTBoost.class).boost();
        }
        // 计算风吸入天赋提供的额外生命上限
        if (hasTalent(Talent.FEAST_FRENZY) && pointsInTalent(Talent.FEAST_FRENZY) >= 2 && this.buff(Hunger.class).full() > 3000) {
            HT += Math.round((this.buff(Hunger.class).full() - 3000) / 100);
        }
        // 计算因生命上限增加获得的额外生命
        if (boostHP) {
            heal(Math.max(HT - curHT, 0), this);
        }
        HT = HT > 10 ? HT : 10;
        HP = Math.min(HP, HT);
    }

    public int STR() {
        int strBonus = 0;

        strBonus += RingOfKungfu.strengthBonus(this);
        strBonus += BloomingRose.strBonus(this);

        AdrenalineSurge buff = buff(AdrenalineSurge.class);
        if (buff != null) {
            strBonus += buff.boost();
        }

        if (hasTalent(Talent.STRONGMAN)) {
            strBonus += (int) Math.floor(STR * (0.03f + 0.05f * pointsInTalent(Talent.STRONGMAN)));
        }

        return STR + strBonus;
    }

    private static final String CLASS = "class";
    private static final String SUBCLASS = "subClass";
    private static final String ABILITY = "armorAbility";

    private static final String ATTACK = "attackSkill";
    private static final String DEFENSE = "defenseSkill";
    private static final String STRENGTH = "STR";
    private static final String STR_BONUS = "STR_BONUS";
    private static final String LEVEL = "lvl";
    private static final String EXPERIENCE = "exp";
    private static final String HTBOOST = "htboost";

    @Override
    public void storeInBundle(Bundle bundle) {

        super.storeInBundle(bundle);

        bundle.put(CLASS, heroClass);
        bundle.put(SUBCLASS, subClass);
        bundle.put(ABILITY, armorAbility);
        Talent.storeTalentsInBundle(bundle, this);

        bundle.put(ATTACK, attackSkill);
        bundle.put(DEFENSE, defenseSkill);

        bundle.put(STRENGTH, STR);
        //存下力量加成供运行预览
        bundle.put(STR_BONUS, STR() - STR);

        bundle.put(LEVEL, lvl);
        bundle.put(EXPERIENCE, exp);

        bundle.put(HTBOOST, HTBoost);

        belongings.storeInBundle(bundle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {

        lvl = bundle.getInt(LEVEL);
        exp = bundle.getInt(EXPERIENCE);

        HTBoost = bundle.getInt(HTBOOST);

        super.restoreFromBundle(bundle);

        heroClass = bundle.getEnum(CLASS, HeroClass.class);
        subClass = bundle.getEnum(SUBCLASS, HeroSubClass.class);
        armorAbility = (ArmorAbility) bundle.get(ABILITY);
        Talent.restoreTalentsFromBundle(bundle, this);

        attackSkill = bundle.getInt(ATTACK);
        defenseSkill = bundle.getInt(DEFENSE);

        STR = bundle.getInt(STRENGTH);

        belongings.restoreFromBundle(bundle);
    }

    public static void preview(GamesInProgress.Info info, Bundle bundle) {
        info.level = bundle.getInt(LEVEL);
        info.str = bundle.getInt(STRENGTH);
        info.strBonus = bundle.getInt(STR_BONUS);
        info.exp = bundle.getInt(EXPERIENCE);
        info.hp = bundle.getInt(Char.TAG_HP);
        info.ht = bundle.getInt(Char.TAG_HT);
        info.shld = bundle.getInt(Char.TAG_SHLD);
        info.heroClass = bundle.getEnum(CLASS, HeroClass.class);
        info.subClass = bundle.getEnum(SUBCLASS, HeroSubClass.class);
        Belongings.preview(info, bundle);
    }

    public boolean hasTalent(Talent talent) {
        return pointsInTalent(talent) > 0;
    }

    public int pointsInTalent(Talent talent) {
        for (LinkedHashMap<Talent, Integer> tier : talents) {
            for (Talent f : tier.keySet()) {
                if (f == talent) {
                    return tier.get(f);
                }
            }
        }
        return 0;
    }

    public void upgradeTalent(Talent talent) {
        for (LinkedHashMap<Talent, Integer> tier : talents) {
            for (Talent f : tier.keySet()) {
                if (f == talent) {
                    tier.put(talent, tier.get(talent) + 1);
                }
            }
        }
        Talent.onTalentUpgraded(this, talent);
    }

    public int talentPointsSpent(int tier) {
        int total = 0;
        for (int i : talents.get(tier - 1).values()) {
            total += i;
        }
        return total;
    }

    public int talentPointsAvailable(int tier) {
        if (lvl < (Talent.tierLevelThresholds[tier] - 1)
                || (tier == 3 && subClass == HeroSubClass.NONE)
                || (tier == 4 && armorAbility == null)) {
            return 0;
        } else if (lvl >= Talent.tierLevelThresholds[tier + 1]) {
            return Talent.tierLevelThresholds[tier + 1] - Talent.tierLevelThresholds[tier] - talentPointsSpent(tier) + bonusTalentPoints(tier);
        } else {
            return 1 + lvl - Talent.tierLevelThresholds[tier] - talentPointsSpent(tier) + bonusTalentPoints(tier);
        }
    }

    public int bonusTalentPoints(int tier) {
        if (lvl < (Talent.tierLevelThresholds[tier] - 1)
                || (tier == 3 && subClass == HeroSubClass.NONE)
                || (tier == 4 && armorAbility == null)) {
            return 0;
        } else {
            PotionOfDivineInspiration.DivineInspirationTracker tracker =
                    buff(PotionOfDivineInspiration.DivineInspirationTracker.class);
            if (tracker != null && tracker.getUsesCount(tier) > 0) {
                if (Dungeon.isCheated(Cheat.GIFTED_PRODIGY)) {
                    return tracker.getUsesCount(tier) + 1;
                } else {
                    return 2;
                }
            } else {
                return 0;
            }
        }
    }

    public String className() {
        return subClass == null || subClass == HeroSubClass.NONE ? heroClass.title() : subClass.title();
    }

    @Override
    public String name() {
        if (buff(HeroDisguise.class) != null) {
            return buff(HeroDisguise.class).getDisguise().title();
        } else {
            return className();
        }
    }

    @Override
    public void hitSound(float pitch) {
        if (!RingOfKungfu.fightingUnarmed(this)) {
            belongings.attackingWeapon().hitSound(pitch);
        } else if (RingOfKungfu.getBuffedBonus(this, RingOfKungfu.Kungfu.class) > 0) {
            //pitch deepens by 2.5% (additive) per point of strength, down to 75%
            super.hitSound(pitch * GameMath.gate(0.75f, 1.25f - 0.025f * STR(), 1f));
        } else {
            super.hitSound(pitch * 1.1f);
        }
    }

    @Override
    public boolean blockSound(float pitch) {
        if (belongings.weapon() != null && belongings.weapon().defenseFactor(this) >= 4) {
            Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, pitch);
            return true;
        }
        return super.blockSound(pitch);
    }

    public void live() {
        for (Buff b : buffs()) {
            if (!b.revivePersists) {
                b.detach();
            }
        }
        Buff.affect(this, Regeneration.class);
        Buff.affect(this, Hunger.class);
    }

    public int tier() {
        Armor armor = belongings.armor();
        if (armor instanceof ClassArmor) {
            return 6;
        } else if (armor != null) {
            return armor.tier;
        } else {
            return 0;
        }
    }

    public boolean shoot(Char enemy, MissileWeapon wep) {

        attackTarget = enemy;
        boolean wasEnemy = enemy.alignment == Alignment.ENEMY
                || (enemy instanceof Mimic && enemy.alignment == Alignment.NEUTRAL);

        //temporarily set the hero's weapon to the missile weapon being used
        //TODO improve this!
        belongings.thrownWeapon = wep;
        boolean hit = attack(enemy);
        Invisibility.dispel();
        belongings.thrownWeapon = null;

        if (hit && subClass == HeroSubClass.GLADIATOR && wasEnemy) {
            Buff.affect(this, Combo.class).hit(enemy);
        }

        if (hit && heroClass == HeroClass.DUELIST && wasEnemy) {
            Buff.affect(this, Sai.ComboStrikeTracker.class).addHit(attackTarget);
        }

        attackTarget = null;
        return hit;
    }

	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		boolean result = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		if (!(belongings.attackingWeapon() instanceof MissileWeapon)){
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			} else if (buff(Talent.LiquidAgilACCTracker.class) != null
						&& buff(Talent.LiquidAgilACCTracker.class).uses <= 0){
				buff(Talent.LiquidAgilACCTracker.class).detach();
			}
		}
		return result;
	}

    @Override
    public int attackSkill(Char target) {
        KindOfWeapon wep = belongings.attackingWeapon();

        float accuracy = 1;
        if (Random.Float(1) < RingOfAgility.agilityChance(this)) {
            Ring.multyEfficiencyAllEquippedOfType(this, RingOfAgility.class, 0.9f);
            return INFINITE_ACCURACY;
        } else if (Random.Float(1) < -RingOfAgility.agilityChance(this)) {
            return 0;
        } else {
            Ring.refreshAllEquippedOfType(this, RingOfAgility.class);
        }
        if (wep instanceof MissileWeapon) {
            if (buff(Momentum.class) != null && buff(Momentum.class).freerunning()) {
                accuracy *= 1f + pointsInTalent(Talent.PROJECTILE_MOMENTUM) / 2f;
            }
            if (Dungeon.level.adjacent(pos, target.pos)) {
                accuracy *= (0.5f + 0.25f * pointsInTalent(Talent.POINT_BLANK));
            } else {
                accuracy *= 1.5f;
            }
            //precise assault and liquid agility
        } else {
            if ((hasTalent(Talent.PRECISE_ASSAULT) || hasTalent(Talent.LIQUID_AGILITY))
                    //does not trigger on ability attacks
                    && belongings.abilityWeapon != wep && buff(MonkEnergy.MonkAbility.UnarmedAbilityTracker.class) == null) {

                //non-duelist benefit for precise assault, can stack with liquid agility
                if (heroClass != HeroClass.DUELIST) {
                    //persistent +10%/20%/30% ACC for other heroes
                    accuracy *= 1f + 0.1f * pointsInTalent(Talent.PRECISE_ASSAULT);
                }

				if (wep instanceof Flail && buff(Flail.SpinAbilityTracker.class) != null){
					//do nothing, this is not a regular attack so don't consume talent fx
				} else if (wep instanceof Crossbow && buff(Crossbow.ChargedShot.class) != null){
					//do nothing, this is not a regular attack so don't consume talent fx
				} else if (buff(Talent.PreciseAssaultTracker.class) != null) {
					// 2x/5x/inf. ACC for duelist if she just used a weapon ability
					switch (pointsInTalent(Talent.PRECISE_ASSAULT)){
						default: case 1:
							accuracy *= 2; break;
						case 2:
							accuracy *= 5; break;
						case 3:
							accuracy *= Float.POSITIVE_INFINITY; break;
					}
				} else if (buff(Talent.LiquidAgilACCTracker.class) != null){
					// 3x/inf. ACC, depending on talent level
					accuracy *= pointsInTalent(Talent.LIQUID_AGILITY) == 2 ? Float.POSITIVE_INFINITY : 3f;
					Talent.LiquidAgilACCTracker buff = buff(Talent.LiquidAgilACCTracker.class);
					buff.uses--;
				}
			}
		} 

        if (buff(Scimitar.SwordDance.class) != null) {
            accuracy *= 1.50f;
        }

        if (!RingOfKungfu.fightingUnarmed(this)) {
            return Math.max(1, Math.round (attackSkill * accuracy * wep.accuracyFactor(this, target)));
        } else {
            return Math.max(1, Math.round (attackSkill * accuracy));
        }
    }

    @Override
    public int defenseSkill(Char enemy) {

        if (buff(Combo.ParryTracker.class) != null) {
            if (canAttack(enemy) && !isCharmedBy(enemy)) {
                Buff.affect(this, Combo.RiposteTracker.class).enemy = enemy;
            }
            return INFINITE_EVASION;
        }

        if (buff(RoundShield.GuardTracker.class) != null) {
            return INFINITE_EVASION;
        }

        float evasion = defenseSkill;

        if (Random.Float(1) < RingOfAgility.agilityChance(this)) {
            Ring.multyEfficiencyAllEquippedOfType(this, RingOfAgility.class, 0.9f);
            return INFINITE_EVASION;
        } else if (Random.Float(1) < -RingOfAgility.agilityChance(this)) {
            return 0;
        } else {
            Ring.refreshAllEquippedOfType(this, RingOfAgility.class);
        }

        if (buff(Talent.LiquidAgilEVATracker.class) != null) {
            if (pointsInTalent(Talent.LIQUID_AGILITY) == 1) {
                evasion *= 3f;
            } else if (pointsInTalent(Talent.LIQUID_AGILITY) == 2) {
                return INFINITE_EVASION;
            }
        }

        if (buff(Quarterstaff.DefensiveStance.class) != null) {
            evasion *= 3;
        }

        if (paralysed > 0) {
            evasion /= 2;
        }

        if (belongings.armor() != null) {
            evasion = belongings.armor().evasionFactor(this, evasion);

            //石刻护甲闪避恒为 0，必定命中
            if (belongings.armor().hasGlyph(Stone.class, this) && !Stone.testingEvasion()) {
                return 0;
            }
        }

		return Math.max(1, Math.round(evasion));
	}

    @Override
    public String defenseVerb() {
        Combo.ParryTracker parry = buff(Combo.ParryTracker.class);
        if (parry != null) {
            parry.parried = true;
            if (buff(Combo.class) == null || buff(Combo.class).getComboCount() < 9 || pointsInTalent(Talent.ENHANCED_COMBO) < 2) {
                parry.detach();
            }
            return Messages.get(Monk.class, "parried");
        }

        if (buff(RoundShield.GuardTracker.class) != null) {
            buff(RoundShield.GuardTracker.class).hasBlocked = true;
            BuffIndicator.refreshHero();
            Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
            return Messages.get(RoundShield.GuardTracker.class, "guarded");
        }

        if (buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class) != null) {
            buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class).detach();
            if (sprite != null && sprite.visible) {
                Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
            }
            return Messages.get(Monk.class, "parried");
        }

        return super.defenseVerb();
    }

    @Override
    public int drRoll() {
        int dr = super.drRoll();

        if (belongings.armor() != null) {
            int armDr = Random.NormalIntRange(belongings.armor().DRMin(), belongings.armor().DRMax());
            if (STR() < belongings.armor().STRReq()) {
                armDr -= 2 * (belongings.armor().STRReq() - STR());
            }
            if (armDr > 0) {
                dr += armDr;
            }
        }
        if (belongings.weapon() != null && !RingOfKungfu.fightingUnarmed(this)) {
            int wepDr = Random.NormalIntRange(0, belongings.weapon().defenseFactor(this));
            if (STR() < ((Weapon) belongings.weapon()).STRReq()) {
                wepDr -= 2 * (((Weapon) belongings.weapon()).STRReq() - STR());
            }
            if (wepDr > 0) {
                dr += wepDr;
            }
        }

        if (buff(HoldFast.class) != null) {
            dr += buff(HoldFast.class).armorBonus();
        }

        return dr;
    }

    @Override
    public int damageRoll() {
        KindOfWeapon wep = belongings.attackingWeapon();
        int dmg;

        if (!RingOfKungfu.fightingUnarmed(this)) {
            dmg = wep.damageRoll(this);

            if (!(wep instanceof MissileWeapon)) {
                dmg += RingOfKungfu.armedDamageBonus(this);
            }
        } else {
            dmg = RingOfKungfu.damageRoll(this);
            if (RingOfKungfu.unarmedGetsWeaponAugment(this)) {
                dmg = ((Weapon) belongings.attackingWeapon()).augment.damageFactor(dmg);
            }
        }

        PhysicalEmpower emp = buff(PhysicalEmpower.class);
        if (emp != null) {
            dmg += emp.dmgBoost;
            emp.left--;
            if (emp.left <= 0) {
                emp.detach();
            }
            Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.75f, 1.2f);
        }

        if (heroClass != HeroClass.DUELIST
                && hasTalent(Talent.WEAPON_RECHARGING)
                && (buff(Recharging.class) != null || buff(ArtifactRecharge.class) != null)) {
            dmg = Math.round(dmg * (1.025f + .025f * pointsInTalent(Talent.WEAPON_RECHARGING)));
        }

        if (dmg < 0) {
            dmg = 0;
        }
        return dmg;
    }

    //damage rolls that come from the hero can have their RNG influenced by clover
    public static int heroDamageIntRange(int min, int max) {
        if (Random.Float() < ThirteenLeafClover.alterHeroDamageChance()) {
            return ThirteenLeafClover.alterDamageRoll(min, max);
        } else {
            return Random.NormalIntRange(min, max);
        }
    }

    @Override
    public float speed() {

        float speed = super.speed();

        if (belongings.armor() != null) {
            speed = belongings.armor().speedFactor(this, speed);
        }

        Momentum momentum = buff(Momentum.class);
        if (momentum != null) {
            ((HeroSprite) sprite).sprint(momentum.freerunning() ? 1.5f : 1f);
            speed *= momentum.speedMultiplier();
        } else {
            ((HeroSprite) sprite).sprint(1f);
        }

        NaturesPower.naturesPowerTracker natStrength = buff(NaturesPower.naturesPowerTracker.class);
        if (natStrength != null) {
            speed *= (2f + 0.25f * pointsInTalent(Talent.GROWING_POWER));
        }

        speed = AscensionChallenge.modifyHeroSpeed(speed);

        return speed;

    }

    @Override
    public boolean canSurpriseAttack() {
        KindOfWeapon w = belongings.attackingWeapon();
        if (!(w instanceof Weapon)) {
            return true;
        }
        if (RingOfKungfu.fightingUnarmed(this)) {
            return true;
        }
        if (STR() < ((Weapon) w).STRReq()) {
            return false;
        }
        if (w instanceof Flail) {
            return false;
        }

        return super.canSurpriseAttack();
    }

    public boolean canAttack(Char enemy) {
        // 敌人为空、和自己在同一位置、或不在角色列表中，都不能攻击
        if (enemy == null || pos == enemy.pos || !Actor.chars().contains(enemy)) {
            return false;
        }

        // 可以始终攻击相邻格的敌人
        if (Dungeon.level.adjacent(pos, enemy.pos)) {
            return true;
        }

        // 获取当前攻击武器
        KindOfWeapon wep = Dungeon.hero.belongings.attackingWeapon();

        if (wep != null) {
            // 如果有武器，判断武器能否攻击到敌人位置
            return wep.canReach(this, enemy.pos);
        } else if (buff(AscendedForm.AscendBuff.class) != null) {
            // 如果处于升华形态，可以攻击3格内的非实心且无人占据格
            boolean[] passable = BArray.not(Dungeon.level.solid, null);
            for (Char ch : Actor.chars()) {
                if (ch != this) {
                    passable[ch.pos] = false; // 其它角色所在的位置不可通过
                }
            }

            // 以敌人为中心计算3格内可通行距离
            PathFinder.buildDistanceMap(enemy.pos, passable, 3);

            // 自己距离目标3格内可以攻击
            return PathFinder.distance[pos] <= 3;
        } else {
            // 其他情况不能攻击
            return false;
        }
    }

    public float attackDelay() {
        if (buff(Talent.LethalMomentumTracker.class) != null) {
            buff(Talent.LethalMomentumTracker.class).detach();
            return 0;
        }

        float delay = 1f;

        if (Overclock.grantsSpeed(this)) {
            delay /= Overclock.DELAY_DIVISOR; // 超频：3 倍攻速
        }

        if (!RingOfKungfu.fightingUnarmed(this)) {

            return delay * belongings.attackingWeapon().delayFactor(this);

        } else {
            //Normally putting furor speed on unarmed attacks would be unnecessary
            //But there's going to be that one guy who gets a furor+force ring combo
            //This is for that one guy, you shall get your fists of fury!
            float speed = 1;

            //ditto for furor + sword dance!
            if (buff(Scimitar.SwordDance.class) != null) {
                speed += 0.6f;
            }

            //and augments + brawler's stance! My goodness, so many options now compared to 2014!
            if (RingOfKungfu.unarmedGetsWeaponAugment(this)) {
                delay = ((Weapon) belongings.weapon).augment.delayFactor(delay);
            }

            return delay / speed;
        }
    }

    @Override
    public void spend(float time) {
        time = time * RingOfTimetraveler.timeMultiplier(this);
        super.spend(time);
    }

	@Override
	public void spendConstant(float time) {
		super.spendConstant(time);
	}

    public void spendAndNextConstant(float time) {
        busy();
        spendConstant(time);
        next();
    }

    public void spendAndNext(float time) {
        busy();
        spend(time);
        next();
    }

    @Override
    public boolean act() {
        // GLog.p(this.buffs().toString());

        // 动态类型：校验额外杂项槽是否仍然有效（天赋点减少/失去架构师身份时自动卸下）
        belongings.validateDynamicMiscSlots(this);

        //calls to dungeon.observe will also update hero's local FOV.
        fieldOfView = Dungeon.level.heroFOV;

        updateWaterAttachment();

        if (buff(Endure.EndureTracker.class) != null) {
            buff(Endure.EndureTracker.class).endEnduring();
        }

        if (!ready) {
            //do a full observe (including fog update) if not resting.
            if (!resting || buff(MindVision.class) != null || buff(Awareness.class) != null) {
                Dungeon.observe();
            } else {
                //otherwise just directly re-calculate FOV
                Dungeon.level.updateFieldOfView(this, fieldOfView);
            }
        }

        checkVisibleMobs();
        BuffIndicator.refreshHero();
        BuffIndicator.refreshBoss();

        if (paralysed > 0) {

            curAction = null;

            spendAndNext(TICK);
            return false;
        }

        boolean actResult;
        if (curAction == null) {

            if (resting) {
                spendConstant(TIME_TO_REST);
                next();
            } else {
                ready();
            }

            //if we just loaded into a level and have a search buff, make sure to process them
            if (Actor.now() == 0) {
                if (buff(Foresight.class) != null) {
                    search(false);
                } else if (buff(TalismanOfForesight.Foresight.class) != null) {
                    buff(TalismanOfForesight.Foresight.class).checkAwareness();
                }
            }

            actResult = false;

        } else {

            resting = false;

            ready = false;

            if (curAction instanceof HeroAction.Move) {
                actResult = actMove((HeroAction.Move) curAction);

            } else if (curAction instanceof HeroAction.Interact) {
                actResult = actInteract((HeroAction.Interact) curAction);

            } else if (curAction instanceof HeroAction.Buy) {
                actResult = actBuy((HeroAction.Buy) curAction);

            } else if (curAction instanceof HeroAction.PickUp) {
                actResult = actPickUp((HeroAction.PickUp) curAction);

            } else if (curAction instanceof HeroAction.OpenChest) {
                actResult = actOpenChest((HeroAction.OpenChest) curAction);

            } else if (curAction instanceof HeroAction.Unlock) {
                actResult = actUnlock((HeroAction.Unlock) curAction);

            } else if (curAction instanceof HeroAction.Mine) {
                actResult = actMine((HeroAction.Mine) curAction);

            } else if (curAction instanceof HeroAction.LvlTransition) {
                actResult = actTransition((HeroAction.LvlTransition) curAction);

            } else if (curAction instanceof HeroAction.Attack) {
                actResult = actAttack((HeroAction.Attack) curAction);

            } else if (curAction instanceof HeroAction.Alchemy) {
                actResult = actAlchemy((HeroAction.Alchemy) curAction);

            } else {
                actResult = false;
            }
        }

        if (hasTalent(Talent.BARKSKIN) && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS) {
            Barkskin.conditionallyAppend(this, (lvl * pointsInTalent(Talent.BARKSKIN)) / 2, 1);
        }

        return actResult;
    }

    public void busy() {
        ready = false;
    }

    private void ready() {
        if (sprite.looping()) {
            sprite.idle();
        }
        curAction = null;
        damageInterrupt = true;
        waitOrPickup = false;
        ready = true;
        canSelfTrample = true;

        AttackIndicator.updateState();

        GameScene.ready();

        //金库中低血量的一次性告诫
        if (Dungeon.level instanceof VaultLevel
                && HP < HT * 0.334f
                && !Statistics.vaultInjureWarned
                && SPDSettings.vaultInjureWarns() < 3) {
            SPDSettings.vaultInjureWarns(SPDSettings.vaultInjureWarns() + 1);
            Statistics.vaultInjureWarned = true;
            ShatteredPixelDungeon.runOnRenderThread(new Callback() {
                @Override
                public void call() {
                    String text = Messages.get(EscapeCrystal.class, "injure_warning_1");
                    if (!Dungeon.level.locked) {
                        text += "\n\n" + Messages.get(EscapeCrystal.class, "injure_warning_2");
                    }
                    text += "\n\n" + Messages.get(EscapeCrystal.class, "injure_warning_3");
                    GameScene.show(new WndOptions(new ImpSprite(),
                            Messages.titleCase(Messages.get(Imp.class, "name")),
                            text,
                            Messages.get(WelcomeScene.class, "controller_okay")) {

                        @Override
                        protected void onSelect(int index) {
                            super.onSelect(index);
                        }

                        @Override
                        public void onBackPressed() {
                            //必须点按钮关闭
                        }
                    });
                }
            });
        }
    }

    // 中断当前动作
    public void interrupt() {
        // 如果当前线程正在运行，并且当前动作不为空
        if (isAlive() && curAction != null
                // 并且当前动作是移动动作且目标位置不等于当前位置，或者当前动作是等级转换动作
                && ((curAction instanceof HeroAction.Move && curAction.dst != pos)
                || (curAction instanceof HeroAction.LvlTransition))) {
            // 将当前动作保存到上一个动作
            lastAction = curAction;
        }
        // 将当前动作置为空
        curAction = null;
        // 重置按键保持
        GameScene.resetKeyHold();
        // 将休息状态置为false
        resting = false;
    }

    public void resume() {
        curAction = lastAction;
        lastAction = null;
        damageInterrupt = false;
        next();
    }

    private boolean canSelfTrample = false;

    public boolean canSelfTrample() {
        return canSelfTrample && !rooted && !flying
                && //standing in high grass
                (Dungeon.level.map[pos] == Terrain.HIGH_GRASS
                || //standing in furrowed grass and not huntress
                (heroClass != HeroClass.HUNTRESS && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS)
                || //standing on a plant
                Dungeon.level.plants.get(pos) != null);
    }

    private boolean actMove(HeroAction.Move action) {
        // 如果成功靠近目标位置，则返回true
        if (getCloser(action.dst)) {
            canSelfTrample = false;
            return true;

        } else if (collisionTarget != null) {
            Char target = collisionTarget;
            collisionTarget = null;
            HeroAction.Attack attack = new HeroAction.Attack(target);
            curAction = attack;
            return actAttack(attack);

        } // 处理原地踩踏
        else if (pos == action.dst && canSelfTrample()) {
            canSelfTrample = false;
            Dungeon.level.pressCell(pos);
            spendAndNext(1 / speed());
            return false;
        } else {
            ready();
            return false;
        }
    }

    private boolean actInteract(HeroAction.Interact action) {

        Char ch = action.ch;

        if (ch.isAlive() && ch.canInteract(this)) {

            ready();
            sprite.turnTo(pos, ch.pos);
            return ch.interact(this);

        } else {

            if ((fieldOfView[ch.pos] || Char.hasProp(ch, Property.OBJECT)) && getCloser(ch.pos)) {

                return true;

            } else {
                ready();
                return false;
            }

        }
    }

    private boolean actBuy(HeroAction.Buy action) {
        int dst = action.dst;
        if (pos == dst) {

            ready();

            Heap heap = Dungeon.level.heaps.get(dst);
            if (heap != null && heap.type == Type.FOR_SALE && heap.size() == 1) {
                Game.runOnRenderThread(new Callback() {
                    @Override
                    public void call() {
                        GameScene.show(new WndTradeItem(heap));
                    }
                });
            }

            return false;

        } else if (getCloser(dst)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actAlchemy(HeroAction.Alchemy action) {
        int dst = action.dst;
        if (Dungeon.level.distance(dst, pos) <= 1) {

            ready();

            AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
            if (kit != null && kit.isCursed()) {
                GLog.w(Messages.get(AlchemistsToolkit.class, "cursed"));
                return false;
            }

            AlchemyScene.clearToolkit();
            ShatteredPixelDungeon.switchScene(AlchemyScene.class);
            return false;

        } else if (getCloser(dst)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    //used to keep track if the wait/pickup action was used
    // so that the hero spends a turn even if the fail to pick up an item
    public boolean waitOrPickup = false;

    private boolean actPickUp(HeroAction.PickUp action) {
        int dst = action.dst;
        if (pos == dst) {

            Heap heap = Dungeon.level.heaps.get(pos);
            if (heap != null) {
                Item item = heap.peek();
                if (item.doPickUp(this)) {
                    heap.pickUp();

					if (item instanceof Dewdrop
							|| (item instanceof DwarfToken && Imp.Quest.mirrorUsed)
							|| item instanceof TimekeepersHourglass.sandBag
							|| item instanceof DriedRose.Petal
							|| item instanceof Key
							|| item instanceof Guidebook
							|| (item instanceof MissileWeapon && !MissileWeapon.UpgradedSetTracker.pickupValid(this, (MissileWeapon) item))) {
						//Do Nothing
					} else if (item instanceof DarkGold) {
						DarkGold existing = belongings.getItem(DarkGold.class);
						if (existing != null){
							if (existing.quantity() >= 40) {
								GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							} else {
								GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							}
						}
					} else {

                        //TODO make all unique items important? or just POS / SOU?
                        boolean important = item.unique && item.isIdentified()
                                && (item instanceof Scroll || item instanceof Potion);
                        if (important) {
                            GLog.p(Messages.capitalize(Messages.get(this, "you_now_have", item.name())));
                        } else {
                            GLog.i(Messages.capitalize(Messages.get(this, "you_now_have", item.name())));
                        }
                    }

                    curAction = null;
                } else {

                    if (waitOrPickup) {
                        spendAndNextConstant(TIME_TO_REST);
                    }

                    //allow the hero to move between levels even if they can't collect the item
                    if (Dungeon.level.getTransition(pos) != null) {
                        throwItems();
                    } else {
                        heap.sprite.drop();
                    }

                    if (item instanceof Dewdrop
                            || item instanceof TimekeepersHourglass.sandBag
                            || item instanceof DriedRose.Petal
                            || item instanceof Key) {
                        //Do Nothing
                    } else {
                        GLog.newLine();
                        GLog.n(Messages.capitalize(Messages.get(this, "you_cant_have", item.name())));
                    }

                    ready();
                }
            } else {
                ready();
            }

            return false;

        } else if (getCloser(dst)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actOpenChest(HeroAction.OpenChest action) {
        int dst = action.dst;
        if (Dungeon.level.adjacent(pos, dst) || pos == dst) {
            path = null;

            Heap heap = Dungeon.level.heaps.get(dst);
            if (heap != null && (heap.type != Type.HEAP && heap.type != Type.FOR_SALE)) {

                boolean noKey = false;
                if (heap.type == Type.LOCKED_CHEST) {
                    noKey = Dungeon.branch != 0 || Notes.keyCount(new GoldenKey(Dungeon.depth)) < 1;
                } else if (heap.type == Type.CRYSTAL_CHEST) {
                    noKey = Dungeon.branch != 0 || Notes.keyCount(new CrystalKey(Dungeon.depth)) < 1;
                }

                if (noKey) {

                    GLog.w(Messages.get(this, "locked_chest"));
                    ready();
                    return false;

                }

                switch (heap.type) {
                    case TOMB:
                        Sample.INSTANCE.play(Assets.Sounds.TOMB);
                        PixelScene.shake(1, 0.5f);
                        break;
                    case SKELETON:
                    case REMAINS:
                        break;
                    default:
                        Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
                }

                sprite.operate(dst);

            } else {
                ready();
            }

            return false;

        } else if (getCloser(dst)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actUnlock(HeroAction.Unlock action) {
        int doorCell = action.dst;
        if (Dungeon.level.adjacent(pos, doorCell)) {
            path = null;

            boolean hasKey = false;
            int door = Dungeon.level.map[doorCell];

            if (Dungeon.branch != 0) {

                //钥匙对分支楼层无效
                hasKey = false;

            } else if (door == Terrain.LOCKED_DOOR
                    && Notes.keyCount(new IronKey(Dungeon.depth)) > 0) {

                hasKey = true;

            } else if (door == Terrain.HERO_LKD_DR) {

                if (belongings.getItem(SkeletonKey.class) != null
                        && !belongings.getItem(SkeletonKey.class).cursed) {
                    GLog.i(Messages.get(SkeletonKey.class, "locked_with_key"));
                    ready();
                    return false;
                } else {
                    hasKey = true;
                }

            } else if (door == Terrain.CRYSTAL_DOOR
                    && Notes.keyCount(new CrystalKey(Dungeon.depth)) > 0) {

                hasKey = true;

            } else if (door == Terrain.LOCKED_EXIT
                    && Notes.keyCount(new WornKey(Dungeon.depth)) > 0) {

                hasKey = true;

            }

            if (hasKey) {

                sprite.operate(doorCell);

                Sample.INSTANCE.play(Assets.Sounds.UNLOCK);

            } else {
                GLog.w(Messages.get(this, "locked_door"));
                ready();
            }

            return false;

        } else if (getCloser(doorCell)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actMine(HeroAction.Mine action) {
        if (Dungeon.level.adjacent(pos, action.dst)) {
            path = null;
            if ((Dungeon.level.map[action.dst] == Terrain.WALL
                    || Dungeon.level.map[action.dst] == Terrain.WALL_DECO
                    || Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL
                    || Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER)
                    && Dungeon.level.insideMap(action.dst)) {
                sprite.attack(action.dst, new Callback() {
                    @Override
                    public void call() {

                        boolean crystalAdjacent = false;
                        for (int i : PathFinder.NEIGHBOURS8) {
                            if (Dungeon.level.map[action.dst + i] == Terrain.MINE_CRYSTAL) {
                                crystalAdjacent = true;
                                break;
                            }
                        }

                        //1 hunger spent total
                        if (Dungeon.level.map[action.dst] == Terrain.WALL_DECO) {
                            DarkGold gold = new DarkGold();
                            if (gold.doPickUp(Dungeon.hero)) {
                                DarkGold existing = Dungeon.hero.belongings.getItem(DarkGold.class);
                                if (existing != null && existing.quantity() % 5 == 0) {
                                    if (existing.quantity() >= 40) {
                                        GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
                                    } else {
                                        GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
                                    }
                                }
                                spend(-Actor.TICK); //picking up the gold doesn't spend a turn here
                            } else {
                                Dungeon.level.drop(gold, pos).sprite.drop();
                            }
                            PixelScene.shake(0.5f, 0.5f);
                            CellEmitter.center(action.dst).burst(Speck.factory(Speck.STAR), 7);
                            Sample.INSTANCE.play(Assets.Sounds.EVOKE);
                            Level.set(action.dst, Terrain.EMPTY_DECO);

                            //mining gold doesn't break crystals
                            crystalAdjacent = false;

                            //4 hunger spent total
                        } else if (Dungeon.level.map[action.dst] == Terrain.WALL) {
                            buff(Hunger.class).affectHunger(-3);
                            PixelScene.shake(0.5f, 0.5f);
                            CellEmitter.get(action.dst).burst(Speck.factory(Speck.ROCK), 2);
                            Sample.INSTANCE.play(Assets.Sounds.MINE);
                            Level.set(action.dst, Terrain.EMPTY_DECO);

                            //1 hunger spent total
                        } else if (Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL) {
                            Splash.at(action.dst, 0xFFFFFF, 5);
                            Sample.INSTANCE.play(Assets.Sounds.SHATTER);
                            Level.set(action.dst, Terrain.EMPTY);

                            //1 hunger spent total
                        } else if (Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER) {
                            Splash.at(action.dst, 0x555555, 5);
                            Sample.INSTANCE.play(Assets.Sounds.MINE, 0.6f);
                            Level.set(action.dst, Terrain.EMPTY_DECO);
                        }

                        for (int i : PathFinder.NEIGHBOURS9) {
                            Dungeon.level.discoverable[action.dst + i] = true;
                        }
                        for (int i : PathFinder.NEIGHBOURS9) {
                            GameScene.updateMap(action.dst + i);
                        }

                        if (crystalAdjacent) {
                            sprite.parent.add(new Delayer(0.2f) {
                                @Override
                                protected void onComplete() {
                                    boolean broke = false;
                                    for (int i : PathFinder.NEIGHBOURS8) {
                                        if (Dungeon.level.map[action.dst + i] == Terrain.MINE_CRYSTAL) {
                                            Splash.at(action.dst + i, 0xFFFFFF, 5);
                                            Level.set(action.dst + i, Terrain.EMPTY);
                                            broke = true;
                                        }
                                    }
                                    if (broke) {
                                        Sample.INSTANCE.play(Assets.Sounds.SHATTER);
                                    }

                                    for (int i : PathFinder.NEIGHBOURS9) {
                                        GameScene.updateMap(action.dst + i);
                                    }
                                    spendAndNext(TICK);
                                    ready();
                                }
                            });
                        } else {
                            spendAndNext(TICK);
                            ready();
                        }

                        Dungeon.observe();
                    }
                });
            } else {
                ready();
            }
            return false;
        } else if (getCloser(action.dst)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actTransition(HeroAction.LvlTransition action) {
        int stairs = action.dst;
        LevelTransition transition = Dungeon.level.getTransition(stairs);

        if (rooted) {
            PixelScene.shake(1, 1f);
            ready();
            return false;

        } else if (!Dungeon.level.locked && transition != null && transition.inside(pos)) {

            if (Dungeon.level.activateTransition(this, transition)) {
                curAction = null;
            } else {
                ready();
            }

            return false;

        } else if (getCloser(stairs)) {

            return true;

        } else {
            ready();
            return false;
        }
    }

    private boolean actAttack(HeroAction.Attack action) {

		attackTarget = action.target;

        if (isCharmedBy(attackTarget)) {
            GLog.w(Messages.get(Charm.class, "cant_attack"));
            ready();
            return false;
        }
        // 当隐形的怪物被攻击时，先破隐
        if (canAttack(attackTarget) && attackTarget.buff(Invisibility.class) != null) {
            attackTarget.buff(Invisibility.class).detach();
        }

		if (attackTarget.isAlive() && canAttack(attackTarget) && attackTarget.invisible == 0) {

			if (heroClass != HeroClass.DUELIST
					&& hasTalent(Talent.AGGRESSIVE_BARRIER)
					&& buff(Talent.AggressiveBarrierCooldown.class) == null
					&& (HP / (float)HT) <= 0.5f){
				int shieldAmt = 1 + 2*pointsInTalent(Talent.AGGRESSIVE_BARRIER);
				Buff.affect(this, Barrier.class).setShield(shieldAmt);
				sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shieldAmt), FloatingText.SHIELDING);
				Buff.affect(this, Talent.AggressiveBarrierCooldown.class, 50f);

            }
			//attack target cleared on onAttackComplete
            sprite.attack(attackTarget.pos);

            return false;

        } else {

            if (fieldOfView[attackTarget.pos] && getCloser(attackTarget.pos)) {

				attackTarget = null;
                return true;

            } else {
                ready();
				attackTarget = null;
                return false;
            }

        }
    }

    public Char attackTarget() {
        return attackTarget;
    }

    public void rest(boolean fullRest) {
        spendAndNextConstant(TIME_TO_REST);
        if (hasTalent(Talent.HOLD_FAST)) {
            if (heroClass != HeroClass.WARRIOR || buff(BrokenSeal.WarriorShield.class) != null) {
                Buff.affect(this, HoldFast.class).pos = pos;
            }
        }
        if (hasTalent(Talent.PATIENT_STRIKE)) {
            Buff.affect(Dungeon.hero, Talent.PatientStrikeTracker.class).pos = Dungeon.hero.pos;
        }
        if (!fullRest) {
            if (sprite != null) {
                sprite.showStatus(CharSprite.DEFAULT, Messages.get(this, "wait"));
            }
        }
        resting = fullRest;
    }

    @Override
    public int attackProc(final Char enemy, int damage) {
        damage = super.attackProc(enemy, damage);

        KindOfWeapon wep;
        if (RingOfKungfu.fightingUnarmed(this) && !RingOfKungfu.unarmedGetsWeaponEnchantment(this)) {
            wep = null;
        } else {
            wep = belongings.attackingWeapon();
        }

        damage = Talent.onAttackProc(this, enemy, damage);

		if (wep != null) {
			damage = wep.proc( this, enemy, damage );
		} else {
			boolean wasEnemy = enemy.alignment == Alignment.ENEMY;
			if (buff(BodyForm.BodyFormBuff.class) != null
					&& buff(BodyForm.BodyFormBuff.class).enchant() != null){
				damage = buff(BodyForm.BodyFormBuff.class).enchant().proc(new WornShortsword(), this, enemy, damage);
			}
			if (!wasEnemy || enemy.alignment == Alignment.ENEMY) {
				if (buff(HolyWeapon.HolyWepBuff.class) != null) {
					int dmg = subClass == HeroSubClass.PALADIN ? 6 : 2;
					enemy.damage(Math.round(dmg * Weapon.Enchantment.genericProcChanceMultiplier(this)), HolyWeapon.INSTANCE);
				}
				if (buff(Smite.SmiteTracker.class) != null) {
					enemy.damage(Smite.bonusDmg(this, enemy), Smite.INSTANCE);
				}
			}
		}
		
		switch (subClass) {
		case SNIPER:
			if (wep instanceof MissileWeapon && !(wep instanceof SpiritBow.SpiritArrow) && enemy != this) {
				Actor.add(new Actor() {
					
					{
						actPriority = VFX_PRIO;
					}
					
					@Override
					protected boolean act() {
						if (enemy.isAlive()) {
							if (hasTalent(Talent.SHARED_UPGRADES)){
								int levelBonus = Math.min( 2*pointsInTalent(Talent.SHARED_UPGRADES), wep.buffedLvl() );
								// bonus dmg is 16.67% x weapon level, max of 2/4/6
								float bonusDmg = levelBonus/6f;
								Buff.prolong(Hero.this, SnipersMark.class, SnipersMark.DURATION + levelBonus).set(enemy.id(), bonusDmg);
							} else {
								Buff.prolong(Hero.this, SnipersMark.class, SnipersMark.DURATION).set(enemy.id(), 0);
							}
						}
						Actor.remove(this);
						return true;
					}
				});
			}
			break;
		default:
		}

        // 永绽玫瑰的吸血
        if (damage > 0) {
            int heal = (int) (damage * BloomingRose.lifesteal(this));
            if (heal > 0) {
                heal(Math.min(heal, HT - HP), this);
            }
        }

		return damage;
	}
	
	@Override
	public int defenseProc( Char enemy, int damage ) {
		int raw_damage = damage;
		if (damage > 0 && subClass == HeroSubClass.BERSERKER){
			Berserk berserk = Buff.affect(this, Berserk.class);
			berserk.damage(damage);
		}
		
		if (belongings.armor() != null) {
			damage = belongings.armor().proc( enemy, this, damage );
		} else {
			if (buff(BodyForm.BodyFormBuff.class) != null
				&& buff(BodyForm.BodyFormBuff.class).glyph() != null){
				damage = buff(BodyForm.BodyFormBuff.class).glyph().proc(new ClothArmor(), enemy, this, damage);
			}
			if (buff(HolyWard.HolyArmBuff.class) != null){
				int blocking = subClass == HeroSubClass.PALADIN ? 3 : 1;
				damage -= Math.round(blocking * Armor.Glyph.genericProcChanceMultiplier(enemy));
			}
		}

        WandOfLivingEarth.RockArmor rockArmor = buff(WandOfLivingEarth.RockArmor.class);
        if (rockArmor != null) {
            damage = rockArmor.absorb(damage);
        }

        // 反向代理（骇客）：受到被骇入敌人近战攻击的伤害减免
        if (hasTalent(Talent.REVERSE_PROXY) && enemy.buff(Hacked.class) != null && damage > 0) {
            if (pointsInTalent(Talent.REVERSE_PROXY) == 1) {
                damage -= Random.Int(2); // 0~1
            } else {
                damage -= 1;
            }
            if (damage < 0) damage = 0;
        }

        // 战士的反伤
        if (Dungeon.hero.hasTalent(Talent.PROVOKED_ANGER)) {
            int effect = damage > 0 ? 1 : 0;
            if (Dungeon.hero.pointsInTalent(Talent.PROVOKED_ANGER) >= 2) {
                effect += 1;
            }
            if (effect > 0) {
                if (enemy.buff(Bleeding.class) == null || raw_damage > enemy.buff(Bleeding.class).level()) {
                    Buff.affect(enemy, Bleeding.class).extend(effect);
                }
                enemy.damage(effect, this);
            }

        }

        return super.defenseProc(enemy, damage);
    }

    @Override
    public int glyphLevel(Class<? extends Armor.Glyph> cls) {
        if (belongings.armor() != null && belongings.armor().hasGlyph(cls, this)) {
            return Math.max(super.glyphLevel(cls), belongings.armor.buffedLvl());
        } else if (buff(BodyForm.BodyFormBuff.class) != null
                && buff(BodyForm.BodyFormBuff.class).glyph() != null
                && buff(BodyForm.BodyFormBuff.class).glyph().getClass() == cls) {
            return belongings.armor() != null ? belongings.armor.buffedLvl() : 0;
        } else {
            return super.glyphLevel(cls);
        }
    }

    @Override
    public void damage(int dmg, Object src) {
        //如果玩家处于时间停滞状态，则不进行伤害计算
        if (buff(TimekeepersHourglass.timeStasis.class) != null
                || buff(TimeStasis.class) != null) {
            return;
        }

        //如果伤害不是来自饥饿、粘稠伤害或元素增益，并且伤害中断标志为true，则中断
        if (!(src instanceof Hunger || src instanceof Viscosity.DeferedDamage || src instanceof ElementBuff) && damageInterrupt) {
            interrupt();
        }

        // 计算元素反应的伤害
        if (src instanceof ElementBuff) {
            // 纳西妲之戒的减伤
            if (buff(RingOfNahida.Nahida.class) != null) {
                dmg /= RingOfNahida.elementalMastery(Dungeon.hero);
            }
            if (buff(LingeringMagicTracker.class) != null) {
                dmg /= 10;
            }
        }

        //如果玩家拥有昏睡状态，则解除昏睡状态，并显示提示信息
        if (this.buff(Drowsy.class) != null) {
            Buff.detach(this, Drowsy.class);
            GLog.w(Messages.get(this, "pain_resist"));
        }

        //temporarily assign to a float to avoid rounding a bunch
        float damage = dmg;

        //如果伤害不是来自角色，则根据耐久状态调整伤害
        Endure.EndureTracker endure = buff(Endure.EndureTracker.class);
        if (!(src instanceof Char)) {
            //reduce damage here if it isn't coming from a character (if it is we already reduced it)
            if (endure != null) {
                damage = endure.adjustDamageTaken(dmg);
            }
            //the same also applies to challenge scroll damage reduction
            //如果玩家拥有挑战卷轴，则减少伤害
            if (buff(ScrollOfChallenge.ChallengeArena.class) != null) {
                damage *= 0.67f;
            }
            //and to monk meditate damage reduction
            //如果玩家拥有武僧冥想增益，则减少伤害
            if (buff(MonkEnergy.MonkAbility.Meditate.MeditateResistance.class) != null) {
                damage *= 0.2f;
            }
        }

        //unused, could be removed
        CapeOfThorns.Thorns thorns = buff(CapeOfThorns.Thorns.class);
        if (thorns != null) {
            damage = thorns.proc((int) damage, (src instanceof Char ? (Char) src : null), this);
        }

        //如果玩家拥有战士食物免疫增益，则减少伤害
        if (buff(Talent.WarriorFoodImmunity.class) != null) {
            if (pointsInTalent(Talent.IRON_STOMACH) == 1) {
                damage /= 3f;
            } else if (pointsInTalent(Talent.IRON_STOMACH) == 2) {
                damage /= 100f;
            }
        }

        //将伤害值四舍五入
        dmg = Math.round(damage);

        //we ceil this one to avoid letting the player easily take 0 dmg from tenacity early
        //根据防御者戒指的增益，增加伤害
        dmg = (int) Math.ceil(dmg * RingOfDefender.damageMultiplier(this));

        if (buff(IronRing.Ironring.class) != null) {
            float maxdmg = IronRing.maxHurtRate(Dungeon.hero) * HT;
            dmg = (int) (dmg > maxdmg ? maxdmg : dmg);
        }

        //记录受伤前后的生命值
        int preHP = HP + shielding();
        if (src instanceof Hunger) {
            preHP -= shielding();
        }
        
        // 金蝉脱壳：免疫致命伤害，在原位置留下镜像，英雄随机瞬移
        if (subClass == HeroSubClass.MAGICIAN 
                && hasTalent(Talent.GOLDEN_CICADA)
                && buff(Talent.GoldenCicadaCooldown.class) == null
                && preHP - dmg <= 0) {
            int oldPos = pos;
            
            // 随机瞬移（不消耗回合）
            int count = 20;
            int newPos = -1;
            do {
                newPos = Dungeon.level.randomRespawnCell(this);
                if (count-- <= 0) {
                    break;
                }
            } while (newPos == -1 || Dungeon.level.secret[newPos]);
            
            // 只有成功找到传送位置时才触发金蝉脱壳效果
            if (newPos != -1) {
                ScrollOfTeleportation.appear(this, newPos);
                Dungeon.level.occupyCell(this);
                Buff.detach(this, Roots.class);
                Dungeon.observe();
                GameScene.updateFog();
                
                // 在英雄原位置生成镜像，不隐身，并立即攻击
                if (Dungeon.level.passable[oldPos] && Actor.findChar(oldPos) == null) {
                    MirrorImage mob = new MirrorImage();
                    mob.duplicate(this, false);
                    GameScene.add(mob);
                    ScrollOfTeleportation.appear(mob, oldPos);
                    mob.updateSwapReady(); // 立即检查并显示粒子效果
                    
                    // 镜像立即攻击周围敌人（不消耗回合）
                    for (int i : PathFinder.NEIGHBOURS8) {
                        Char enemy = Actor.findChar(oldPos + i);
                        if (enemy != null && enemy.alignment == Alignment.ENEMY) {
                            mob.attack(enemy);
                        }
                    }
                }
                
                float cooldownTurns = 500f - 100f * pointsInTalent(Talent.GOLDEN_CICADA);
                Buff.affect(this, Talent.GoldenCicadaCooldown.class, cooldownTurns);
                GLog.p(Messages.get(Talent.class, "golden_cicada_trigger"));
                return;
            }
            // 如果找不到传送位置，金蝉脱壳效果失败，继续正常伤害流程
        }
        
        //计算实际受到的伤害
        super.damage(dmg, src);

        // 永绽玫瑰的反伤
        if (src instanceof Mob && src != this) {
            int rec = (int) (dmg * BloomingRose.reflect(this));
            if (rec > 0) {
                ((Mob) src).damage(rec, this);
            }
        }

        int postHP = HP + shielding();
        if (src instanceof Hunger) {
            postHP -= shielding();
        }
        int effectiveDamage = preHP - postHP;

        //如果实际受到的伤害为0，则不进行后续处理
        if (effectiveDamage <= 0) {
            return;
        }

        //如果玩家处于决斗状态，则增加伤害值
        if (buff(Challenge.DuelParticipant.class) != null) {
            buff(Challenge.DuelParticipant.class).addDamage(effectiveDamage);
        }

        //flash red when hit for serious damage.
        //计算受到的伤害百分比和剩余生命值百分比
        float percentDMG = effectiveDamage / (float) preHP; //percent of current HP that was taken
        float percentHP = 1 - ((HT - postHP) / (float) HT); //percent health after damage was taken
        // The flash intensity increases primarily based on damage taken and secondarily on missing HP.
        //计算闪烁强度
        float flashIntensity = 0.25f * (percentDMG * percentDMG) / percentHP;
        //if the intensity is very low don't flash at all
        //如果闪烁强度非常低，则不闪烁
        if (flashIntensity >= 0.05f) {
            flashIntensity = Math.min(1 / 3f, flashIntensity); //cap intensity at 1/3
            //闪烁效果
            GameScene.flash((int) (0xFF * flashIntensity) << 16);
            if (isAlive()) {
                //根据闪烁强度播放不同的音效
                if (flashIntensity >= 1 / 6f) {
                    Sample.INSTANCE.play(Assets.Sounds.HEALTH_CRITICAL, 1 / 3f + flashIntensity * 2f);
                } else {
                    Sample.INSTANCE.play(Assets.Sounds.HEALTH_WARN, 1 / 3f + flashIntensity * 4f);
                }
                //hero gets interrupted on taking serious damage, regardless of any other factor
                //受到严重伤害时，无论其他因素如何，都会中断
                interrupt();
                damageInterrupt = true;
            }
        }
    }

    public void checkVisibleMobs() {
        ArrayList<Mob> visible = new ArrayList<>();

        boolean newMob = false;

        Mob target = null;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (fieldOfView[m.pos] && m.landmark() != null) {
                Notes.add(m.landmark());
            }

            if (fieldOfView[m.pos] && m.alignment == Alignment.ENEMY) {
                visible.add(m);
                if (!visibleEnemies.contains(m)) {
                    newMob = true;
                }

                //only do a simple check for mind visioned enemies, better performance
                if ((!mindVisionEnemies.contains(m) && QuickSlotButton.autoAim(m) != -1)
                        || (mindVisionEnemies.contains(m) && new Ballistica(pos, m.pos, Ballistica.PROJECTILE).collisionPos == m.pos)) {
                    if (target == null) {
                        target = m;
                    } else if (distance(target) > distance(m)) {
                        target = m;
                    }
                    if (m instanceof Snake && Dungeon.level.distance(m.pos, pos) <= 4
                            && !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_EXAMINING)) {
                        GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_EXAMINING);
                        //we set to read here to prevent this message popping up a bunch
                        Document.ADVENTURERS_GUIDE.readPage(Document.GUIDE_EXAMINING);
                    }
                }
            }
        }

        Char lastTarget = QuickSlotButton.lastTarget;
        if (target != null && (lastTarget == null
                || !lastTarget.isAlive() || !lastTarget.isActive()
                || lastTarget.alignment == Alignment.ALLY
                || !fieldOfView[lastTarget.pos])) {
            QuickSlotButton.target(target);
        }

        if (newMob) {
            if (resting) {
                Dungeon.observe();
            }
            interrupt();
        }

        visibleEnemies = visible;

        //we also scan for blob landmarks here
        for (Blob b : Dungeon.level.blobs.values().toArray(new Blob[0])) {
            if (b.volume > 0 && b.landmark() != null && !Notes.contains(b.landmark())) {
                int cell;
                boolean found = false;
                //if a single cell within the blob is visible, we add the landmark
                for (int i = b.area.top; i < b.area.bottom; i++) {
                    for (int j = b.area.left; j < b.area.right; j++) {
                        cell = j + i * Dungeon.level.width();
                        if (fieldOfView[cell] && b.cur[cell] > 0) {
                            Notes.add(b.landmark());
                            found = true;
                            break;
                        }
                    }
                    if (found) {
                        break;
                    }
                }

                //Clear blobs that only exist for landmarks.
                // Might want to make this a properly if it's used more
                if (found && b instanceof WeakFloorRoom.WellID) {
                    b.fullyClear();
                }
            }
        }
    }

    public int visibleEnemies() {
        return visibleEnemies.size();
    }

    public int invisibilityEnemies() {
        int inv = 0;
        for (Mob i : Dungeon.hero.visibleEnemies) {
            if (i.buff(Invisibility.class) != null) {
                inv++;
            }
        }
        return inv;
    }

    public Mob visibleEnemy(int index) {
        return visibleEnemies.get(index % visibleEnemies.size());
    }

    public ArrayList<Mob> getVisibleEnemies() {
        return new ArrayList<>(visibleEnemies);
    }

    private boolean walkingToVisibleTrapInFog = false;

    //FIXME this is a fairly crude way to track this, really it would be nice to have a short
    //history of hero actions
    public boolean justMoved = false;

    // Movement may reveal invisible enemies; store pending collision target here.
    private Char collisionTarget = null;

    private boolean getCloser(final int target) {
        // clear stale collision state every move attempt
        collisionTarget = null;
        // 禁止原地踏步
        if (target == pos) {
            return false;
        }
        // 缠绕无法行动
        if (rooted) {
            PixelScene.shake(1, 1f);
            return false;
        }
        // 初始化下一步目标
        int step = -1;
        // 如果目标相邻
        if (Dungeon.level.adjacent(pos, target)) {
            // 清空路径 
            path = null;
            // 如果目标在视野内
            Char occupant = Actor.findChar(target);
            if (occupant == null) {
                // 如果 目标可走 则把目标设为下一步
                if (Dungeon.level.passable[target] || Dungeon.level.avoid[target]) {
                    step = target;
                }
                // 如果 目标为陷阱 则返回false
                if (walkingToVisibleTrapInFog
                        && Dungeon.level.traps.get(target) != null
                        && Dungeon.level.traps.get(target).visible
                        && Dungeon.level.traps.get(target).active) {
                    return false;
                }
            } else {
                if (attemptCollisionAttack(occupant)) {
                    return false;
                }
                if (occupant.alignment == Alignment.ALLY) {
                    interact(occupant);
                    return false;
                }
                handle(occupant.pos);
                return false;
            }
        } // 如果目标不相邻
        else {
            // 默认不存在可用路径
            boolean newPath = false;
            // 如果（初次寻路、无路可走、到达附近）则重新寻路
            if (path == null || path.isEmpty() || !Dungeon.level.adjacent(pos, path.getFirst())) {
                newPath = true;
            } // 如果 目标移动 则重新寻路
            else if (path.getLast() != target) {
                newPath = true;
            } // 如果 撞向生物 则特殊处理
            else if (Actor.findChar(path.get(0)) != null) {
                Char ch = Actor.findChar(path.get(0));
                if (attemptCollisionAttack(ch)) {
                    path = null;
                    return false;
                } else if (ch.alignment == Alignment.ALLY) {
                    // 尝试与其交互
                    interact(ch);
                    path = null;
                    return false;
                } else {
                    newPath = true;
                }
            } // 如果 撞向障碍 则重新寻路
            else if (!Dungeon.level.passable[path.get(0)]) {
                newPath = true;
            }
            // 如果需要新的路径
            if (newPath) {
                // 读取地牢地图
                int len = Dungeon.level.length();
                boolean[] p = Dungeon.level.passable;
                boolean[] v = Dungeon.level.visited;
                boolean[] m = Dungeon.level.mapped;
                boolean[] passable = new boolean[len];
                // 遍历获取可走路径表
                for (int i = 0; i < len; i++) {
                    // 合并本格信息：仅将隐身敌人视为可穿越，其他仍按正常阻挡
                    passable[i] = (p[i] || canIgnoreEnemyForPath(i)) && (v[i] || m[i]);
                }
                // 调用寻路器寻路
                PathFinder.Path newpath = Dungeon.findPath(this, target, passable, fieldOfView, true);
                if (newpath != null && path != null && newpath.size() > 2 * path.size()) {
                    path = null;
                } else {
                    path = newpath;
                }
            }
            // 如果规划不出路径，则返回false
            if (path == null) {
                return false;
            }
            // 把路径的第一步设为下一步
            step = path.removeFirst();

        }
        // 如果存在下一步
        if (step != -1) {
            //delay 先按回合计，花费时再除以速度，供竖井判定用真实时长
            float delay = 1;
            // 如果处于加速状态，则加速
            if (buff(GreaterHaste.class) != null) {
                delay = 0;
            }
            // 如果踩到虚空，则特殊处理
            if (Dungeon.level.pit[step] && !Dungeon.level.solid[step]
                    && (!flying || buff(Levitation.class) != null && buff(Levitation.class).detachesWithinDelay(delay / speed()))) {
                if (!Chasm.jumpConfirmed) {
                    Chasm.heroJump(this);
                    interrupt();
                } else {
                    flying = false;
                    remove(buff(Levitation.class)); //directly remove to prevent cell pressing
                    Chasm.heroFall(target);
                }
                canSelfTrample = false;
                return false;
            }
            // 如果下一步被角色占据
            if (findChar(step) instanceof Char) {
                Char ch = findChar(step);
                if (attemptCollisionAttack(ch)) {
                    return false;
                } else if (ch.alignment == Alignment.ALLY) {
                    interact(ch);
                    return false;
                } else if (isInvisibleEnemy(ch)) {
                    // 如果是隐形敌人但无法攻击，允许继续移动（路径规划时已将其视为可穿越）
                    // 继续执行移动逻辑
                } else {
                    path = null;
                    return false;
                }
            }
            // 处理加速状态
            if (buff(GreaterHaste.class) != null) {
                buff(GreaterHaste.class).spendMove();
            }
            // 处理疾行者的动量
            if (subClass == HeroSubClass.FREERUNNER) {
                Buff.affect(this, Momentum.class).gainStack();
            }
            // 移动（贴图用旧坐标起跳）
            int oldPos = pos;
            move(step);
            sprite.move(oldPos, pos);
            // 处理移动延迟
            spend(delay / speed());
            justMoved = true;
            // 自动搜索
            search(false);

            return true;
        } // 如果不存在下一步
        else {
            return false;
        }

    }

    private boolean canIgnoreEnemyForPath(int cell) {
        Char ch = Actor.findChar(cell);
        return ch != null && isInvisibleEnemy(ch);
    }

    private boolean attemptCollisionAttack(Char ch) {
        if (!isInvisibleEnemy(ch) || !canAttack(ch)) {
            return false;
        }
        collisionTarget = ch;
        return true;
    }

    private boolean isInvisibleEnemy(Char ch) {
        return ch != null && ch.isAlive()
                && ch.alignment == Alignment.ENEMY
                && (ch.buff(Invisibility.class) != null || ch.invisible > 0);
    }

    private boolean isEnemyAlive(Char ch) {
        return ch != null && ch.isAlive() && ch.alignment == Alignment.ENEMY;
    }

    public boolean handle(int cell) {

        if (cell == -1) {
            return false;
        }

        if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
            fieldOfView = new boolean[Dungeon.level.length()];
            Dungeon.level.updateFieldOfView(this, fieldOfView);
        }

        if (!Dungeon.level.visited[cell] && !Dungeon.level.mapped[cell]
                && Dungeon.level.traps.get(cell) != null
                && Dungeon.level.traps.get(cell).visible
                && Dungeon.level.traps.get(cell).active) {
            walkingToVisibleTrapInFog = true;
        } else {
            walkingToVisibleTrapInFog = false;
        }

        Char ch = Actor.findChar(cell);
        Heap heap = Dungeon.level.heaps.get(cell);

        if (Dungeon.level.map[cell] == Terrain.ALCHEMY && cell != pos) {

            curAction = new HeroAction.Alchemy(cell);

        } else if (ch instanceof Mob && (fieldOfView[cell] || Char.hasProp(ch, Property.OBJECT)) && (!isInvisibleEnemy(ch) || canAttack(ch))) {

            if (((Mob) ch).heroShouldInteract()) {
                curAction = new HeroAction.Interact(ch);
            } else {
                curAction = new HeroAction.Attack(ch);

            }

            //TODO perhaps only trigger this if hero is already adjacent? reducing mistaps
        } else if (Dungeon.level instanceof MiningLevel
                && belongings.getItem(Pickaxe.class
                ) != null
                && (Dungeon.level.map[cell] == Terrain.WALL
                || Dungeon.level.map[cell] == Terrain.WALL_DECO
                || Dungeon.level.map[cell] == Terrain.MINE_CRYSTAL
                || Dungeon.level.map[cell] == Terrain.MINE_BOULDER)) {

            curAction = new HeroAction.Mine(cell);

        } else if (heap != null
                //moving to an item doesn't auto-pickup when enemies are near...
                && (visibleEnemies.size() == 0 || cell == pos
                || //...but only for standard heaps. Chests and similar open as normal.
                (heap.type != Type.HEAP && heap.type != Type.FOR_SALE))) {

            switch (heap.type) {
                case HEAP:
                    curAction = new HeroAction.PickUp(cell);
                    break;
                case FOR_SALE:
                    curAction = heap.size() == 1 && heap.peek().value() > 0
                            ? new HeroAction.Buy(cell)
                            : new HeroAction.PickUp(cell);
                    break;
                default:
                    curAction = new HeroAction.OpenChest(cell);
            }

        } else if (Dungeon.level.map[cell] == Terrain.LOCKED_DOOR
                || Dungeon.level.map[cell] == Terrain.HERO_LKD_DR
                || Dungeon.level.map[cell] == Terrain.CRYSTAL_DOOR
                || Dungeon.level.map[cell] == Terrain.LOCKED_EXIT) {

            curAction = new HeroAction.Unlock(cell);

        } else if (Dungeon.level.getTransition(cell) != null
                //moving to a transition doesn't automatically trigger it when enemies are near
                && (visibleEnemies.size() == 0 || cell == pos)
                && !Dungeon.level.locked
                && !Dungeon.level.plants.containsKey(cell)
                && (Dungeon.depth < 26 || Dungeon.level.getTransition(cell).type == LevelTransition.Type.REGULAR_ENTRANCE)) {

            curAction = new HeroAction.LvlTransition(cell);

        } else {

            curAction = new HeroAction.Move(cell);
            lastAction = null;

        }

        return true;
    }

    public void earnExp(int exp, Class source) {
        // 经验地牢挑战
        boolean dropsuccess = false;
        if (Dungeon.isCheated(Cheat.XP_DUNGEON)) {
            // 如果英雄有bless buff则经验值翻倍
            if(this.buffs(Bless.class)!=null){
                exp *= 2;
            }
            for (int i = 0; i < exp / 100; i++) {
                Item scroll = new ScrollOfUpgrade();
                Dungeon.level.drop(scroll, pos);
                dropsuccess = true;
            }
            if (Random.Int(100) < exp) {
                Item scroll = new ScrollOfUpgrade();
                Dungeon.level.drop(scroll, pos);
                dropsuccess = true;
            }
            if (dropsuccess) {
                new Flare(7, 100).color(0x00FF00, true).show(sprite, 5f);
                new Flare(11, 100).color(0xFF0000, true).show(sprite, 5f);
                new Flare(13, 100).color(0x0000FF, true).show(sprite, 5f);

            }
        }
        // 百亿补贴之戒
        if (buff(RingOfDiscount.Discount.class) != null) {
            Ring.refreshAllEquippedOfType(this, RingOfDiscount.class);
        }

        //xp granted by ascension challenge is only for on-exp gain effects
        if (source != AscensionChallenge.class) {
            this.exp += exp;
        }

        float percent = exp / (float) maxExp();

        EtherealChains.chainsRecharge chains = buff(EtherealChains.chainsRecharge.class);
        if (chains != null) {
            chains.gainExp(percent);
        }

        HornOfPlenty.hornRecharge horn = buff(HornOfPlenty.hornRecharge.class);
        if (horn != null) {
            horn.gainCharge(percent);

        }

        AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
        if (kit != null) {
            kit.gainCharge(percent);

        }

        MasterThievesArmband.Thievery armband = buff(MasterThievesArmband.Thievery.class);
        if (armband != null) {
            armband.gainCharge(percent);

        }

        Berserk berserk = buff(Berserk.class);
        if (berserk != null) {
            berserk.recover(percent);

        }

        if (source != PotionOfExperience.class) {
            for (Item i : belongings) {
                i.onHeroGainExp(percent, this);
            }

            if (buff(Talent.RejuvenatingStepsFurrow.class
            ) != null) {
                buff(Talent.RejuvenatingStepsFurrow.class
                ).countDown(percent * 200f);
                if (buff(Talent.RejuvenatingStepsFurrow.class
                ).count() <= 0) {
                    buff(Talent.RejuvenatingStepsFurrow.class
                    ).detach();
                }
            }
            if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class
            ) != null) {
                buff(ElementalStrike.ElementalStrikeFurrowCounter.class
                ).countDown(percent * 20f);
                if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class
                ).count() <= 0) {
                    buff(ElementalStrike.ElementalStrikeFurrowCounter.class
                    ).detach();
                }
            }
            if (buff(HallowedGround.HallowedFurrowTracker.class
            ) != null) {
                buff(HallowedGround.HallowedFurrowTracker.class
                ).countDown(percent * 100f);
                if (buff(HallowedGround.HallowedFurrowTracker.class
                ).count() <= 0) {
                    buff(HallowedGround.HallowedFurrowTracker.class
                    ).detach();
                }
            }
        }

        boolean levelUp = false;
        while (this.exp >= maxExp()) {
            this.exp -= maxExp();

            if (buff(Talent.WandPreservationCounter.class
            ) != null
                    && pointsInTalent(Talent.WAND_PRESERVATION) == 2) {
                buff(Talent.WandPreservationCounter.class
                ).detach();
            }

            if (lvl < MAX_LEVEL || Dungeon.isCheated(Cheat.XP_DUNGEON)) {
                lvl++;
                levelUp = true;

                // 斩杀线挑战：升级时偿还金币
                if (Dungeon.isChallenged(Challenges.ALICE_THRESHOLD)) {
                    AliceThresholdBuff debtBuff = buff(AliceThresholdBuff.class);
                    if (debtBuff != null) {
                        debtBuff.onLevelUp(lvl);
                    }
                }

                if (buff(ElixirOfMight.HTBoost.class
                ) != null) {
                    buff(ElixirOfMight.HTBoost.class
                    ).onLevelUp();
                }

                updateHT(true);
                attackSkill++;
                defenseSkill++;

                if (lvl % 5 == 0) {
                    // 在英雄脚下生成一个随机戒指
                    // 戒指至少为 lv/5 级，若不足则补满
                    Item item = Generator.random(Generator.Category.RING);
                    int minLevel = lvl / 5;
                    if (item.level() < minLevel) {
                        item.level(minLevel);
                    }
                    item.doPickUp(this);
                    spend(- Item.TIME_TO_PICK_UP());
                }else{
                    // 在英雄脚下生成宝珠
                    // 保底1个，然后进行 lv 次判定，每次有10%几率使宝珠数量+1
                    Item item = new OriginGem();
                    int quantity = 1; // 保底1个
                    for (int i = 0; i < lvl; i++) {
                        if (Random.Float() < 0.1f) {
                            quantity++;
                        }
                    }
                    item.quantity(quantity);
                    item.doPickUp(this);
                    spend(-Item.TIME_TO_PICK_UP());
                }

            } else {
                Buff.prolong(this, Bless.class,
                        Bless.DURATION);
                this.exp = 0;

                GLog.newLine();
                GLog.p(Messages.get(this, "level_cap"));
                Sample.INSTANCE.play(Assets.Sounds.LEVELUP);

            }

            //如果装备了能量之戒则提供一个生命回复和充能buff
            if (RingOfEnergy.LevelUpBuff(this) > 0) {
                Healing healing = Buff.affect(this, Healing.class);
                healing.setHeal((int) (RingOfEnergy.LevelUpBuff(this) * 0.18 * this.HT), 0.1f, 0);
                healing.applyVialEffect();
                Buff.affect(this, Recharging.class, (int) (RingOfEnergy.LevelUpBuff(this) * 0.5 * this.lvl));
                Buff.affect(this, ArtifactRecharge.class).set((int) (RingOfEnergy.LevelUpBuff(this) * 0.5 * this.lvl)).ignoreHornOfPlenty = false;
            }
        }

        if (levelUp) {

            if (sprite != null) {
                GLog.newLine();
                GLog.p(Messages.get(this, "new_level"));
                sprite
                        .showStatus(CharSprite.POSITIVE, Messages.get(Hero.class,
                                "level_up"));
                Sample.INSTANCE.play(Assets.Sounds.LEVELUP);
                if (lvl < Talent.tierLevelThresholds[Talent.MAX_TALENT_TIERS + 1]) {
                    GLog.newLine();
                    GLog.p(Messages.get(this, "new_talent"));
                    StatusPane.talentBlink = 10f;
                    WndHero.lastIdx = 1;
                }
            }

            Item.updateQuickslot();

            Badges.validateLevelReached();
        }
    }

    public int maxExp() {
        return maxExp(lvl);
    }

    public static int maxExp(int lvl) {
        return 5 + lvl * 5;
    }

    public boolean isStarving() {
        return Buff.affect(this, Hunger.class
        ).isStarving();
    }

    @Override
    public boolean add(Buff buff) {

		if (buff.type == Buff.buffType.NEGATIVE &&
				(buff(TimekeepersHourglass.timeStasis.class) != null || buff(TimeStasis.class) != null)) {
			return false;
		}

        boolean added = super.add(buff);

        if (sprite != null && added) {
            String msg = buff.heroMessage();
            if (msg != null) {
                GLog.w(msg);
            }

            if (buff instanceof Paralysis || buff instanceof Vertigo) {
                interrupt();
            }

        }

        BuffIndicator.refreshHero();

        return added;
    }

    @Override
    public boolean remove(Buff buff) {
        if (super.remove(buff)) {
            BuffIndicator.refreshHero();
            return true;
        }
        return false;
    }

    @Override
    protected synchronized void onRemove() {
        //与父类一致，但决斗武器充能不销毁，留给排行榜展示
        for (Buff buff : buffs()) {
            if (buff instanceof MeleeWeapon.Charger) {
                Actor.remove(buff);
            } else {
                buff.detach();
            }
        }
    }

    @Override
    public void die(Object cause) {

        curAction = null;

        Ankh ankh = null;

        //look for ankhs in player inventory, prioritize ones which are blessed.
        for (Ankh i : belongings.getAllItems(Ankh.class)) {
            if (ankh == null || i.isBlessed()) {
                ankh = i;
            }
        }

        // 饿了么广告复活
        if (buff(AdBonus.class) != null && buff(AdBonus.class).getType() == AdType.TAKEOUT) {
            interrupt();
            this.HP = 2;
            SpellSprite.show(this, SpellSprite.ANKH);
            GameScene.flash(0x80FFFF40);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
            GLog.w(Messages.get(this, "revive_ele"));
            // 只有当没有开启任何挑战，或者开启了任意作弊时才会生效
            if (Challenges.activeChallenges() == 0 || Cheat.activeCheat() != 0) {
                float hunger = Hunger.STARVING - this.buff(Hunger.class).hunger();
                // 添加一个数值为(HT * hunger / Hunger.STARVING)的护盾
                int shield = (int) (this.HT * hunger / Hunger.STARVING);
                shield = shield < 0 ? 0 : shield;
                Buff.affect(this, Barrier.class).setShield(shield);
                // 将饥饿值设置为Hunger.STARVING
                this.buff(Hunger.class).setHunger(Hunger.STARVING);
            }
            buff(AdBonus.class).detach();
            for (Char ch : Actor.chars()) {
                if (ch instanceof DriedRose.GhostHero) {
                    ((DriedRose.GhostHero) ch).sayAnhk();
                }
            }
            return;
        }

        if (ankh != null) {
            interrupt();
            if (ankh.isBlessed()) {
                this.HP = HT / 4;

                PotionOfHealing.cure(this);
                Buff.prolong(this, Invulnerability.class, Invulnerability.DURATION);

                SpellSprite.show(this, SpellSprite.ANKH);
                GameScene.flash(0x80FFFF40);
                Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
                GLog.w(Messages.get(this, "revive"));
                Statistics.ankhsUsed++;
                Catalog.countUse(Ankh.class);

                ankh.detach(belongings.backpack);

                for (Char ch : Actor.chars()) {
                    if (ch instanceof DriedRose.GhostHero) {
                        ((DriedRose.GhostHero) ch).sayAnhk();
                        return;
                    }
                }
            } else {

                // this is hacky, basically we want to declare that a wndResurrect exists before
                // it actually gets created. This is important so that the game knows to not
                // delete the run or submit it to rankings, because a WndResurrect is about to
                // exist
                // this is needed because the actual creation of the window is delayed here
                WndResurrect.instance = new Object();
                Ankh finalAnkh = ankh;
                Game.runOnRenderThread(new Callback() {
                    @Override
                    public void call() {
                        GameScene.show(new WndResurrect(finalAnkh));
                    }
                });

                if (cause instanceof Hero.Doom) {
                    ((Hero.Doom) cause).onDeath();

                }

                SacrificialFire.Marked sacMark = buff(SacrificialFire.Marked.class);
                if (sacMark != null) {
                    sacMark.detach();
                }

            }
            return;
        }

        Actor.fixTime();
        super.die(cause);
        reallyDie(cause);

    }

    public static void reallyDie(Object cause) {

        int length = Dungeon.level.length();
        int[] map = Dungeon.level.map;
        boolean[] visited = Dungeon.level.visited;
        boolean[] discoverable = Dungeon.level.discoverable;

        for (int i = 0; i < length; i++) {

            int terr = map[i];

            if (discoverable[i]) {

                visited[i] = true;
                if ((Terrain.flags[terr] & Terrain.SECRET) != 0) {
                    Dungeon.level.discover(i);
                }
            }
        }

        Bones.leave();

        Dungeon.observe();
        GameScene.updateFog();

        Dungeon.hero.belongings.identify();

        int pos = Dungeon.hero.pos;

        ArrayList<Integer> passable = new ArrayList<>();
        for (Integer ofs : PathFinder.NEIGHBOURS8) {
            int cell = pos + ofs;
            if ((Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) && Dungeon.level.heaps.get(cell) == null) {
                passable.add(cell);
            }
        }
        Collections.shuffle(passable);

        ArrayList<Item> items = new ArrayList<>(Dungeon.hero.belongings.backpack.items);
        for (Integer cell : passable) {
            if (items.isEmpty()) {
                break;
            }

            Item item = Random.element(items);
            Dungeon.level.drop(item, cell).sprite.drop(pos);
            items.remove(item);
        }

        for (Char c : Actor.chars()) {
            if (c instanceof DriedRose.GhostHero) {
                ((DriedRose.GhostHero) c).sayHeroKilled();
            }
        }

        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                GameScene.gameOver();
                Sample.INSTANCE.play(Assets.Sounds.DEATH);
            }
        });

        if (cause instanceof Hero.Doom) {
            ((Hero.Doom) cause).onDeath();
        }

        Dungeon.deleteGame(GamesInProgress.curSlot, true);
    }

    //effectively cache this buff to prevent having to call buff(...) a bunch.
    //This is relevant because we call isAlive during drawing, which has both performance
    //and thread coordination implications if that method calls buff(...) frequently
    private Berserk berserk;

    @Override
    public boolean isAlive() {

        if (HP <= 0) {
            if (berserk == null) {
                berserk = buff(Berserk.class
                );
            }
            return berserk != null && berserk.berserking();
        } else {
            berserk = null;
            return super.isAlive();
        }
    }

    @Override
    public void move(int step, boolean travelling) {
        boolean wasHighGrass = Dungeon.level.map[step] == Terrain.HIGH_GRASS;

        super.move(step, travelling);

        if (!flying && travelling) {
            if (Dungeon.level.water[pos]) {
                Sample.INSTANCE.play(Assets.Sounds.WATER, 1, Random.Float(0.8f, 1.25f));
            } else if (Dungeon.level.map[pos] == Terrain.EMPTY_SP) {
                Sample.INSTANCE.play(Assets.Sounds.STURDY, 1, Random.Float(0.96f, 1.05f));
            } else if (Dungeon.level.map[pos] == Terrain.GRASS
                    || Dungeon.level.map[pos] == Terrain.EMBERS
                    || Dungeon.level.map[pos] == Terrain.FURROWED_GRASS) {
                if (step == pos && wasHighGrass) {
                    Sample.INSTANCE.play(Assets.Sounds.TRAMPLE, 1, Random.Float(0.96f, 1.05f));
                } else {
                    Sample.INSTANCE.play(Assets.Sounds.GRASS, 1, Random.Float(0.96f, 1.05f));
                }
            } else {
                Sample.INSTANCE.play(Assets.Sounds.STEP, 1, Random.Float(0.96f, 1.05f));
            }
        }
    }

    @Override
    public void onAttackComplete() {

        if (attackTarget == null) {
            curAction = null;
            super.onAttackComplete();
            return;
        }

        AttackIndicator.target(attackTarget);
        boolean wasEnemy = attackTarget.alignment == Alignment.ENEMY
                || (attackTarget instanceof Mimic && attackTarget.alignment == Alignment.NEUTRAL);

		boolean hit = attack(attackTarget);
		
		Invisibility.dispel();
		spend( attackDelay() );

		if (hit && subClass == HeroSubClass.GLADIATOR && wasEnemy){
			Buff.affect( this, Combo.class ).hit(attackTarget);
		}

        if (hit && heroClass == HeroClass.DUELIST && wasEnemy) {
            Buff.affect(this, Sai.ComboStrikeTracker.class
            ).addHit(attackTarget);
        }

        curAction = null;
		attackTarget = null;

        super.onAttackComplete();
    }

    @Override
    public void onMotionComplete() {
        GameScene.checkKeyHold();
    }

    @Override
    public void onOperateComplete() {

        if (curAction instanceof HeroAction.Unlock) {

            int doorCell = ((HeroAction.Unlock) curAction).dst;
            int door = Dungeon.level.map[doorCell];

            SkeletonKey.keyRecharge skele = buff(SkeletonKey.keyRecharge.class);
            SkeletonKey.KeyReplacementTracker keyUseTrack = buff(SkeletonKey.KeyReplacementTracker.class);

            if (skele != null && skele.isCursed() && Random.Int(6) != 0) {
                GLog.n(Messages.get(this, "key_distracted"));
                spendAndNext(2 * Key.TIME_TO_UNLOCK);
                Buff.affect(this, Hunger.class).affectHunger(-4);
            } else if (Dungeon.level.distance(pos, doorCell) <= 1) {
                boolean hasKey = true;
                if (Dungeon.branch != 0) {
                    hasKey = false;
                } else if (door == Terrain.LOCKED_DOOR) {
                    hasKey = Notes.remove(new IronKey(Dungeon.depth));
                    if (hasKey) {
                        if (keyUseTrack != null) {
                            keyUseTrack.processIronLockOpened();
                        }
                        Level.set(doorCell, Terrain.DOOR);
                    }
                } else if (door == Terrain.HERO_LKD_DR) {
                    hasKey = true;
                    Level.set(doorCell, Terrain.DOOR);
                    GLog.i(Messages.get(SkeletonKey.class, "force_lock"));
                } else if (door == Terrain.CRYSTAL_DOOR) {
                    hasKey = Notes.remove(new CrystalKey(Dungeon.depth));
                    if (hasKey) {
                        if (keyUseTrack != null) {
                            keyUseTrack.processCrystalLockOpened();
                        }
                        Level.set(doorCell, Terrain.EMPTY);
                        Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
                        CellEmitter.get(doorCell).start(Speck.factory(Speck.DISCOVER), 0.025f, 20);
                    }
                } else {
                    hasKey = Notes.remove(new WornKey(Dungeon.depth));
                    if (hasKey) {
                        Level.set(doorCell, Terrain.UNLOCKED_EXIT);
                    }
                }

                if (hasKey) {
                    GameScene.updateKeyDisplay();
                    GameScene.updateMap(doorCell);
                    spend(Key.TIME_TO_UNLOCK);
                }
            }

        } else if (curAction instanceof HeroAction.OpenChest) {

            Heap heap = Dungeon.level.heaps.get(((HeroAction.OpenChest) curAction).dst);
            SkeletonKey.keyRecharge skele = buff(SkeletonKey.keyRecharge.class);
            SkeletonKey.KeyReplacementTracker keyUseTrack = buff(SkeletonKey.KeyReplacementTracker.class);

            if (skele != null && skele.isCursed()
                    && (heap.type == Type.LOCKED_CHEST || heap.type == Type.CRYSTAL_CHEST)
                    && Random.Int(6) != 0) {
                GLog.n(Messages.get(this, "key_distracted"));
                spend(2 * Key.TIME_TO_UNLOCK);
                Buff.affect(this, Hunger.class).affectHunger(-4);
            } else if (Dungeon.level.distance(pos, heap.pos) <= 1) {
                boolean hasKey = true;
                if (heap.type == Type.SKELETON || heap.type == Type.REMAINS) {
                    Sample.INSTANCE.play(Assets.Sounds.BONES);
                } else if (heap.type == Type.LOCKED_CHEST) {
                    hasKey = Dungeon.branch == 0 && Notes.remove(new GoldenKey(Dungeon.depth));
                    if (hasKey && keyUseTrack != null) {
                        keyUseTrack.processGoldLockOpened();
                    }
                } else if (heap.type == Type.CRYSTAL_CHEST) {
                    hasKey = Dungeon.branch == 0 && Notes.remove(new CrystalKey(Dungeon.depth));
                    if (hasKey && keyUseTrack != null) {
                        keyUseTrack.processCrystalLockOpened();
                    }
                }

                if (hasKey) {
                    GameScene.updateKeyDisplay();
                    heap.open(this);
                    spend(Key.TIME_TO_UNLOCK);
                }
            }

        }
        curAction = null;

        if (!ready) {
            super.onOperateComplete();
        }
    }

    public boolean search(boolean intentional) {

        if (!isAlive()) {
            return false;
        }

        boolean smthFound = false;

        boolean circular = pointsInTalent(Talent.WIDE_SEARCH) == 1;
        int distance = heroClass == HeroClass.ROGUE ? 2 : 1;
        if (hasTalent(Talent.WIDE_SEARCH)) {
            distance++;

        }

        boolean foresight = buff(Foresight.class
        ) != null;
        boolean foresightScan = foresight && !Dungeon.level.mapped[pos];

        if (foresightScan) {
            Dungeon.level.mapped[pos] = true;
        }

        if (foresight) {
            distance = Foresight.DISTANCE;
            circular = true;
        }

        Point c = Dungeon.level.cellToPoint(pos);

        TalismanOfForesight.Foresight talisman = buff(TalismanOfForesight.Foresight.class
        );
        boolean cursed = talisman != null && talisman.isCursed();

        // ———————— 骇客：广度优先搜索（BFS_SEARCH） ————————
        // 从玩家位置出发广度优先扩散，最多扫描 9/16 个"有必要搜索"的格子。
        // · 只在视野内（fieldOfView，预知护符时不受限）扩散与扫描
        // · 搜索（占格数）：空地（可能藏隐藏陷阱）、隐藏陷阱、密门（唯一的例外墙）
        // · 可路过（不占格数）：水、草、高草、门、非隐藏陷阱等可走但无隐藏物的格子
        // · 障碍（墙、墙饰、路障、虚空等）：不搜索、不扩散（密门除外）
        ArrayList<Integer> bfsCells = null;
        // 先见密卷（Foresight）生效期间暂时关闭广度优先，改用密卷的全范围扫描
        if (heroClass == HeroClass.HACKER && hasTalent(Talent.BFS_SEARCH) && !foresight) {
            int steps = pointsInTalent(Talent.BFS_SEARCH) == 1 ? 9 : 16; // +1: 9 格, +2: 16 格
            int bw = Dungeon.level.width();
            int rot = Random.Int(8);
            int[] bdx = {0, 1, 1, 1, 0, -1, -1, -1};
            int[] bdy = {-1, -1, 0, 1, 1, 1, 0, -1}; // 北→东北→东→…→西北，顺时针
            boolean[] seen = new boolean[Dungeon.level.length()];
            LinkedList<Integer> queue = new LinkedList<>();
            queue.add(pos);
            seen[pos] = true;
            bfsCells = new ArrayList<>();
            while (!queue.isEmpty() && bfsCells.size() < steps) {
                int cell = queue.poll();
                if (cell != pos && isSearchableTile(cell)) {
                    bfsCells.add(cell); // 空地/隐藏陷阱：搜索，占格数
                }
                for (int i = 0; i < 8; i++) {
                    int idx = (rot + i) % 8;
                    int n = cell + bdx[idx] + bdy[idx] * bw;
                    if (!Dungeon.level.insideMap(n) || seen[n]) continue;
                    seen[n] = true;
                    if (!(fieldOfView[n] || foresight)) continue; // 视野内才扩散/扫描
                    if (Dungeon.level.passable[n]) {
                        queue.add(n); // 可走格（空地/水草门/陷阱）：穿过扩散
                    } else if (isSearchableTile(n) && bfsCells.size() < steps) {
                        bfsCells.add(n); // 密门（唯一例外墙）：相邻扫描，不扩散
                    }
                    // 其余障碍（墙、墙饰、路障、虚空等）：不搜索、不扩散
                }
            }
        }

        int[] rounding = ShadowCaster.rounding[distance];

        int left, right;
        int curr;
        if (bfsCells == null) {
        for (int y = Math.max(0, c.y - distance); y <= Math.min(Dungeon.level.height() - 1, c.y + distance); y++) {

            if (!circular) {
                left = c.x - distance;
            } else if (rounding[Math.abs(c.y - y)] < Math.abs(c.y - y)) {
                left = c.x - rounding[Math.abs(c.y - y)];
            } else {
                left = distance;
                while (rounding[left] < rounding[Math.abs(c.y - y)]) {
                    left--;
                }
                left = c.x - left;
            }
            right = Math.min(Dungeon.level.width() - 1, c.x + c.x - left);
            left = Math.max(0, left);
            for (curr = left + y * Dungeon.level.width(); curr <= right + y * Dungeon.level.width(); curr++) {

                if ((foresight || fieldOfView[curr]) && curr != pos) {

                    if ((foresight && (!Dungeon.level.mapped[curr] || foresightScan))) {
                        GameScene.checkedCell(curr, foresightScan ? pos : curr);
                    } else if (intentional) {
                        GameScene.checkedCell(curr, pos);
                    }

                    if (foresight) {
                        Dungeon.level.mapped[curr] = true;
                    }

                    if (Dungeon.level.secret[curr]) {

                        Trap trap = Dungeon.level.traps.get(curr);
                        float chance;

                        //searches aided by foresight always succeed, even if trap isn't searchable
                        if (foresight) {
                            chance = 1f;

                            //otherwise if the trap isn't searchable, searching always fails
                        } else if (trap != null && !trap.canBeSearched) {
                            chance = 0f;

                            //intentional searches always succeed against regular traps and doors
                        } else if (intentional) {
                            chance = 1f;

                            //unintentional searches always fail with a cursed talisman
                        } else if (cursed) {
                            chance = 0f;

                            //unintentional trap detection scales from 40% at floor 0 to 30% at floor 25
                        } else if (Dungeon.level.map[curr] == Terrain.SECRET_TRAP) {
                            chance = 0.4f - (Dungeon.depth / 250f);

                            //unintentional door detection scales from 20% at floor 0 to 0% at floor 20
                        } else {
                            chance = 0.2f - (Dungeon.depth / 100f);
                        }

                        //don't want to let the player search though hidden doors in tutorial
                        if (SPDSettings.intro()) {
                            chance = 0;
                        }

                        if (Random.Float() < chance) {
                            int oldValue = Dungeon.level.map[curr];

                            GameScene.discoverTile(curr, oldValue);

                            Dungeon.level.discover(curr);

                            ScrollOfMagicMapping.discover(curr);

                            if (fieldOfView[curr]) {
                                smthFound = true;
                            }

                            if (talisman != null) {
                                if (oldValue == Terrain.SECRET_TRAP) {
                                    talisman.charge(2);
                                } else if (oldValue == Terrain.SECRET_DOOR) {
                                    talisman.charge(10);
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            // 骇客 BFS 搜索：按广度优先顺序检查
            for (int sc : bfsCells) {
                curr = sc;

                if ((foresight || fieldOfView[curr]) && curr != pos) {

                    if ((foresight && (!Dungeon.level.mapped[curr] || foresightScan))) {
                        GameScene.checkedCell(curr, foresightScan ? pos : curr);
                    } else if (intentional) {
                        GameScene.checkedCell(curr, pos);
                    }

                    if (foresight) {
                        Dungeon.level.mapped[curr] = true;
                    }

                    if (Dungeon.level.secret[curr]) {

                        Trap trap = Dungeon.level.traps.get(curr);
                        float chance;

                        //searches aided by foresight always succeed, even if trap isn't searchable
                        if (foresight) {
                            chance = 1f;

                            //otherwise if the trap isn't searchable, searching always fails
                        } else if (trap != null && !trap.canBeSearched) {
                            chance = 0f;

                            //intentional searches always succeed against regular traps and doors
                        } else if (intentional) {
                            chance = 1f;

                            //unintentional searches always fail with a cursed talisman
                        } else if (cursed) {
                            chance = 0f;

                            //unintentional trap detection scales from 40% at floor 0 to 30% at floor 25
                        } else if (Dungeon.level.map[curr] == Terrain.SECRET_TRAP) {
                            chance = 0.4f - (Dungeon.depth / 250f);

                            //unintentional door detection scales from 20% at floor 0 to 0% at floor 20
                        } else {
                            chance = 0.2f - (Dungeon.depth / 100f);
                        }

                        //don't want to let the player search though hidden doors in tutorial
                        if (SPDSettings.intro()) {
                            chance = 0;
                        }

                        if (Random.Float() < chance) {
                            int oldValue = Dungeon.level.map[curr];

                            GameScene.discoverTile(curr, oldValue);

                            Dungeon.level.discover(curr);

                            ScrollOfMagicMapping.discover(curr);

                            if (fieldOfView[curr]) {
                                smthFound = true;
                            }

                            if (talisman != null) {
                                if (oldValue == Terrain.SECRET_TRAP) {
                                    talisman.charge(2);
                                } else if (oldValue == Terrain.SECRET_DOOR) {
                                    talisman.charge(10);
                                }
                            }
                        }
                    }
                }
            }
        }

        if (intentional) {
            sprite.showStatus(CharSprite.DEFAULT, Messages.get(this, "search"));
            sprite.operate(pos);
            if (!Dungeon.level.locked) {
                if (cursed) {
                    GLog.n(Messages.get(this, "search_distracted"));
                    Buff
                            .affect(this, Hunger.class
                            ).affectHunger(TIME_TO_SEARCH - (2 * HUNGER_FOR_SEARCH));

                } else {
                    Buff.affect(this, Hunger.class
                    ).affectHunger(TIME_TO_SEARCH - HUNGER_FOR_SEARCH);
                }
            }
            spendAndNext(TIME_TO_SEARCH);

        }

        if (smthFound) {
            GLog.w(Messages.get(this, "noticed_smth"));
            Sample.INSTANCE.play(Assets.Sounds.SECRET);
            interrupt();
        }

        if (foresight) {
            GameScene.updateFog(pos, Foresight.DISTANCE + 1);
        }

        if (talisman != null) {
            talisman.checkAwareness();
        }

        return smthFound;
    }

    // 骇客 BFS 搜索：玩家视角下"有必要搜索"（占搜索格数）的格子。
    // 空地外观（EMPTY 及变体，可能藏隐藏陷阱）、隐藏陷阱（SECRET_TRAP）、
    // 密门（SECRET_DOOR，唯一的例外墙）。
    private static boolean isSearchableTile(int cell) {
        switch (Dungeon.level.map[cell]) {
            case Terrain.EMPTY:
            case Terrain.EMPTY_SP:
            case Terrain.EMPTY_DECO:
            case Terrain.CUSTOM_DECO_EMPTY:
            case Terrain.SECRET_TRAP:
            case Terrain.SECRET_DOOR:
                return true;
            default:
                return false;
        }
    }

    public void resurrect() {
        HP = HT;
        live();

        MagicalHolster holster = belongings.getItem(MagicalHolster.class);

        Buff.affect(this, LostInventory.class);
        Buff.affect(this, Invisibility.class, 3f);
        //lost inventory is dropped in interlevelscene

        //activate items that persist after lost inventory
        //FIXME this is very messy, maybe it would be better to just have one buff that
        // handled all items that recharge over time?
        for (Item i : belongings) {
            if (i instanceof EquipableItem && i.isEquipped(this)) {
                ((EquipableItem) i).activate(this);
            } else if (i instanceof CloakOfShadows && i.keptThroughLostInventory() && hasTalent(Talent.LIGHT_CLOAK)) {
                ((CloakOfShadows) i).activate(this);
            } else if (i instanceof HolyTome && i.keptThroughLostInventory() && hasTalent(Talent.LIGHT_READING)) {
                ((HolyTome) i).activate(this);
            } else if (i instanceof Wand && i.keptThroughLostInventory()) {
                if (holster != null && holster.contains(i)) {
                    ((Wand) i).charge(this, MagicalHolster.HOLSTER_SCALE_FACTOR);
                } else {
                    ((Wand) i).charge(this);
                }
            } else if (i instanceof MagesStaff && i.keptThroughLostInventory()) {
                ((MagesStaff) i).applyWandChargeBuff(this);
            }
        }

        updateHT(false);
    }

    @Override
    public void next() {
        if (isAlive()) {
            super.next();

        }
    }

    public static interface Doom {

        public void onDeath();
    }
}

