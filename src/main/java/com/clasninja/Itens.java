package com.clasninja;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.ArrayList;
import java.util.List;

public final class Itens {
    public static final DeferredRegister<Item> ITENS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ClasNinja.ID);

    public static final RegistryObject<Item> CELULA_KOGURO =
            ITENS.register("celula_koguro", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CELULA_TSUKIMORI =
            ITENS.register("celula_tsukimori", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> OLHO_ASTRAL = ITENS.register("olho_astral",
            () -> new Item(new Item.Properties().stacksTo(1)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level mundo, Player jogador, InteractionHand mao) {
                    ItemStack pilha = jogador.getItemInHand(mao);
                    if (jogador instanceof ServerPlayer p) {
                        var d = Dados.de(p);
                        if (!d.getBoolean("confirmado")) Poderes.aviso(p, "Crie seu personagem: /personagem");
                        else if (d.getBoolean("mitico")) Poderes.aviso(p, "Você já tem o Olho Astral");
                        else {
                            d.putBoolean("mitico", true);
                            pilha.shrink(1);
                            Poderes.aviso(p, "O Olho Astral despertou em você");
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(pilha, mundo.isClientSide);
                }
            });

    /** Pergaminhos lendários: um item para cada jutsu de Pergaminhos.LISTA. */
    public static final List<RegistryObject<Item>> PERGAMINHOS = new ArrayList<>();
    static {
        for (int i = 0; i < Pergaminhos.LISTA.length; i++) {
            final int n = i;
            PERGAMINHOS.add(ITENS.register("pergaminho_" + Pergaminhos.LISTA[i].id(), () -> new PergaminhoItem(n)));
        }
    }

    public static final RegistryObject<Item> ZARINGA = ITENS.register("zaringa",
            () -> new Item(new Item.Properties().stacksTo(1)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level mundo, Player jogador, InteractionHand mao) {
                    if (jogador instanceof ServerPlayer p) {
                        if ("koguro".equals(Dados.de(p).getString("cla"))) Poderes.usar(p, 1);
                        else Poderes.aviso(p, "Só a família Koguro usa o Zaringa");
                    }
                    return InteractionResultHolder.sidedSuccess(jogador.getItemInHand(mao), mundo.isClientSide);
                }
            });
}
