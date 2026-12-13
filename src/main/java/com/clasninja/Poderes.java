package com.clasninja;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class Poderes {
    public static void aviso(ServerPlayer p, String texto) {
        Dados.de(p).putLong("msg", p.serverLevel().getGameTime());
        p.displayClientMessage(Component.literal(texto), true);
    }

    private static boolean gastar(ServerPlayer p, CompoundTag d, int custo) {
        if (d.getInt("energia") < custo) {
            aviso(p, "Energia insuficiente (" + d.getInt("energia") + "/" + Patente.energiaMax(d) + ")");
            return false;
        }
        d.putInt("energia", d.getInt("energia") - custo);
        return true;
    }

    public static void usar(ServerPlayer p, int tecla) {
        if (p.isSpectator() || !p.isAlive()) return;
        CompoundTag d = Dados.de(p);
        Familia f = Familia.de(d.getString("cla"));
        if (f == null || !d.getBoolean("confirmado")) {
            aviso(p, "Crie seu personagem: /personagem");
            return;
        }
        if (tecla == 0) tecnica(p, d, f);
        else if (tecla == 3) passo(p, d);
        else if (tecla == 4) invocar(p, d);
        else if (tecla == 5) manto(p, d);
        else if (tecla == 6) trocar(p, d, f);
        else if (f.olho() == null) aviso(p, "Sua família não tem olho especial");
        else if (tecla == 1) {
            d.putBoolean("olho", !d.getBoolean("olho"));
            aviso(p, f.olho() + (d.getBoolean("olho") ? " desperto" : " adormecido"));
        } else if (tecla == 2) supremo(p, d, f);
    }

    /** Busca só entidades do tipo Monster (o jogo já separa por classe), em vez de filtrar todos os seres vivos. */
    private static List<Monster> perto(ServerPlayer p, double raioArea) {
        return p.serverLevel().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(raioArea), Monster::isAlive);
    }

    /** Slots 0 a 3 = jutsus da família. Do 4 em diante = pergaminhos aprendidos. */
    private static String nomeSlot(CompoundTag d, Familia f, int slot) {
        if (slot < 4) return Jutsu.nome(Jutsu.da(f.indice(), slot));
        return "§6" + Pergaminhos.nome(Pergaminhos.aprendidos(d).get(slot - 4));
    }

    private static void tecnica(ServerPlayer p, CompoundTag d, Familia f) {
        List<Integer> extras = Pergaminhos.aprendidos(d);
        int slot = d.getInt("slot");
        if (slot >= 4 + extras.size()) { slot = 0; d.putInt("slot", 0); }
        if (slot >= 4) {
            int idx = extras.get(slot - 4);
            if (gastar(p, d, Pergaminhos.custo(idx))) {
                Pergaminhos.usar(p, idx);
                aviso(p, "§6" + Pergaminhos.nome(idx));
            }
            return;
        }
        int id = Jutsu.da(f.indice(), slot);
        if (gastar(p, d, Jutsu.custo(id))) {
            Jutsu.usar(p, id, f.tier());
            aviso(p, Jutsu.nome(id));
        }
    }

    private static void trocar(ServerPlayer p, CompoundTag d, Familia f) {
        int total = 4 + Pergaminhos.aprendidos(d).size();
        int novo = (d.getInt("slot") + 1) % total;
        d.putInt("slot", novo);
        aviso(p, "Jutsu: " + nomeSlot(d, f, novo));
    }

    private static void fogo(ServerPlayer p, int alcance) {
        ServerLevel mundo = p.serverLevel();
        for (int i = -alcance; i <= alcance; i++) {
            Vec3 dir = p.getLookAngle().yRot(i * 0.15F);
            SmallFireball bola = new SmallFireball(mundo, p, dir.x, dir.y, dir.z);
            bola.setPos(p.getX() + dir.x, p.getEyeY() - 0.2, p.getZ() + dir.z);
            mundo.addFreshEntity(bola);
        }
    }

    private static void raio(ServerPlayer p, Vec3 onde) {
        LightningBolt raio = EntityType.LIGHTNING_BOLT.create(p.serverLevel());
        if (raio == null) return;
        raio.moveTo(onde);
        raio.setCause(p);
        p.serverLevel().addFreshEntity(raio);
    }

    private static void efeito(ServerPlayer p, double area, MobEffect efeito, int ticks, int forca) {
        for (LivingEntity alvo : perto(p, area)) alvo.addEffect(new MobEffectInstance(efeito, ticks, forca));
    }

    /** Poder supremo do olho (H). Lendárias têm o dobro do alcance e da duração. */
    private static void supremo(ServerPlayer p, CompoundTag d, Familia f) {
        if (!d.getBoolean("olho")) { aviso(p, "Desperte o olho primeiro"); return; }
        if (!gastar(p, d, 70)) return;
        int m = f.tier() == 3 ? 2 : 1;
        double area = 10 * m;
        switch (f.ativo()) {
            case 0 -> efeito(p, area, MobEffects.MOVEMENT_SLOWDOWN, 80 * m, 6);
            case 1 -> perto(p, area).forEach(a -> a.setSecondsOnFire(5 * m));
            case 2 -> perto(p, area).forEach(a -> a.knockback(2.0 * m, p.getX() - a.getX(), p.getZ() - a.getZ()));
            case 3 -> efeito(p, area, MobEffects.LEVITATION, 50 * m, 1);
            case 4 -> perto(p, area).stream().limit(4L * m).forEach(a -> raio(p, a.position()));
            case 5 -> fogo(p, 2 * m);
            case 6 -> {
                p.heal(10.0F * m);
                p.removeAllEffects();
            }
            case 7 -> {
                ServerLevel principal = p.server.overworld();
                boolean dia = principal.isDay();
                long base = principal.getDayTime() / 24000L * 24000L;
                principal.setDayTime(base + (dia ? 13000L : 24000L));
                if (dia) principal.setWeatherParameters(0, 2400, true, true);
                else principal.setWeatherParameters(6000, 0, false, false);
                efeito(p, area, MobEffects.LEVITATION, 80, 1);
            }
            case 8 -> perto(p, area).forEach(a -> a.knockback(1.5 * m, a.getX() - p.getX(), a.getZ() - p.getZ()));
            case 9 -> efeito(p, area, MobEffects.POISON, 100 * m, 1);
            case 10 -> efeito(p, area, MobEffects.WITHER, 100 * m, 1);
            default -> efeito(p, area, MobEffects.WEAKNESS, 160 * m, 2);
        }
    }

    private static final MobEffect[] PASSIVOS = {MobEffects.NIGHT_VISION, MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST,
            MobEffects.DAMAGE_RESISTANCE, MobEffects.REGENERATION, MobEffects.JUMP, MobEffects.FIRE_RESISTANCE,
            MobEffects.WATER_BREATHING, MobEffects.DIG_SPEED, MobEffects.ABSORPTION, MobEffects.LUCK,
            MobEffects.SLOW_FALLING, MobEffects.DOLPHINS_GRACE, MobEffects.INVISIBILITY, MobEffects.CONDUIT_POWER};

    /** Efeito contínuo do olho (G). */
    private static void passivo(ServerPlayer p, Familia f) {
        MobEffect e = PASSIVOS[f.passivo()];
        int forca = f.tier() == 3 ? 1 : 0;
        // regeneração e absorção só são renovadas quando acabam; os demais, quando faltam menos de 5s.
        // Assim o efeito não é reenviado ao cliente todo segundo.
        boolean lento = e == MobEffects.REGENERATION || e == MobEffects.ABSORPTION;
        MobEffectInstance atual = p.getEffect(e);
        boolean renovar = atual == null || atual.getAmplifier() < forca || (!lento && atual.getDuration() < 100);
        if (renovar) p.addEffect(new MobEffectInstance(e, 260, forca, false, false));
        if (f.tier() == 3) {
            for (Monster m : perto(p, 24)) {
                if (!m.hasEffect(MobEffects.GLOWING)) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
            }
        }
    }

    /** Manto das caudas: cresce com o número de feras seladas. */
    private static void manto(ServerPlayer p, CompoundTag d) {
        int n = Feras.seladas(d);
        if (n == 0) { aviso(p, "Sele uma fera primeiro: /fera"); return; }
        if (!gastar(p, d, 90)) return;
        int ticks = 200 + n * 20;
        int forca = n >= 20 ? 3 : n >= 10 ? 1 : 0;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, forca));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, forca));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, Math.min(forca, 2)));
    }

    /** Passo das sombras: avanço curto, a partir de Guerreiro. */
    private static void passo(ServerPlayer p, CompoundTag d) {
        if (Patente.nivel(d) < 1) { aviso(p, "Passo das sombras: exige Guerreiro"); return; }
        Vec3 salto = p.getLookAngle().scale(8);
        if (!p.serverLevel().noCollision(p, p.getBoundingBox().move(salto))) {
            aviso(p, "Caminho bloqueado");
            return;
        }
        if (!gastar(p, d, 20)) return;
        p.teleportTo(p.getX() + salto.x, p.getY() + salto.y, p.getZ() + salto.z);
        p.resetFallDistance();
    }

    /** Invoca um lobo guardião (máximo 2), a partir de Mestre. */
    private static void invocar(ServerPlayer p, CompoundTag d) {
        if (Patente.nivel(d) < 2) { aviso(p, "Invocação: exige Mestre"); return; }
        ServerLevel mundo = p.serverLevel();
        int lobos = mundo.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(64),
                w -> p.getUUID().equals(w.getOwnerUUID())).size();
        if (lobos >= 2) { aviso(p, "Você já tem 2 guardiões"); return; }
        if (!gastar(p, d, 60)) return;
        Wolf lobo = EntityType.WOLF.create(mundo);
        if (lobo == null) return;
        lobo.moveTo(p.position());
        lobo.tame(p);
        mundo.addFreshEntity(lobo);
    }

    /** Chamado a cada segundo para cada jogador. */
    public static void segundo(ServerPlayer p) {
        CompoundTag d = Dados.de(p);
        if (!d.getBoolean("confirmado")) return;
        int energia = d.getInt("energia");
        Familia f = Familia.de(d.getString("cla"));
        if (d.getBoolean("olho") && energia >= 3 && f != null && f.olho() != null) {
            energia -= 3;
            passivo(p, f);
        } else {
            d.putBoolean("olho", false);
            // agachado e parado = meditação (recarrega mais rápido)
            boolean medita = p.isCrouching() && p.getDeltaMovement().horizontalDistanceSqr() < 0.001;
            energia = Math.min(Patente.energiaMax(d), energia + (medita ? 12 : 4));
        }
        d.putInt("energia", energia);
        // a energia só aparece se nenhum outro aviso foi mostrado nos últimos 3 segundos
        boolean recente = p.serverLevel().getGameTime() - d.getLong("msg") < 60;
        if (!recente && energia < Patente.energiaMax(d)) {
            p.displayClientMessage(Component.literal("Energia: " + energia + "/" + Patente.energiaMax(d)), true);
        }
    }
}
