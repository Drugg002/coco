package com.clasninja;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class Personagem {
    public static final int GIROS = 100;

    public static void registrar(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("personagem")
                .executes(c -> menu(c.getSource().getPlayerOrException()))
                .then(Commands.literal("nome")
                        .then(Commands.argument("nome", StringArgumentType.greedyString())
                                .executes(c -> nomear(c.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(c, "nome")))))
                .then(Commands.literal("girar").executes(c -> girar(c.getSource().getPlayerOrException())))
                .then(Commands.literal("confirmar").executes(c -> confirmar(c.getSource().getPlayerOrException())))
                .then(Commands.literal("reiniciar").requires(s -> s.hasPermission(2))
                        .executes(c -> reiniciar(c.getSource().getPlayerOrException()))));
    }

    private static CompoundTag dados(ServerPlayer p) {
        CompoundTag d = Dados.de(p);
        if (!d.contains("giros")) d.putInt("giros", GIROS);
        return d;
    }

    private static MutableComponent botao(String texto, String comando) {
        return Component.literal("§a[" + texto + "] ").withStyle(s -> s.withClickEvent(
                new ClickEvent(ClickEvent.Action.RUN_COMMAND, comando)));
    }

    private static void dizer(ServerPlayer p, String texto) {
        p.sendSystemMessage(Component.literal(texto));
    }

    private static int menu(ServerPlayer p) {
        CompoundTag d = dados(p);
        Familia f = Familia.de(d.getString("cla"));
        dizer(p, "§6=== Seu personagem ===");
        dizer(p, "Nome: " + (d.getString("nome").isEmpty() ? "use /personagem nome SeuNome" : d.getString("nome")));
        dizer(p, "Família: " + (f == null ? "nenhuma" : f.id() + " (" + f.raridade() + ")"));
        dizer(p, "Patente: " + Patente.nome(d) + " (" + d.getInt("vitorias") + " vitórias)");
        if (!d.getBoolean("confirmado")) {
            dizer(p, "Giros: " + d.getInt("giros"));
            p.sendSystemMessage(botao("Girar", "/personagem girar")
                    .append(botao("Confirmar", "/personagem confirmar")));
        }
        return 1;
    }

    private static int nomear(ServerPlayer p, String nome) {
        CompoundTag d = dados(p);
        if (d.getBoolean("confirmado")) dizer(p, "Seu personagem já foi confirmado.");
        else if (nome.length() > 24) dizer(p, "Use no máximo 24 letras.");
        else d.putString("nome", nome);
        return menu(p);
    }

    private static int girar(ServerPlayer p) {
        CompoundTag d = dados(p);
        if (d.getBoolean("confirmado")) { dizer(p, "Seu personagem já foi confirmado."); return 0; }
        if (d.getInt("giros") <= 0) { dizer(p, "Seus giros acabaram. Confirme o personagem."); return 0; }
        Familia f = Familia.sortear(p.getRandom());
        d.putInt("giros", d.getInt("giros") - 1);
        d.putString("cla", f.id());
        dizer(p, "Saiu: §e" + f.id() + "§r (" + f.raridade() + "), jutsus: " + f.listaJutsus()
                + (f.olho() == null ? "" : ", " + f.descricaoOlho()));
        p.sendSystemMessage(botao("Girar de novo", "/personagem girar")
                .append(botao("Ficar com essa", "/personagem confirmar")));
        return 1;
    }

    private static int confirmar(ServerPlayer p) {
        CompoundTag d = dados(p);
        if (d.getString("nome").isEmpty()) dizer(p, "Antes, use /personagem nome SeuNome");
        else if (Familia.de(d.getString("cla")) == null) dizer(p, "Antes, gire uma família.");
        else d.putBoolean("confirmado", true);
        return menu(p);
    }

    private static int reiniciar(ServerPlayer p) throws CommandSyntaxException {
        CompoundTag d = Dados.de(p);
        d.putString("cla", "");
        d.putString("nome", "");
        d.putBoolean("confirmado", false);
        d.putBoolean("olho", false);
        d.putInt("vitorias", 0);
        d.putInt("feras", 0);
        d.putBoolean("mitico", false);
        d.putInt("pergaminhos", 0);
        d.putInt("slot", 0);
        d.putLong("desafio", 0);
        d.putInt("energia", 100);
        d.putInt("giros", GIROS);
        return menu(p);
    }
}
