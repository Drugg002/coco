package com.clasninja;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class Teclas {
    private static final KeyMapping[] TECLAS = {
            nova("tecnica", GLFW.GLFW_KEY_R),
            nova("olho", GLFW.GLFW_KEY_G),
            nova("distorcao", GLFW.GLFW_KEY_H),
            nova("passo", GLFW.GLFW_KEY_V),
            nova("invocar", GLFW.GLFW_KEY_B),
            nova("manto", GLFW.GLFW_KEY_N),
            nova("trocar", GLFW.GLFW_KEY_X)
    };

    private static KeyMapping nova(String nome, int tecla) {
        return new KeyMapping("key.clasninja." + nome, InputConstants.Type.KEYSYM, tecla, "key.categories.clasninja");
    }

    @Mod.EventBusSubscriber(modid = ClasNinja.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registro {
        @SubscribeEvent
        public static void registrar(RegisterKeyMappingsEvent e) {
            for (KeyMapping k : TECLAS) e.register(k);
        }
    }

    @Mod.EventBusSubscriber(modid = ClasNinja.ID, value = Dist.CLIENT)
    public static final class Uso {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            for (int i = 0; i < TECLAS.length; i++) {
                while (TECLAS[i].consumeClick()) ClasNinja.REDE.sendToServer(new ClasNinja.Tecla(i));
            }
        }
    }
}
