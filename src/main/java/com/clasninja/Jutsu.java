package com.clasninja;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.List;

/** 2000 jutsus: 10 formas x 20 efeitos x 10 variantes. */
public final class Jutsu {
    private static final String[] FORMAS = {"Lança", "Feixe", "Estouro", "Onda", "Anel", "Toque", "Chuva", "Corrente", "Armadura", "Investida"};
    private static final String[] EFEITOS = {"Chamas", "Geada", "Trovão", "Peçonha", "Ruína", "Lama", "Exaustão", "Trevas", "Gravidade", "Vendaval", "Vórtice", "Lâminas", "Sanguessuga", "Revelação", "Estrondo", "Gêiser", "Miragem", "Sifão", "Exílio", "Sentença"};
    private static final String[] VARIANTES = {"Pura", "Ampla", "Brutal", "Persistente", "Vampírica", "Guardiã", "Veloz", "Dupla", "Serena", "Vital"};
    private static final SimpleParticleType[] PARTICULAS = {ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.ELECTRIC_SPARK,
                ParticleTypes.SNEEZE, ParticleTypes.SOUL, ParticleTypes.SPLASH, ParticleTypes.SMOKE,
                ParticleTypes.SQUID_INK, ParticleTypes.END_ROD, ParticleTypes.CLOUD, ParticleTypes.PORTAL,
                ParticleTypes.CRIT, ParticleTypes.DAMAGE_INDICATOR, ParticleTypes.ENCHANT, ParticleTypes.POOF,
                ParticleTypes.BUBBLE_POP, ParticleTypes.WITCH, ParticleTypes.NAUTILUS, ParticleTypes.REVERSE_PORTAL,
                ParticleTypes.ENCHANTED_HIT};
    private static final int[] CUSTOS = {15, 25, 30, 25, 30, 15, 35, 30, 20, 25};

    /** Cada família recebe 4 jutsus que nenhuma outra tem. */
    public static int da(int familia, int slot) { return (int) (((familia * 4L + slot) * 7919L) % 2000L); }

    public static String nome(int id) {
        return FORMAS[id % 10] + " de " + EFEITOS[id / 10 % 20] + " (" + VARIANTES[id / 200] + ")";
    }

    public static int custo(int id) {
        int c = CUSTOS[id % 10] + (id / 10 % 20 == 19 ? 10 : 0);
        return id / 200 == 8 ? c * 6 / 10 : c;
    }

    private static List<Mob> inimigos(ServerPlayer p, Vec3 centro, double r) {
        return p.serverLevel().getEntitiesOfClass(Mob.class,
                new net.minecraft.world.phys.AABB(centro, centro).inflate(r),
                e -> e instanceof Enemy && e.isAlive() && e.position().distanceTo(centro) <= r + 1);
    }

    private static List<Mob> linha(ServerPlayer p, double alcance) {
        Vec3 olho = p.getEyePosition();
        Vec3 fim = olho.add(p.getLookAngle().scale(alcance));
        return inimigos(p, olho, alcance).stream()
                .filter(e -> e.getBoundingBox().inflate(0.6).clip(olho, fim).isPresent() && p.hasLineOfSight(e))
                .sorted(Comparator.comparingDouble(p::distanceTo)).toList();
    }

