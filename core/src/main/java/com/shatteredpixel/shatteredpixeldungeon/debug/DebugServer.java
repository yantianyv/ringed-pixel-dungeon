/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigFatFish;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.PortableTerminal;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

//debug-only localhost command channel. It intentionally has no release entry point.
public final class DebugServer {

    private static final int PORT = 8399;
    private static boolean started;

    private DebugServer() {
    }

    public static synchronized void start() {
        if (started || !Game.version.contains("-debug")) return;
        started = true;
        Thread thread = new Thread(DebugServer::serve, "rpd-debug-server");
        thread.setDaemon(true);
        thread.start();
        System.err.println("RPD_DEBUG listening on 127.0.0.1:8399");
    }

    private static void serve() {
        try (ServerSocket server = new ServerSocket(PORT, 16, InetAddress.getByName("127.0.0.1"))) {
            while (true) {
                Socket socket = server.accept();
                handle(socket);
            }
        } catch (IOException e) {
            System.err.println("RPD_DEBUG serve: " + e);
            e.printStackTrace();
        }
    }

    private static void handle(Socket socket) {
        try (Socket s = socket;
             BufferedInputStream in = new BufferedInputStream(s.getInputStream());
             OutputStream out = s.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int read = in.read(buffer);
            if (read <= 0) return;
            String request = new String(buffer, 0, read, StandardCharsets.ISO_8859_1);
            int headerEnd = request.indexOf("\r\n\r\n");
            if (headerEnd < 0) return;
            String firstLine = request.substring(0, request.indexOf("\r\n"));
            String headers = request.substring(0, headerEnd);
            String body = request.substring(headerEnd + 4);
            int contentLength = 0;
            for (String line : headers.split("\r\n")) {
                if (line.toLowerCase(Locale.ROOT).startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring(line.indexOf(':') + 1).trim());
                }
            }
            while (body.getBytes(StandardCharsets.ISO_8859_1).length < contentLength) {
                read = in.read(buffer);
                if (read <= 0) break;
                body += new String(buffer, 0, read, StandardCharsets.ISO_8859_1);
            }

            String result;
            boolean json = false;
            if (firstLine.startsWith("GET /state")) {
                result = execute(DebugServer::state).toString();
                json = true;
            } else if (firstLine.startsWith("GET /")) {
                result = "RPD debug: GET /state, POST /cmd with one command per line\n";
            } else if (firstLine.startsWith("POST /cmd")) {
                final String commandBody = body;
                result = execute(() -> {
                    StringBuilder sb = new StringBuilder();
                    for (String command : commandBody.split("\\r?\\n")) {
                        if (!command.trim().isEmpty()) {
                            sb.append(command(command.trim())).append('\n');
                        }
                    }
                    return sb.toString();
                }).toString();
            } else {
                result = "unknown endpoint";
            }

            byte[] bytes = result.getBytes(StandardCharsets.UTF_8);
            out.write(("HTTP/1.1 200 OK\r\nContent-Type: " + (json ? "application/json" : "text/plain")
                    + "; charset=utf-8\r\nContent-Length: " + bytes.length + "\r\nConnection: close\r\n\r\n")
                    .getBytes(StandardCharsets.ISO_8859_1));
            out.write(bytes);
            out.flush();
        } catch (Exception e) {
            System.err.println("RPD_DEBUG handle: " + e);
            e.printStackTrace();
        }
    }

    private static Object execute(Command command) throws Exception {
        AtomicReference<Object> result = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        ShatteredPixelDungeon.runOnRenderThread(() -> {
            try {
                result.set(command.run());
            } catch (Exception e) {
                failure.set(e);
            } finally {
                latch.countDown();
            }
        });
        latch.await();
        if (failure.get() != null) throw failure.get();
        return result.get();
    }

    private interface Command {
        Object run() throws Exception;
    }

    private static String command(String line) throws Exception {
        String[] parts = line.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        if (cmd.equals("msg")) {
            Class<?> cls = Class.forName(parts[1].startsWith("com.") ? parts[1]
                    : "com.shatteredpixel.shatteredpixeldungeon." + parts[1]);
            return Messages.get(cls, parts[2]);
        }
        if (cmd.equals("windows")) {
            StringBuilder sb = new StringBuilder();
            if (Game.scene() != null) {
                java.util.List<com.watabou.noosa.Gizmo> mem = new java.util.ArrayList<>();
                java.lang.reflect.Field f = com.watabou.noosa.Group.class.getDeclaredField("members");
                f.setAccessible(true);
                for (Object o : (java.util.List<?>) f.get(Game.scene())) mem.add((com.watabou.noosa.Gizmo) o);
                for (com.watabou.noosa.Gizmo g : mem) {
                    sb.append(g.getClass().getSimpleName()).append("\n");
                }
            }
            return sb.length() == 0 ? "no windows" : sb.toString();
        }
        if (cmd.equals("loadslot")) {
            int slot = Integer.parseInt(parts[1]);
            if (com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.check(slot) == null) {
                return "slot " + slot + " empty or invalid";
            }
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.curSlot = slot;
            Dungeon.hero = null;
            Dungeon.daily = Dungeon.dailyReplay = false;
            com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator.clearAction();
            InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
            ShatteredPixelDungeon.switchScene(InterlevelScene.class);
            return "loading slot " + slot;
        }
        if (cmd.equals("scene")) {
            String s = Game.scene() == null ? "no scene" : Game.scene().getClass().getName();
            if (Game.scene() instanceof ChangesScene) s += " tab=" + ChangesScene.changesSelected;
            return s;
        }
        Hero hero = Dungeon.hero;
        if (hero == null) return "no hero";
        switch (cmd) {
            case "eye": {
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.GnosisEye eye =
                        hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.GnosisEye.class);
                if (eye == null) return "no gnosis eye";
                eye.setEnergy(Float.parseFloat(parts[1]));
                return "energy=" + eye.energy() + " full=" + eye.isFull();
            }
            case "bufficon": {
                for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b : hero.buffs()) {
                    if (b.getClass().getSimpleName().equalsIgnoreCase(parts[1])) {
                        com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon bi =
                                new com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon(b, true);
                        com.watabou.utils.RectF fr = bi.frame();
                        return "icon=" + b.icon()
                                + " rect=" + (fr == null ? "null" : (fr.left + "," + fr.top + "," + fr.width() + "x" + fr.height()))
                                + " texture=" + bi.texture.width + "x" + bi.texture.height
                                + " size=" + bi.width() + "x" + bi.height();
                    }
                }
                return "no such buff";
            }
            case "infobuff": {
                for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b : hero.buffs()) {
                    if (b.getClass().getSimpleName().equalsIgnoreCase(parts[1])) {
                        GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff(b));
                        return "opened " + b.getClass().getSimpleName() + " icon=" + b.icon();
                    }
                }
                return "no such buff";
            }
            case "buffs": {
                StringBuilder sb = new StringBuilder();
                for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b : hero.buffs()) {
                    String d = b.desc().replace('\n', ' ');
                    if (d.length() > 40) d = d.substring(0, 40);
                    sb.append(b.getClass().getSimpleName()).append(" icon=").append(b.icon())
                            .append(" name=").append(b.name())
                            .append(" desc=").append(d).append("\n");
                }
                return sb.toString();
            }
            case "state":
                return state().toString();
            case "spawn": {
                Mob mob = spawnMob(parts.length > 1 ? parts[1] : "bat");
                if (parts.length > 2) mob.pos = Integer.parseInt(parts[2]);
                else mob.pos = spawnCell(hero.pos);
                GameScene.add(mob, 1f);
                Dungeon.level.occupyCell(mob);
                return mob.getClass().getSimpleName() + " id=" + mob.id() + " pos=" + mob.pos;
            }
            case "fish": {
                BigFatFish fish = new BigFatFish();
                fish.setupFor(hero);
                fish.pos = parts.length > 1 ? Integer.parseInt(parts[1]) : spawnCell(hero.pos);
                GameScene.add(fish, 1f);
                Dungeon.level.occupyCell(fish);
                return "fish id=" + fish.id() + " pos=" + fish.pos + " hp=" + fish.HP;
            }
            case "mobhp": {
                Char mob = mob(Integer.parseInt(parts[1]));
                mob.HP = Integer.parseInt(parts[2]);
                return "hp=" + mob.HP + " ht=" + mob.HT;
            }
            case "mobpos": {
                Char mob = mob(Integer.parseInt(parts[1]));
                mob.pos = Integer.parseInt(parts[2]);
                return "pos=" + mob.pos;
            }
            case "damage": {
                Char mob = mob(Integer.parseInt(parts[1]));
                mob.damage(Integer.parseInt(parts[2]), hero);
                return "hp=" + mob.HP + " alive=" + mob.isAlive();
            }
            case "hacked": {
                Char mob = mob(Integer.parseInt(parts[1]));
                Hacked hacked = mob.buff(Hacked.class);
                if (hacked == null) hacked = new Hacked();
                hacked.attachTo(mob);
                hacked.addLayers(Integer.parseInt(parts[2]));
                return "layers=" + hacked.layers + " hp=" + mob.HP + " ht=" + mob.HT;
            }
            case "attack": {
                Char mob = mob(Integer.parseInt(parts[1]));
                hero.attack(mob);
                return "target hp=" + mob.HP + " alive=" + mob.isAlive();
            }
            case "tokens": {
                PortableTerminal terminal = terminal(hero);
                int value = Integer.parseInt(parts[1]);
                terminal.addTokens(value - terminal.tokens());
                return "tokens=" + terminal.tokens();
            }
            case "heat": {
                setField(terminal(hero), "temperature", Float.parseFloat(parts[1]));
                return "heat=" + getField(terminal(hero), "temperature");
            }
            case "cd": {
                setField(terminal(hero), "fishRespawnCd", Integer.parseInt(parts[1]));
                return "cd=" + getField(terminal(hero), "fishRespawnCd");
            }
            case "install": {
                int points = Integer.parseInt(parts[1]);
                LinkedHashMap<Talent, Integer> tier = hero.talents.get(2);
                if (points == 0) tier.remove(Talent.SKILL_INSTALL);
                else tier.put(Talent.SKILL_INSTALL, points);
                return "install=" + hero.pointsInTalent(Talent.SKILL_INSTALL);
            }
            case "hp": {
                hero.HP = Integer.parseInt(parts[1]);
                return "hero hp=" + hero.HP + " ht=" + hero.HT;
            }
            case "satiety": {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger hunger =
                        hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class);
                if (hunger == null) return "no hunger buff";
                hunger.setHunger(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.STARVING
                        - Float.parseFloat(parts[1]));
                return "satiety=" + hunger.full();
            }
            case "pos": {
                hero.pos = Integer.parseInt(parts[1]);
                Dungeon.observe();
                //补上移动结算，让金库 processHeroStep 等步进逻辑随传送触发
                Dungeon.level.occupyCell(hero);
                return "hero pos=" + hero.pos;
            }
            case "wait": {
                int turns = Integer.parseInt(parts[1]);
                for (int i = 0; i < turns; i++) hero.spendAndNext(1f);
                return "waited=" + turns;
            }
            case "save":
                Dungeon.saveAll();
                return "saved";
            case "transition": {
                Dungeon.depth = Integer.parseInt(parts[1]);
                Dungeon.branch = Integer.parseInt(parts[2]);
                com.shatteredpixel.shatteredpixeldungeon.levels.Level level = Dungeon.newLevel();
                ShatteredPixelDungeon.switchNoFade(GameScene.class, new Game.SceneChangeCallback() {
                    @Override
                    public void beforeCreate() {
                    }

                    @Override
                    public void afterCreate() {
                        Dungeon.switchLevel(level, -1);
                    }
                });
                return "depth=" + Dungeon.depth + " branch=" + Dungeon.branch
                        + " level=" + Dungeon.level.getClass().getSimpleName();
            }
            case "notice": {
                Mob mob = (Mob) mob(Integer.parseInt(parts[1]));
                mob.notice();
                return "noticed=" + mob.id();
            }
            case "occ": {
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.setOcclusionVisible(!(parts.length > 1 && "0".equals(parts[1])));
                return "occlusion 图层 " + (com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.isOcclusionVisible() ? "on" : "off");
            }
            case "occscan": {
                com.shatteredpixel.shatteredpixeldungeon.tiles.WallOcclusionTilemap.clampedCells = 0;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateMap();
                return "occ 无阴影格(越界兜底)=" + com.shatteredpixel.shatteredpixeldungeon.tiles.WallOcclusionTilemap.clampedCells;
            }
            case "step": {
                //走一格并把 previousPos 报出来：验证 Char.move 里那半行赋值没再丢
                int dir = parts.length > 1 ? Integer.parseInt(parts[1]) : 2;
                int before = hero.pos;
                if (dir >= 0 && dir < com.watabou.utils.PathFinder.NEIGHBOURS8.length) {
                    hero.move(before + com.watabou.utils.PathFinder.NEIGHBOURS8[dir], true);
                }
                return "moved=" + (hero.pos != before) + " pos=" + hero.pos + " previousPos=" + hero.previousPos();
            }
            case "talent": {
                //talent <枚举名> <点数>：验证需要特定天赋才触发的逻辑
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t =
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.valueOf(parts[1]);
                int pts = Integer.parseInt(parts[2]);
                boolean found = false;
                for (int i = 0; i < hero.talents.size(); i++) {
                    if (hero.talents.get(i).containsKey(t)) {
                        hero.talents.get(i).put(t, pts);
                        found = true;
                    }
                }
                //别的职业的天赋本不在表里，测试时插到 T1，好验证依赖它的逻辑
                if (!found && !hero.talents.isEmpty()) {
                    hero.talents.get(0).put(t, pts);
                }
                return "talent " + parts[1] + "=" + hero.pointsInTalent(t);
            }
            case "shield": {
                int amount = Integer.parseInt(parts[1]);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
                        hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class).setShield(amount);
                return "shield=" + hero.shielding();
            }
            case "takehit": {
                //走完整的伤害管线（含护盾吸收），用来验证 ShieldBuff 里的天赋钩子
                int dmg = Integer.parseInt(parts[1]);
                hero.damage(dmg, new Object());
                return "hp=" + hero.HP + " shield=" + hero.shielding()
                        + " provoked=" + (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ProvokedAngerTracker.class) != null);
            }
            case "cellmark": {
                int cell = parts.length > 1 ? Integer.parseInt(parts[1]) : hero.pos;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.targetedCell(cell, 10f);
                return "targeted cell at " + cell + ", total="
                        + com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.valueList().size();
            }
            case "cells": {
                StringBuilder sb = new StringBuilder("count="
                        + com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.valueList().size());
                for (com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell c
                        : com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.cells.valueList()) {
                    sb.append(" pos=").append(c.pos);
                }
                return sb.toString();
            }
            case "qs": {
                java.lang.reflect.Field f1 = com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton.class
                        .getDeclaredField("targetingSlot");
                f1.setAccessible(true);
                java.lang.reflect.Field f2 = com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton.class
                        .getDeclaredField("lastTarget");
                f2.setAccessible(true);
                Object last = f2.get(null);
                return "targetingSlot=" + f1.get(null) + " lastTarget=" + (last == null ? "null" : "set");
            }
            case "layers": {
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene gs =
                        (com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene) Game.scene();
                return "level: tiles=" + Dungeon.level.customTiles.size()
                        + " terrain=" + Dungeon.level.customTerrain.size()
                        + " walls=" + Dungeon.level.customWalls.size()
                        + " | scene: tiles=" + gs.customTilesCount()
                        + " terrain=" + gs.customTerrainCount()
                        + " walls=" + gs.customWallsCount();
            }
            case "rooms": {
                StringBuilder sb = new StringBuilder();
                sb.append("width=").append(Dungeon.level.width()).append('\n');
                if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) {
                    for (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room r : ((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) Dungeon.level).rooms()) {
                        if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom) {
                            com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom fr =
                                    (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom) r;
                            sb.append("FINAL rect=").append(r.left).append(',').append(r.top).append('-').append(r.right).append(',').append(r.bottom).append('\n');
                            if (fr.entryDoor != null) {
                                sb.append("entryDoor=").append(fr.entryDoor.x).append(',').append(fr.entryDoor.y)
                                        .append(" cell=").append(fr.entryDoor.x + fr.entryDoor.y * Dungeon.level.width()).append('\n');
                            }
                            if (fr.lockedDoor != null) {
                                sb.append("lockedDoor=").append(fr.lockedDoor.x).append(',').append(fr.lockedDoor.y)
                                        .append(" cell=").append(fr.lockedDoor.x + fr.lockedDoor.y * Dungeon.level.width()).append('\n');
                            }
                            for (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room n : r.connected.keySet()) {
                                com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room.Door d = r.connected.get(n);
                                sb.append("conn ").append(n.getClass().getSimpleName()).append(" door=").append(d.x).append(',').append(d.y)
                                        .append(" cell=").append(d.x + d.y * Dungeon.level.width()).append('\n');
                            }
                        }
                    }
                }
                if (!sb.toString().contains("FINAL")) sb.append("no final room");
                return sb.toString();
            }
            case "buff": {
                String name = parts[1];
                Class<?> cls = Class.forName("com.shatteredpixel.shatteredpixeldungeon.actors.buffs." + name);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
                        hero, cls.asSubclass(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.class));
                return "buff " + name + " attached";
            }
            case "clearbuffs": {
                for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b : hero.buffs().toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff[0])) {
                    b.detach();
                }
                return "buffs cleared";
            }
            case "trans": {
                StringBuilder sb = new StringBuilder();
                for (LevelTransition t : Dungeon.level.transitions) {
                    sb.append(t.type).append(" cell=").append(t.cell())
                            .append(" ->depth=").append(t.destDepth)
                            .append(" branch=").append(t.destBranch).append('\n');
                }
                return sb.toString();
            }
            case "imp": {
                Class<?> quest = Class.forName("com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp$Quest");
                String sub = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "given";
                switch (sub) {
                    case "given":
                        setStatic(quest, "given", true);
                        setStatic(quest, "completed", false);
                        setStatic(quest, "oldQuest", false);
                        return "imp quest given";
                    case "complete":
                        setStatic(quest, "completed", true);
                        return "imp quest completed";
                    default:
                        return "usage: imp given|complete";
                }
            }
            case "bag": {
                //背包内每件物品的贴图索引与角标索引，用于核对图集帧是否对得上
                StringBuilder sb = new StringBuilder();
                for (Item it : hero.belongings.backpack.items) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(it.getClass().getSimpleName())
                      .append(" image=").append(it.image)
                      .append(" icon=").append(it.icon)
                      .append(" known=").append(it.isIdentified())
                      .append(" name=").append(it.name());
                }
                return sb.length() == 0 ? "empty" : sb.toString();
            }
            case "give": {
                Item item = newItem(parts[1]);
                int qty = parts.length > 2 ? Integer.parseInt(parts[2]) : 1;
                if (qty > 1) item.quantity(qty);
                if (!item.collect(hero.belongings.backpack)) return "collect failed";
                return "gave " + item.name() + " x" + item.quantity();
            }
            case "use": {
                Item proto = newItem(parts[1]);
                Item item = hero.belongings.getItem(proto.getClass());
                if (item == null) return "not in inventory";
                item.execute(hero, item.defaultAction());
                return "used " + parts[1];
            }
            case "vaultenter": {
                //与 CityLevel 进入金库弹窗确认后的代码路径一致
                LevelTransition t = Dungeon.level.getTransition(LevelTransition.Type.BRANCH_EXIT);
                if (t == null) return "no BRANCH_EXIT transition";
                hero.live();
                hero.HP = hero.HT;
                Item crystal = hero.belongings.getItem(Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal").asSubclass(Item.class));
                if (crystal == null) {
                    crystal = (Item) Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal").getDeclaredConstructor().newInstance();
                } else {
                    crystal.detachAll(hero.belongings.backpack);
                }
                java.lang.reflect.Field f = crystal.getClass().getField("storedItems");
                if (f.get(crystal) == null) {
                    crystal.getClass().getMethod("storeHeroBelongings", Hero.class).invoke(crystal, Dungeon.hero);
                }
                crystal.collect();
                hero.belongings.armor = (com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor) Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor").getDeclaredConstructor().newInstance();
                hero.belongings.armor.identify();
                hero.updateHT(false);
                //跳过 CityLevel 的确认弹窗，直接走 Level.activateTransition 的转场
                Dungeon.level.beforeTransition();
                InterlevelScene.curTransition = t;
                InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
                Game.switchScene(InterlevelScene.class);
                return "vault entering";
            }
            case "dooropen": {
                //与 VaultTokenDoor 打开确认后的代码路径一致
                Char door = mob(Integer.parseInt(parts[1]));
                if (!(door instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor)) {
                    return "not a token door";
                }
                com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken tokens =
                        hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken.class);
                if (tokens == null) return "no tokens";
                door.sprite.operate(door.pos);
                GLog.p("token door unlocked (debug)");
                door.destroy();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(door.pos, Terrain.DOOR);
                GameScene.updateMap(door.pos);
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping.discover(door.pos);
                door.sprite.killAndErase();
                tokens.detachAll(hero.belongings.backpack);
                return "door open, tokens left=" + (hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken.class) == null ? 0 : hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken.class).quantity());
            }
            case "leavevault": {
                //与 EscapeCrystal 离场确认后的代码路径一致（保留物为空，分数走满档）
                Item crystal = null;
                for (Item i : hero.belongings.backpack.items) {
                    if (i.getClass().getSimpleName().equals("EscapeCrystal")) { crystal = i; break; }
                }
                if (crystal == null) return "no escape crystal";
                java.lang.reflect.Method m = crystal.getClass().getDeclaredMethod("leaveVault", Item.class, int.class);
                m.setAccessible(true);
                m.invoke(crystal, (Object) null, 2000);
                return "leaving vault";
            }
            case "enter": {
                LevelTransition t = Dungeon.level.getTransition(Integer.parseInt(parts[1]));
                if (t == null) return "no transition at cell";
                Dungeon.level.activateTransition(hero, t);
                return "entering " + t.type + " -> " + t.destDepth + ":" + t.destBranch;
            }
            case "interact": {
                Char ch = mob(Integer.parseInt(parts[1]));
                if (ch instanceof Mob) ((Mob) ch).interact(hero);
                return "interact " + ch.id();
            }
            default:
                return "unknown command: " + cmd;
        }
    }

    private static void setStatic(Class<?> owner, String field, boolean value) throws Exception {
        Field f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.setBoolean(null, value);
    }

    private static Item newItem(String name) throws Exception {
        String[] prefixes = {"", "quest.", "keys.", "scrolls.", "potions.", "rings.",
                "artifacts.", "weapon.", "weapon.melee.", "weapon.missiles.",
                "armor.", "armor.glyphs.", "food.", "wands.", "stones.", "spells.",
                "trinkets.", "jewels.", "bags."};
        for (String p : prefixes) {
            try {
                return (Item) Class.forName("com.shatteredpixel.shatteredpixeldungeon.items." + p + name)
                        .getDeclaredConstructor().newInstance();
            } catch (ClassNotFoundException ignored) {
            }
        }
        throw new IllegalArgumentException("unknown item: " + name);
    }

    private static Mob spawnMob(String name) {
        switch (name.toLowerCase(Locale.ROOT)) {
            case "rat": return new Rat();
            case "brute": return new Brute();
            case "goo": return new Goo();
            case "tengu": return new Tengu();
            case "dm300": return new DM300();
            case "king": return new DwarfKing();
            case "yog": return new YogDzewa();
            case "elemental": return new Elemental.FireElemental();
            case "vaultboss": return new VaultBossElemental();
            default: return new Bat();
        }
    }

    private static int spawnCell(int near) {
        if (near < 0) near = Dungeon.hero.pos;
        for (int n : PathFinder.NEIGHBOURS8) {
            int cell = near + n;
            if (cell >= 0 && cell < Dungeon.level.length()
                    && Dungeon.level.passable[cell] && Actor.findChar(cell) == null) {
                return cell;
            }
        }
        return near;
    }

    private static Char mob(int id) {
        return (Char) Actor.findById(id);
    }

    private static PortableTerminal terminal(Hero hero) {
        return hero.belongings.getItem(PortableTerminal.class);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static String state() {
        StringBuilder root = new StringBuilder("{");
        Hero hero = Dungeon.hero;
        root.append("\"depth\":").append(Dungeon.depth)
                .append(",\"branch\":").append(Dungeon.branch)
                .append(",\"level\":").append(quote(Dungeon.level == null ? "none" : Dungeon.level.getClass().getSimpleName()));
        if (hero != null) {
            root.append(",\"class\":").append(quote(hero.heroClass.name()))
                    .append(",\"subclass\":").append(quote(hero.subClass.name()))
                    .append(",\"pos\":").append(hero.pos)
                    .append(",\"hp\":").append(hero.HP)
                    .append(",\"ht\":").append(hero.HT)
                    .append(",\"str\":").append(hero.STR)
                    .append(",\"install\":").append(hero.pointsInTalent(Talent.SKILL_INSTALL))
                    .append(",\"gold\":").append(Dungeon.gold);
            PortableTerminal terminal = terminal(hero);
            if (terminal != null) {
                root.append(",\"tokens\":").append(terminal.tokens())
                        .append(",\"respawnCd\":").append(terminal.fishRespawnCd());
                try {
                    root.append(",\"heat\":").append(getField(terminal, "temperature"));
                } catch (Exception ignored) {
                }
            }
        }
        BigFatFish fish = BigFatFish.findFish();
        if (fish != null) {
            root.append(",\"fish\":{")
                    .append("\"id\":").append(fish.id())
                    .append(",\"pos\":").append(fish.pos)
                    .append(",\"hp\":").append(fish.HP)
                    .append(",\"ht\":").append(fish.HT)
                    .append(",\"buffs\":[");
            boolean first = true;
            for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff buff : fish.buffs()) {
                if (!first) root.append(',');
                root.append(quote(buff.getClass().getSimpleName()));
                first = false;
            }
            root.append("]}");
        }
        root.append(",\"mobs\":[");
        boolean first = true;
        if (Dungeon.level != null) for (Mob mob : Dungeon.level.mobs) {
            if (!first) root.append(',');
            root.append("{\"id\":").append(mob.id())
                    .append(",\"class\":").append(quote(mob.getClass().getSimpleName()))
                    .append(",\"pos\":").append(mob.pos)
                    .append(",\"hp\":").append(mob.HP)
                    .append(",\"ht\":").append(mob.HT);
            Hacked hacked = mob.buff(Hacked.class);
            if (hacked != null) root.append(",\"layers\":").append(hacked.layers);
            root.append('}');
            first = false;
        }
        root.append("]}");
        return root.toString();
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
