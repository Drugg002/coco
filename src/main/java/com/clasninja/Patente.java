package com.clasninja;

import net.minecraft.nbt.CompoundTag;

/** Patentes: sobem derrotando monstros. */
public final class Patente {
    private static final String[] NOMES = {"Aprendiz", "Guerreiro", "Mestre", "Sábio"};
    private static final int[] VITORIAS = {0, 20, 60, 150};

    public static int nivel(CompoundTag d) {
        int n = 0;
        for (int i = 0; i < VITORIAS.length; i++) if (d.getInt("vitorias") >= VITORIAS[i]) n = i;
        return n;
    }

    public static String nome(CompoundTag d) { return NOMES[nivel(d)]; }

    public static int energiaMax(CompoundTag d) { return 100 + 25 * nivel(d) + 10 * Feras.seladas(d); }
}
