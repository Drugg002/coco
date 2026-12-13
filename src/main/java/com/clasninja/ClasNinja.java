package com.clasninja;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(ClasNinja.ID)
public class ClasNinja {
    public static final String ID = "clasninja";
    public static final SimpleChannel REDE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Tecla(int id) {}

    public ClasNinja() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        Itens.ITENS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(Itens.ZARINGA);
                e.accept(Itens.CELULA_KOGURO);
                e.accept(Itens.CELULA_TSUKIMORI);
                e.accept(Itens.OLHO_ASTRAL);
                for (var r : Itens.PERGAMINHOS) e.accept(r);
            }
        });

        REDE.registerMessage(0, Tecla.class,
                (msg, buf) -> buf.writeVarInt(msg.id()),
                buf -> new Tecla(buf.readVarInt()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        if (ctx.get().getSender() != null) Poderes.usar(ctx.get().getSender(), msg.id());
                    });
                    ctx.get().setPacketHandled(true);
                });
    }
}
