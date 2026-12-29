package dev.caos.caosmod;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Hex e runas. Fica salvo no mundo ate o dono finalizar. */
public class Reality extends SavedData {
    public static final int HALF = 1250; // domo de 2500 blocos de diametro

    public static class Hex {
        String dim = "";
        int x, z;
        String biome = "";
        boolean trap;
        final Set<Long> done = new HashSet<>();    // chunks ja com o bioma atual
        final Set<Long> touched = new HashSet<>(); // chunks a restaurar no fim
        final Set<UUID> inside = new HashSet<>();

        boolean contains(ServerPlayer p) {
            double dx = p.getX() - x, dz = p.getZ() - z;
            return dim.equals(dimOf(p.serverLevel())) && dx * dx + dz * dz <= (double) HALF * HALF;
        }
    }

    final Map<UUID, Hex> hexes = new HashMap<>();
    final Map<UUID, List<Vec3>> runes = new HashMap<>(); // grupos de 4 pontos
    final Map<UUID, String> runeDim = new HashMap<>();
    final Map<String, Set<Long>> restore = new HashMap<>();
    final Map<UUID, Integer> building = new HashMap<>(); // modo de jogo anterior

    static String dimOf(ServerLevel level) {
        return level.dimension().location().toString();
    }

    public static Reality get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(Reality::new, Reality::load), "caos_realidade");
    }

    private static long[] array(Set<Long> set) {
        return set.stream().mapToLong(Long::longValue).toArray();
    }

    private static void fill(Set<Long> set, long[] values) {
        for (long v : values) set.add(v);
    }

    static Reality load(CompoundTag tag, HolderLookup.Provider provider) {
        Reality r = new Reality();
        for (Tag t : tag.getList("hexes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Hex h = new Hex();
            h.dim = c.getString("dim");
            h.x = c.getInt("x");
            h.z = c.getInt("z");
            h.biome = c.getString("biome");
            h.trap = c.getBoolean("trap");
            fill(h.done, c.getLongArray("done"));
            fill(h.touched, c.getLongArray("touched"));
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
        CompoundTag rest = tag.getCompound("restore");
        for (String dim : rest.getAllKeys()) {
            fill(r.restore.computeIfAbsent(dim, k -> new HashSet<>()), rest.getLongArray(dim));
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
            c.putString("biome", h.biome);
            c.putBoolean("trap", h.trap);
            c.putLongArray("done", array(h.done));
            c.putLongArray("touched", array(h.touched));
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
        CompoundTag rest = new CompoundTag();
        restore.forEach((dim, set) -> rest.putLongArray(dim, array(set)));
        tag.put("restore", rest);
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
    static void createHex(ServerPlayer p) {
        Reality r = get(p.server);
        Hex h = new Hex();
        h.dim = dimOf(p.serverLevel());
        h.x = p.getBlockX();
        h.z = p.getBlockZ();
        r.hexes.put(p.getUUID(), h);
        r.setDirty();
    }

    static boolean endHex(ServerPlayer p) {
        Reality r = get(p.server);
        Hex h = r.hexes.remove(p.getUUID());
        if (h == null) return false;
        r.restore.computeIfAbsent(h.dim, k -> new HashSet<>()).addAll(h.touched);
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
        for (ServerLevel level : server.getAllLevels()) {
            String dim = dimOf(level);
            int budget = 8;
            for (Hex h : r.hexes.values()) {
                if (!h.dim.equals(dim) || h.biome.isEmpty()) continue;
                var key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(h.biome));
                var holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(key);
                if (holder.isEmpty()) continue;
                budget = paint(level, h, (x, y, z, sampler) -> holder.get(), budget, r);
            }
            Set<Long> pending = r.restore.get(dim);
            if (pending != null && !pending.isEmpty()) {
                List<ChunkAccess> changed = new ArrayList<>();
                for (Iterator<Long> it = pending.iterator(); it.hasNext() && changed.size() < 8; ) {
                    long pos = it.next();
                    LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(pos), ChunkPos.getZ(pos));
                    if (chunk == null) continue;
                    var source = level.getChunkSource();
                    chunk.fillBiomesFromNoise(source.getGenerator().getBiomeSource(), source.randomState().sampler());
                    chunk.setUnsaved(true);
                    changed.add(chunk);
                    it.remove();
                }
                if (!changed.isEmpty()) {
                    level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
                    r.setDirty();
                }
            }
        }
        if (time % 5 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) r.playerTick(p, time);
            r.drawRunes(server);
        }
    }

    private static int paint(ServerLevel level, Hex h, BiomeResolver biome, int budget, Reality r) {
        List<ChunkAccess> changed = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            ChunkPos at = p.chunkPosition();
            for (int dx = -10; dx <= 10 && budget > 0; dx++) {
                for (int dz = -10; dz <= 10 && budget > 0; dz++) {
                    int cx = at.x + dx, cz = at.z + dz;
                    double ox = cx * 16 + 8 - h.x, oz = cz * 16 + 8 - h.z;
                    long pos = ChunkPos.asLong(cx, cz);
                    if (ox * ox + oz * oz > (double) HALF * HALF || h.done.contains(pos)) continue;
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    chunk.fillBiomesFromNoise(biome, level.getChunkSource().randomState().sampler());
                    chunk.setUnsaved(true);
                    changed.add(chunk);
                    h.done.add(pos);
                    h.touched.add(pos);
                    budget--;
                }
            }
        }
        if (!changed.isEmpty()) {
            level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
            r.setDirty();
        }
        return budget;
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
