package com.clasninja;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/** Pergaminho lendário: botão direito para aprender o jutsu que ele guarda. */
public class PergaminhoItem extends Item {
    private final int indice;

    public PergaminhoItem(int indice) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        this.indice = indice;
    }

    @Override
    public boolean isFoil(ItemStack pilha) { return true; }

    @Override
    public void appendHoverText(ItemStack pilha, Level mundo, List<Component> dicas, TooltipFlag flag) {
        var info = Pergaminhos.LISTA[indice];
        dicas.add(Component.literal("§6Jutsu lendário: " + info.nome()));
        dicas.add(Component.literal("§7" + info.descricao()));
        dicas.add(Component.literal("§8Custo: " + info.custo() + " de energia"));
        dicas.add(Component.literal("§aBotão direito para aprender"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level mundo, Player jogador, InteractionHand mao) {
        ItemStack pilha = jogador.getItemInHand(mao);
        if (jogador instanceof ServerPlayer p) {
            var d = Dados.de(p);
            if (!d.getBoolean("confirmado")) {
                Poderes.aviso(p, "Crie seu personagem: /personagem");
            } else if (Pergaminhos.sabe(d, indice)) {
                Poderes.aviso(p, "Você já domina " + Pergaminhos.nome(indice));
            } else {
                Pergaminhos.aprender(d, indice);
                pilha.shrink(1);
                p.sendSystemMessage(Component.literal("§6Você aprendeu o jutsu lendário §e" + Pergaminhos.nome(indice)
                        + "§6! Use X para selecioná-lo e R para usar."));
                Poderes.aviso(p, "Jutsu lendário aprendido: " + Pergaminhos.nome(indice));
            }
        }
        return InteractionResultHolder.sidedSuccess(pilha, mundo.isClientSide);
    }
}