    public static void usar(ServerPlayer p, int id, int tier) {
        int forma = id % 10, efeito = id / 10 % 20, variante = id / 200;
        double area = (variante == 1 ? 1.5 : 1.0);
        float poder = (4 + 2 * tier) * (variante == 2 ? 1.5F : 1.0F);
        int tempo = (60 + 20 * tier) * (variante == 3 ? 2 : 1);
        Vec3 mira = p.pick(30, 1.0F, false).getLocation();
        List<Mob> alvos = switch (forma) {
            case 0 -> linha(p, 30 * area).stream().limit(1).toList();
            case 1 -> linha(p, 20 * area);
            case 2 -> inimigos(p, mira, 4 * area);
            case 3 -> inimigos(p, p.position(), 9 * area).stream()
                    .filter(e -> e.position().subtract(p.position()).normalize().dot(p.getLookAngle()) > 0.6).toList();
            case 4 -> inimigos(p, p.position(), 6 * area);
            case 5 -> linha(p, 4 * area).stream().limit(1).toList();
            case 6 -> inimigos(p, mira, 7 * area);
            case 7 -> inimigos(p, mira, 8 * area).stream().limit(5).toList();
            case 8 -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, tempo, 1));
                yield inimigos(p, p.position(), 4 * area);
            }
            default -> {
                Vec3 salto = p.getLookAngle().scale(6 * area);
                if (p.serverLevel().noCollision(p, p.getBoundingBox().move(salto))) {
                    p.teleportTo(p.getX() + salto.x, p.getY() + salto.y, p.getZ() + salto.z);
                    p.resetFallDistance();
                }
                yield inimigos(p, p.position(), 4 * area);
            }
        };
        if (forma == 5) poder *= 2;
        for (LivingEntity alvo : alvos) {
            aplicar(p, alvo, efeito, poder, tempo);
            if (variante == 7) {
                alvo.invulnerableTime = 0;
                aplicar(p, alvo, efeito, poder * 0.5F, tempo);
            }
            if (variante == 4) p.heal(1.0F);
        }
        if (variante == 5) p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, tempo, 0));
        if (variante == 6) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, tempo, 1));
        if (variante == 9) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, tempo, 0));
    }

    private static void estado(LivingEntity alvo, MobEffect e, int tempo, int forca) {
        alvo.addEffect(new MobEffectInstance(e, tempo, forca));
    }

    private static void aplicar(ServerPlayer p, LivingEntity alvo, int efeito, float poder, int tempo) {
        ServerLevel mundo = p.serverLevel();
        mundo.sendParticles(PARTICULAS[efeito], alvo.getX(), alvo.getY() + 1, alvo.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
        float dano = poder * 0.5F;
        switch (efeito) {
            case 0 -> alvo.setSecondsOnFire(tempo / 20);
            case 1 -> {
                alvo.setTicksFrozen(tempo * 2);
                estado(alvo, MobEffects.MOVEMENT_SLOWDOWN, tempo, 1);
            }
            case 2 -> {
                LightningBolt raio = EntityType.LIGHTNING_BOLT.create(mundo);
                if (raio != null) {
                    raio.moveTo(alvo.position());
                    raio.setCause(p);
                    mundo.addFreshEntity(raio);
                }
            }
            case 3 -> estado(alvo, MobEffects.POISON, tempo, 1);
            case 4 -> estado(alvo, MobEffects.WITHER, tempo, 1);
            case 5 -> estado(alvo, MobEffects.MOVEMENT_SLOWDOWN, tempo, 4);
            case 6 -> estado(alvo, MobEffects.WEAKNESS, tempo, 2);
            case 7 -> {
                estado(alvo, MobEffects.BLINDNESS, tempo, 0);
                if (alvo instanceof Mob m) m.setTarget(null);
                dano = poder * 0.8F;
            }
            case 8 -> estado(alvo, MobEffects.LEVITATION, tempo / 2, 1);
            case 9 -> alvo.knockback(2.5, p.getX() - alvo.getX(), p.getZ() - alvo.getZ());
            case 10 -> alvo.knockback(1.5, alvo.getX() - p.getX(), alvo.getZ() - p.getZ());
            case 11 -> dano = poder * 1.5F;
            case 12 -> p.heal(poder * 0.25F);
            case 13 -> estado(alvo, MobEffects.GLOWING, tempo * 3, 0);
            case 14 -> mundo.explode(p, alvo.getX(), alvo.getY(), alvo.getZ(), 1.5F, Level.ExplosionInteraction.NONE);
            case 15 -> {
                alvo.setDeltaMovement(alvo.getDeltaMovement().add(0, 1.1, 0));
                alvo.hurtMarked = true;
            }
            case 16 -> {
                if (alvo instanceof Mob m) {
                    m.setTarget(null);
                    m.getNavigation().stop();
                }
                estado(alvo, MobEffects.MOVEMENT_SLOWDOWN, tempo / 2, 6);
            }
            case 17 -> {
                var d = Dados.de(p);
                d.putInt("energia", Math.min(Patente.energiaMax(d), d.getInt("energia") + 5));
            }
            case 18 -> alvo.randomTeleport(alvo.getX() + p.getRandom().nextInt(17) - 8, alvo.getY(),
                    alvo.getZ() + p.getRandom().nextInt(17) - 8, true);
            default -> dano = alvo.getHealth() < alvo.getMaxHealth() * 0.3F ? poder * 3 : poder * 0.5F;
        }
        alvo.hurt(p.damageSources().indirectMagic(p, p), dano);
    }
}
