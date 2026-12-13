package com.clasninja;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ClasNinja.ID)
public final class Feras {
    private static final String[] NOMES = {"Teiarok", "Duneth", "Gelivar", "Venomir", "Brutak", "Flechor",
            "Ignavar", "Morgula", "Putrax", "Ossaryn", "Magroth", "Vazior", "Cinzar", "Pratix", "Fendra",
            "Espectra", "Trombar", "Abissor", "Nocturna", "Primordia"};
    private static final EntityType<?>[] CORPOS = {EntityType.SPIDER, EntityType.HUSK, EntityType.STRAY,
            EntityType.CAVE_SPIDER, EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.BLAZE, EntityType.WITCH,
            EntityType.ZOMBIE, EntityType.SKELETON, EntityType.EVOKER, EntityType.ENDERMAN,
            EntityType.WITHER_SKELETON, EntityType.SILVERFISH, EntityType.ENDERMITE, EntityType.VEX,
            EntityType.ZOGLIN, EntityType.DROWNED, EntityType.PHANTOM, EntityType.RAVAGER};
    private static final int TODAS_19 = (1 << 19) - 1;
    /** Espera entre um desafio e outro: 5 minutos. */
    private static final long ESPERA = 6000;

    /** Marca leve nas feras: consultar tags não aloca nada, ao contrário de getPersistentData(). */
    public static final String TAG = "clasninja_fera";

    public static boolean ehFera(Entity e) { return e.getTags().contains(TAG) || e.getPersistentData().contains("fera"); }

    public static int seladas(CompoundTag d) { return Integer.bitCount(d.getInt("feras")); }

    private static void dizer(ServerPlayer p, String t) { p.sendSystemMessage(Component.literal(t)); }

    public static void registrar(CommandDispatcher<CommandSourceStack> disp) {
        disp.register(Commands.literal("fera")
                .executes(c -> lista(c.getSource().getPlayerOrException()))
                .then(Commands.literal("selar").executes(c -> selar(c.getSource().getPlayerOrException())))
                .then(Commands.literal("desafiar")
                        .then(Commands.argument("caudas", IntegerArgumentType.integer(1, 20))
                                .executes(c -> desafiar(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "caudas"))))));
    }

    private static int lista(ServerPlayer p) {
        int mascara = Dados.de(p).getInt("feras");
        for (int n = 1; n <= 20; n++) {
            boolean tem = (mascara & (1 << (n - 1))) != 0;
            dizer(p, n + " cauda(s): " + NOMES[n - 1] + (tem ? " §a[selada]" : ""));
        }
        return 1;
    }

    private static int desafiar(ServerPlayer p, int n) throws CommandSyntaxException {
        CompoundTag d = Dados.de(p);
        int mascara = d.getInt("feras");
        if (!d.getBoolean("confirmado")) { dizer(p, "Crie seu personagem: /personagem"); return 0; }
        if ((mascara & (1 << (n - 1))) != 0) { dizer(p, "Essa fera já está selada em você."); return 0; }
        if (n == 20 && (mascara & TODAS_19) != TODAS_19) {
            dizer(p, "Sele as 19 feras antes de desafiar a de 20 caudas.");
            return 0;
        }
        ServerLevel mundo = p.serverLevel();
        long agora = mundo.getGameTime();
        if (d.contains("desafio") && agora - d.getLong("desafio") < ESPERA) {
            long falta = (ESPERA - (agora - d.getLong("desafio"))) / 20 + 1;
            dizer(p, "As feras ainda se recuperam. Espere " + falta + "s para desafiar de novo.");
            return 0;
        }
        for (var e : mundo.getAllEntities()) {
            if (e.isAlive() && e.getTags().contains(TAG) && e.getPersistentData().getInt("fera") == n) {
                dizer(p, "Essa fera já está solta no mundo.");
                return 0;
            }
        }
        if (!(CORPOS[n - 1].create(mundo) instanceof Mob fera)) return 0;
        var frente = p.getLookAngle().multiply(1, 0, 1).normalize().scale(5);
        fera.moveTo(p.getX() + frente.x, p.getY() + 1, p.getZ() + frente.z);
        fera.addTag(TAG);
        fera.getPersistentData().putInt("fera", n);
        fera.getPersistentData().putUUID("dono", p.getUUID());
        fera.setPersistenceRequired();
        var vida = fera.getAttribute(Attributes.MAX_HEALTH);
        if (vida != null) vida.setBaseValue(50 + 30 * n);
        var dano = fera.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dano != null) dano.setBaseValue(4 + n * 0.8);
        fera.setHealth(fera.getMaxHealth());
        fera.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0));
        fera.setCustomName(Component.literal(NOMES[n - 1] + " (" + n + " caudas)"));
        fera.setCustomNameVisible(true);
        fera.setTarget(p);
        mundo.addFreshEntity(fera);
        d.putLong("desafio", agora);
        dizer(p, NOMES[n - 1] + " apareceu! Enfraqueça até 25% de vida e use /fera selar");
        return 1;
    }

    private static int selar(ServerPlayer p) throws CommandSyntaxException {
        CompoundTag d = Dados.de(p);
        if (!d.getBoolean("mitico")) {
            dizer(p, "Só quem tem o Olho Astral consegue selar uma fera.");
            return 0;
        }
        for (Mob fera : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12),
                e -> e.isAlive() && ehFera(e))) {
            if (!p.getUUID().equals(fera.getPersistentData().getUUID("dono"))) continue;
            if (fera.getHealth() > fera.getMaxHealth() * 0.25F) {
                dizer(p, "Ainda está forte: " + (int) (100 * fera.getHealth() / fera.getMaxHealth()) + "% de vida");
                return 0;
            }
            int n = fera.getPersistentData().getInt("fera");
            d.putInt("feras", d.getInt("feras") | (1 << (n - 1)));
            fera.discard();
            dizer(p, "§6" + NOMES[n - 1] + " foi selada! (" + seladas(d) + "/20)");
            return 1;
        }
        dizer(p, "Nenhuma fera sua por perto.");
        return 0;
    }

    /** Ataque especial das feras a cada 6 segundos. */
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        // este evento roda para TODO ser vivo a cada tick: sai logo, e só continua a cada 10 ticks nas feras
        if (e.getEntity().tickCount % 10 != 0) return;
        if (!(e.getEntity() instanceof Mob fera) || !fera.getTags().contains(TAG)
                || !(fera.level() instanceof ServerLevel mundo)) return;
        int n = fera.getPersistentData().getInt("fera");
        if (n == 0) return;
        mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, fera.getX(), fera.getY() + 1, fera.getZ(),
                n, 0.6, 0.5, 0.6, 0.02);
        if (fera.tickCount % 120 != 0) return;
        LivingEntity alvo = fera.getTarget();
        if (alvo == null || fera.distanceTo(alvo) > 16) return;
        MobEffect[] efeitos = {MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON, MobEffects.WEAKNESS,
                MobEffects.BLINDNESS, MobEffects.WITHER};
        alvo.addEffect(new MobEffectInstance(efeitos[(n - 1) % efeitos.length], 40 + n * 4, n / 10));
        alvo.knockback(0.5 + n * 0.05, fera.getX() - alvo.getX(), fera.getZ() - alvo.getZ());
    }
}
