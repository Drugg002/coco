package com.clasninja;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Aurion, o deus que pode conceder o Olho Astral. */
public final class Deus {
    public static void registrar(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("deus")
                .then(Commands.literal("orar").executes(c -> orar(c.getSource().getPlayerOrException())))
                .then(Commands.literal("conceder").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .executes(c -> conceder(EntityArgument.getPlayer(c, "jogador"))))));
    }

    private static void dizer(ServerPlayer p, String t) { p.sendSystemMessage(Component.literal(t)); }

    private static int orar(ServerPlayer p) throws CommandSyntaxException {
        if (!Dados.de(p).getBoolean("confirmado")) { dizer(p, "Crie seu personagem: /personagem"); return 0; }
        if (!p.serverLevel().isNight() || p.getY() < 150) {
            dizer(p, "Aurion só ouve à noite, na altura 150 ou acima.");
            return 0;
        }
        ItemStack mao = p.getMainHandItem();
        if (!mao.is(Items.DIAMOND_BLOCK)) { dizer(p, "Segure um bloco de diamante como oferenda."); return 0; }
        mao.shrink(1);
        if (p.getRandom().nextInt(20) == 0) return conceder(p);
        dizer(p, "§7Aurion aceitou a oferenda, mas permaneceu em silêncio.");
        return 1;
    }

    private static int conceder(ServerPlayer p) {
        ItemStack olho = new ItemStack(Itens.OLHO_ASTRAL.get());
        if (!p.getInventory().add(olho)) p.drop(olho, false);
        dizer(p, "§6Aurion concedeu a você o Olho Astral!");
        return 1;
    }
}
