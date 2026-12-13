package com.clasninja;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ClasNinja.ID)
public final class Eventos {
    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        Personagem.registrar(e.getDispatcher());
        Feras.registrar(e.getDispatcher());
        Deus.registrar(e.getDispatcher());
        Pergaminhos.registrar(e.getDispatcher());
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("celula")
                .executes(c -> extrair(c.getSource().getPlayerOrException())));
    }

    /** Koguro e Tsukimori podem doar a própria célula a cada 20 minutos. */
    private static int extrair(ServerPlayer p) {
        var d = Dados.de(p);
        String cla = d.getString("cla");
        long agora = p.server.overworld().getGameTime();
        if (!d.getBoolean("confirmado") || !(cla.equals("koguro") || cla.equals("tsukimori"))) {
            Poderes.aviso(p, "Só Koguro e Tsukimori podem extrair células");
            return 0;
        }
        if (d.contains("extracao") && agora - d.getLong("extracao") < 24000) {
            Poderes.aviso(p, "Espere para extrair de novo");
            return 0;
        }
        d.putLong("extracao", agora);
        var item = cla.equals("koguro") ? Itens.CELULA_KOGURO.get() : Itens.CELULA_TSUKIMORI.get();
        p.spawnAtLocation(item);
        return 1;
    }

    @SubscribeEvent
    public static void vitoria(LivingDeathEvent e) {
        if (e.getEntity() instanceof Monster && e.getSource().getEntity() instanceof ServerPlayer p) {
            // feras de caudas não contam como vitória nem soltam células (evita farm)
            if (Feras.ehFera(e.getEntity())) return;
            var d = Dados.de(p);
            if (!d.getBoolean("confirmado")) return;
            // 2% de chance de cada célula
            if (p.getRandom().nextInt(50) == 0) e.getEntity().spawnAtLocation(Itens.CELULA_KOGURO.get());
            if (p.getRandom().nextInt(50) == 0) e.getEntity().spawnAtLocation(Itens.CELULA_TSUKIMORI.get());
            int antes = Patente.nivel(d);
            d.putInt("vitorias", d.getInt("vitorias") + 1);
            if (Patente.nivel(d) > antes) Poderes.aviso(p, "Nova patente: " + Patente.nome(d));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player.tickCount % 20 == 0 && e.player instanceof ServerPlayer p) {
            Poderes.segundo(p);
        }
    }
}
