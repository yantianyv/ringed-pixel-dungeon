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
import com.shatteredpixel.shatteredpixeldungeon.items.PortableTerminal;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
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
        Hero hero = Dungeon.hero;
        if (hero == null) return "no hero";
        switch (cmd) {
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
            default:
                return "unknown command: " + cmd;
        }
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
