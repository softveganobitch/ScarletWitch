package dev.caos.caosmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class Progression {
    public static void addXp(ServerPlayer p, int amount) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1 || d.level >= ChaosData.MAX_LEVEL) return;
        d.xp = Math.min(d.xpNeeded(), d.xp + amount);
        check(p);
    }

    public static void completeChallenge(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1 || d.level > 4 || d.challenge) return; // nivel maximo ainda nao existem
        d.challenge = true;
        p.displayClientMessage(Component.translatable("caosmod.desafio"), false);
        check(p);
    }

    private static void check(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level >= 1 && d.level <= 4 && d.challenge && d.xp >= d.xpNeeded()) {
            d.setLevel(d.level + 1);
            p.displayClientMessage(Component.translatable("caosmod.subiu", d.level), false);
        }
        Net.sync(p);
    }
}
