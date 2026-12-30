package dev.caos.caosmod;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Hex e runas. Fica salvo no mundo ate o dono finalizar. */
public class Reality extends SavedData {
    public static final int HALF = 75; // area de 150x150

    public static class Hex {
        String dim = "";
        int x, z;
        boolean trap;
        String biome = "";
        final Set<UUID> inside = new HashSet<>();

        boolean contains(ServerPlayer p) {
            double dx = p.getX() - x, dz = p.getZ() - z;
            return dim.equals(dimOf(p.serverLevel())) && dx * dx + dz * dz <= (double) HALF * HALF;
        }
    }

    final Map<UUID, Hex> hexes = new HashMap<>();
    final Map<UUID, List<Vec3>> runes = new HashMap<>(); // grupos de 4 pontos
    final Map<UUID, String> runeDim = new HashMap<>();
    final Map<UUID, Integer> building = new HashMap<>(); // modo de jogo anterior

    static String dimOf(ServerLevel level) {
        return level.dimension().location().toString();
    }

    public static Reality get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(Reality::new, Reality::load), "caos_realidade");
    }

    static Reality load(CompoundTag tag, HolderLookup.Provider provider) {
        Reality r = new Reality();
        for (Tag t : tag.getList("hexes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Hex h = new Hex();
            h.dim = c.getString("dim");
            h.x = c.getInt("x");
            h.z = c.getInt("z");
            h.trap = c.getBoolean("trap");
            h.biome = c.getString("biome");
            r.hexes.put(c.getUUID("owner"), h);
        }
        for (Tag t : tag.getList("runes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            long[] v = c.getLongArray("points");
            List<Vec3> list = new ArrayList<>();
            for (int i = 0; i + 2 < v.length; i += 3) {
                list.add(new Vec3(Double.longBitsToDouble(v[i]), Double.longBitsToDouble(v[i + 1]),
                        Double.longBitsToDouble(v[i + 2])));
            }
            r.runes.put(c.getUUID("owner"), list);
            r.runeDim.put(c.getUUID("owner"), c.getString("dim"));
        }
        for (Tag t : tag.getList("building", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            r.building.put(c.getUUID("owner"), c.getInt("mode"));
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag hexList = new ListTag();
        hexes.forEach((id, h) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("owner", id);
            c.putString("dim", h.dim);
            c.putInt("x", h.x);
            c.putInt("z", h.z);
            c.putBoolean("trap", h.trap);
            c.putString("biome", h.biome);
            hexList.add(c);
        });
        tag.put("hexes", hexList);
        ListTag runeList = new ListTag();
        runes.forEach((id, points) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("owner", id);
            c.putString("dim", runeDim.get(id));
            c.putLongArray("points", points.stream().flatMapToLong(v -> java.util.stream.LongStream.of(
                    Double.doubleToLongBits(v.x), Double.doubleToLongBits(v.y),
                    Double.doubleToLongBits(v.z))).toArray());
            runeList.add(c);
        });
        tag.put("runes", runeList);
        ListTag buildList = new ListTag();
        building.forEach((id, mode) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("owner", id);
            c.putInt("mode", mode);
            buildList.add(c);
        });
        tag.put("building", buildList);
        return tag;
    }

    // ---------- Hex ----------
    static boolean createHex(ServerPlayer p) {
        Reality r = get(p.server);
        String dim = dimOf(p.serverLevel());
        // areas nao podem se sobrepor, senao a restauracao se mistura
        for (Hex o : r.hexes.values()) {
            if (o.dim.equals(dim) && Math.abs(o.x - p.getBlockX()) < 2 * HALF + 64
                    && Math.abs(o.z - p.getBlockZ()) < 2 * HALF + 64) return false;
        }
        if (!Snapshot.save(p.serverLevel(), p.getUUID(), p.getBlockX(), p.getBlockZ())) return false;
        Hex h = new Hex();
        h.dim = dim;
        h.x = p.getBlockX();
        h.z = p.getBlockZ();
        r.hexes.put(p.getUUID(), h);
        r.setDirty();
        return true;
    }

    static boolean endHex(ServerPlayer p) {
        Reality r = get(p.server);
        Hex h = r.hexes.remove(p.getUUID());
        if (h == null) return false;
        for (ServerLevel level : p.server.getAllLevels()) {
            if (dimOf(level).equals(h.dim)) Snapshot.restore(level, p.getUUID(), h.x, h.z, false);
        }
        r.setDirty();
        return true;
    }

    // ---------- Runas ----------
    static void addRune(ServerPlayer p, Vec3 point) {
        Reality r = get(p.server);
        String dim = dimOf(p.serverLevel());
        if (!dim.equals(r.runeDim.get(p.getUUID()))) r.runes.remove(p.getUUID());
        r.runeDim.put(p.getUUID(), dim);
        r.runes.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(point);
        r.setDirty();
    }

    static void clearRunes(ServerPlayer p) {
        Reality r = get(p.server);
        r.runes.remove(p.getUUID());
        r.runeDim.remove(p.getUUID());
        r.setDirty();
    }

    /** Os 4 pontos do grupo, ordenados em volta do centro. */
    private static List<Vec3> square(List<Vec3> points, int start) {
        List<Vec3> s = new ArrayList<>(points.subList(start, start + 4));
        double cx = s.stream().mapToDouble(v -> v.x).average().orElse(0);
        double cz = s.stream().mapToDouble(v -> v.z).average().orElse(0);
        s.sort(Comparator.comparingDouble(v -> Math.atan2(v.z - cz, v.x - cx)));
        return s;
    }

    static boolean blockedByRunes(ServerPlayer p) {
        Reality r = get(p.server);
        for (var entry : r.runes.entrySet()) {
            if (entry.getKey().equals(p.getUUID())
                    || !dimOf(p.serverLevel()).equals(r.runeDim.get(entry.getKey()))) continue;
            for (int g = 0; g + 4 <= entry.getValue().size(); g += 4) {
                List<Vec3> s = square(entry.getValue(), g);
                boolean in = false;
                for (int i = 0, j = 3; i < 4; j = i++) {
                    Vec3 a = s.get(i), b = s.get(j);
                    if ((a.z > p.getZ()) != (b.z > p.getZ())
                            && p.getX() < (b.x - a.x) * (p.getZ() - a.z) / (b.z - a.z) + a.x) in = !in;
                }
                if (in) return true;
            }
        }
        return false;
    }

    // ---------- Tick ----------
    static void tick(MinecraftServer server) {
        Reality r = get(server);
        long time = server.getTickCount();
        if (time % 5 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) r.playerTick(p, time);
            r.drawRunes(server);
        }
    }

    private void playerTick(ServerPlayer p, long time) {
        Net.HexInfo info = new Net.HexInfo(false, 0, 0);
        double best = Double.MAX_VALUE;
        for (var entry : hexes.entrySet()) {
            Hex h = entry.getValue();
            if (!h.dim.equals(dimOf(p.serverLevel()))) continue;
            double dist = Math.hypot(p.getX() - h.x, p.getZ() - h.z);
            if (Math.abs(dist - HALF) < best) {
                best = Math.abs(dist - HALF);
                info = new Net.HexInfo(true, h.x, h.z);
            }
            boolean captive = h.trap && !entry.getKey().equals(p.getUUID())
                    && !p.isCreative() && !p.isSpectator();
            if (h.contains(p)) {
                h.inside.add(p.getUUID());
            } else if (captive && h.inside.contains(p.getUUID())) {
                double f = (HALF - 3) / dist;
                p.teleportTo(h.x + (p.getX() - h.x) * f, p.getY(), h.z + (p.getZ() - h.z) * f);
            } else {
                h.inside.remove(p.getUUID());
            }
        }
        if (time % 20 == 0) PacketDistributor.sendToPlayer(p, info);

        // o modo construcao so vale dentro do proprio Hex
        Integer old = building.get(p.getUUID());
        Hex own = hexes.get(p.getUUID());
        if (old != null && (own == null || !own.contains(p))) {
            p.setGameMode(GameType.byId(old));
            building.remove(p.getUUID());
            setDirty();
        }
    }

    private void drawRunes(MinecraftServer server) {
        for (var entry : runes.entrySet()) {
            for (ServerLevel level : server.getAllLevels()) {
                if (!dimOf(level).equals(runeDim.get(entry.getKey()))) continue;
                List<Vec3> points = entry.getValue();
                for (Vec3 v : points) {
                    level.sendParticles(Powers.RED, v.x, v.y + 0.3, v.z, 6, 0.3, 0.2, 0.3, 0);
                }
                for (int g = 0; g + 4 <= points.size(); g += 4) {
                    List<Vec3> s = square(points, g);
                    for (int i = 0; i < 4; i++) {
                        Vec3 a = s.get(i), line = s.get((i + 1) % 4).subtract(a);
                        int steps = (int) Math.min(120, line.length() * 2);
                        for (int k = 0; k < steps; k++) {
                            Vec3 v = a.add(line.scale((double) k / steps));
                            level.sendParticles(Powers.RED, v.x, v.y + 0.4, v.z, 1, 0, 0, 0, 0);
                        }
                    }
                }
            }
        }
    }
}
