package dev.caos.caosmod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class ChaosData {
    public static final int MAX_LEVEL = 5;
    private static final int[] XP_NEEDED = {0, 100, 300, 700, 1500};

    public int level, xp, energy, power;
    public boolean challenge;
    public int corruption;

    public ChaosData() {}

    public ChaosData(int level, int xp, int energy, int power, boolean challenge) {
        this.level = level;
        this.xp = xp;
        this.energy = energy;
        this.power = power;
        this.challenge = challenge;
    }

    public static final Codec<ChaosData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("level").forGetter(d -> d.level),
            Codec.INT.fieldOf("xp").forGetter(d -> d.xp),
            Codec.INT.fieldOf("energy").forGetter(d -> d.energy),
            Codec.INT.fieldOf("power").forGetter(d -> d.power),
            Codec.BOOL.fieldOf("challenge").forGetter(d -> d.challenge),
            Codec.INT.optionalFieldOf("corruption", 0).forGetter(d -> d.corruption)
    ).apply(i, (level, xp, energy, power, challenge, corruption) -> {
        ChaosData data = new ChaosData(level, xp, energy, power, challenge);
        data.corruption = corruption;
        return data;
    }));

    public int maxEnergy() {
        return 100 + Math.max(0, level - 1) * 50;
    }

    public int xpNeeded() {
        return level >= 1 && level < MAX_LEVEL ? XP_NEEDED[level] : 0;
    }

    public void setLevel(int newLevel) {
        level = Math.max(0, Math.min(MAX_LEVEL, newLevel));
        xp = 0;
        challenge = false;
        power = 0;
        corruption = 0;
        energy = level == 0 ? 0 : maxEnergy();
    }
}
