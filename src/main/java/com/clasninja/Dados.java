package com.clasninja;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Dados do jogador. Ficam salvos mesmo depois de morrer. */
public final class Dados {
    public static CompoundTag de(Player p) {
        CompoundTag raiz = p.getPersistentData();
        if (!raiz.contains(Player.PERSISTED_NBT_TAG)) raiz.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag salvo = raiz.getCompound(Player.PERSISTED_NBT_TAG);
        if (!salvo.contains("clasninja")) {
            CompoundTag novo = new CompoundTag();
            novo.putInt("energia", 100);
            salvo.put("clasninja", novo);
        }
        return salvo.getCompound("clasninja");
    }
}
