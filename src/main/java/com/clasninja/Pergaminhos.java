package com.clasninja;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pergaminhos lendários: 8 jutsus que só se aprendem achando o pergaminho em estruturas antigas.
 * Os jutsus aprendidos entram no ciclo do X, depois dos 4 jutsus da família.
 */
@Mod.EventBusSubscriber(modid = ClasNinja.ID)
public final class Pergaminhos {
    public record Info(String id, String nome, String descricao, int custo, String onde) {}

    public static final Info[] LISTA = {
            new Info("brasas", "Dragão de Brasas", "Uma onda de fogo incendeia e fere tudo à frente.", 80,
                    "pirâmides do deserto e fortalezas do Nether (bastiões)"),
            new Info("laminas", "Mil Lâminas", "Lâminas invisíveis cortam os 10 inimigos mais próximos.", 70,
                    "templos da selva e postos de saqueadores"),
            new Info("trovao", "Julgamento do Trovão", "Raios caem sobre até 6 inimigos num raio de 20 blocos.", 90,
                    "bibliotecas das fortalezas (stronghold)"),
            new Info("montanha", "Selo da Montanha", "Pele de rocha: resistência e absorção, e repele quem estiver perto.", 80,
                    "cidades antigas (Ancient City)"),
            new Info("veu", "Véu das Sombras", "Invisibilidade, velocidade e os monstros perdem você de vista.", 60,
                    "cidades do End e postos de saqueadores"),
            new Info("mare", "Maré Ancestral", "Puxa os inimigos, os atola e cura você.", 70,
                    "tesouros enterrados, naufrágios e ruínas submarinas"),
            new Info("sabio", "Respiração do Sábio", "Cura total, remove efeitos ruins e regenera.", 100,
                    "corredores das fortalezas e minas abandonadas (muito raro)"),
            new Info("vazio", "Selo do Vazio", "Ergue os inimigos no ar, enfraquece e fere.", 85,
                    "mansões, portais em ruínas e fortalezas do Nether")
    };

    public static String nome(int i) { return LISTA[i].nome(); }
    public static int custo(int i) { return LISTA[i].custo(); }

    // ---------- o que o jogador já aprendeu ----------

    public static boolean sabe(CompoundTag d, int i) { return (d.getInt("pergaminhos") & (1 << i)) != 0; }

    public static void aprender(CompoundTag d, int i) { d.putInt("pergaminhos", d.getInt("pergaminhos") | (1 << i)); }

    public static List<Integer> aprendidos(CompoundTag d) {
        List<Integer> lista = new ArrayList<>();
        for (int i = 0; i < LISTA.length; i++) if (sabe(d, i)) lista.add(i);
        return lista;
    }

    // ---------- comandos ----------

    public static void registrar(CommandDispatcher<CommandSourceStack> disp) {
        disp.register(Commands.literal("pergaminho")
                .executes(c -> listar(c.getSource().getPlayerOrException()))
                .then(Commands.literal("dar").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("numero", IntegerArgumentType.integer(1, LISTA.length))
                                .executes(c -> dar(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "numero") - 1)))));
    }

    private static int listar(ServerPlayer p) {
        CompoundTag d = Dados.de(p);
        p.sendSystemMessage(Component.literal("§6=== Pergaminhos lendários (" + aprendidos(d).size() + "/" + LISTA.length + ") ==="));
        for (int i = 0; i < LISTA.length; i++) {
            Info info = LISTA[i];
            if (sabe(d, i)) {
                p.sendSystemMessage(Component.literal("§e" + (i + 1) + ". " + info.nome() + "§r (" + info.custo() + " de energia): " + info.descricao()));
            } else {
                p.sendSystemMessage(Component.literal("§7" + (i + 1) + ". ??? - dica: procure em " + info.onde()));
            }
        }
        return 1;
    }

    private static int dar(ServerPlayer p, int i) {
        ItemStack pilha = new ItemStack(Itens.PERGAMINHOS.get(i).get());
        if (!p.getInventory().add(pilha)) p.drop(pilha, false);
        p.sendSystemMessage(Component.literal("Pergaminho entregue: " + nome(i)));
        return 1;
    }

    // ---------- onde os pergaminhos aparecem ----------

    /** Tabela de baú, chance por baú e quais pergaminhos podem sair dele. */
    private record Local(String tabela, float chance, int... pergaminhos) {}

    private static final Local[] LOCAIS = {
            new Local("chests/desert_pyramid", 0.12F, 0),
            new Local("chests/bastion_treasure", 0.25F, 0),
            new Local("chests/jungle_temple", 0.15F, 1),
            new Local("chests/pillager_outpost", 0.08F, 1, 4),
            new Local("chests/stronghold_library", 0.30F, 2),
            new Local("chests/ancient_city", 0.06F, 3),
            new Local("chests/end_city_treasure", 0.20F, 4),
            new Local("chests/buried_treasure", 0.35F, 5),
            new Local("chests/shipwreck_treasure", 0.08F, 5),
            new Local("chests/underwater_ruin_big", 0.10F, 5),
            new Local("chests/stronghold_corridor", 0.04F, 6),
            new Local("chests/stronghold_crossing", 0.03F, 6),
            new Local("chests/abandoned_mineshaft", 0.01F, 6),
            new Local("chests/woodland_mansion", 0.12F, 7),
            new Local("chests/ruined_portal", 0.06F, 7),
            new Local("chests/nether_bridge", 0.05F, 7)
    };

    @SubscribeEvent
    public static void carregar(LootTableLoadEvent e) {
        ResourceLocation nome = e.getName();
        if (!nome.getNamespace().equals("minecraft")) return;
        for (Local l : LOCAIS) {
            if (!nome.getPath().equals(l.tabela())) continue;
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(l.chance()));
            for (int i : l.pergaminhos()) pool.add(LootItem.lootTableItem(Itens.PERGAMINHOS.get(i).get()));
            e.getTable().addPool(pool.build());
        }
    }

    // ---------- os jutsus ----------

    private static List<Mob> inimigos(ServerPlayer p, double raio) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(raio),
                e -> e instanceof Enemy && e.isAlive() && e.distanceTo(p) <= raio);
    }

    private static void ferir(ServerPlayer p, LivingEntity alvo, float dano) {
        alvo.hurt(p.damageSources().indirectMagic(p, p), dano);
    }

    private static void particulas(ServerPlayer p, ParticleOptions tipo, Vec3 onde, int n, double espalhar) {
        p.serverLevel().sendParticles(tipo, onde.x, onde.y, onde.z, n, espalhar, espalhar, espalhar, 0.03);
    }

    private static void raio(ServerPlayer p, Vec3 onde) {
        LightningBolt raio = EntityType.LIGHTNING_BOLT.create(p.serverLevel());
        if (raio == null) return;
        raio.moveTo(onde);
        raio.setCause(p);
        p.serverLevel().addFreshEntity(raio);
    }

    private static void efeito(LivingEntity alvo, MobEffect e, int ticks, int forca) {
        alvo.addEffect(new MobEffectInstance(e, ticks, forca));
    }

    public static void usar(ServerPlayer p, int i) {
        ServerLevel mundo = p.serverLevel();
        Vec3 olhar = p.getLookAngle();
        switch (i) {
            case 0 -> { // Dragão de Brasas
                for (int t = 1; t <= 12; t++) particulas(p, ParticleTypes.FLAME, p.getEyePosition().add(olhar.scale(t)), 10, 0.5);
                for (LivingEntity a : inimigos(p, 12)) {
                    if (a.position().subtract(p.position()).normalize().dot(olhar) > 0.5) {
                        a.setSecondsOnFire(8);
                        ferir(p, a, 8.0F);
                    }
                }
            }
            case 1 -> { // Mil Lâminas
                inimigos(p, 12).stream().sorted(Comparator.comparingDouble(p::distanceTo)).limit(10).forEach(a -> {
                    particulas(p, ParticleTypes.SWEEP_ATTACK, a.position().add(0, 1, 0), 3, 0.4);
                    particulas(p, ParticleTypes.CRIT, a.position().add(0, 1, 0), 15, 0.5);
                    ferir(p, a, 8.0F);
                });
            }
            case 2 -> { // Julgamento do Trovão
                inimigos(p, 20).stream().sorted(Comparator.comparingDouble(p::distanceTo)).limit(6)
                        .forEach(a -> raio(p, a.position()));
            }
            case 3 -> { // Selo da Montanha
                efeito(p, MobEffects.DAMAGE_RESISTANCE, 300, 2);
                efeito(p, MobEffects.ABSORPTION, 300, 3);
                particulas(p, ParticleTypes.CLOUD, p.position().add(0, 1, 0), 40, 1.0);
                for (LivingEntity a : inimigos(p, 6)) a.knockback(2.0, p.getX() - a.getX(), p.getZ() - a.getZ());
            }
            case 4 -> { // Véu das Sombras
                efeito(p, MobEffects.INVISIBILITY, 400, 0);
                efeito(p, MobEffects.MOVEMENT_SPEED, 400, 1);
                particulas(p, ParticleTypes.SMOKE, p.position().add(0, 1, 0), 40, 0.8);
                for (LivingEntity a : inimigos(p, 16)) {
                    if (a instanceof Mob m) {
                        m.setTarget(null);
                        m.getNavigation().stop();
                    }
                }
            }
            case 5 -> { // Maré Ancestral
                for (LivingEntity a : inimigos(p, 14)) {
                    a.knockback(1.8, a.getX() - p.getX(), a.getZ() - p.getZ());
                    efeito(a, MobEffects.MOVEMENT_SLOWDOWN, 100, 3);
                    particulas(p, ParticleTypes.SPLASH, a.position().add(0, 1, 0), 30, 0.5);
                    ferir(p, a, 6.0F);
                }
                p.heal(6.0F);
                efeito(p, MobEffects.WATER_BREATHING, 400, 0);
                particulas(p, ParticleTypes.BUBBLE_POP, p.position().add(0, 1, 0), 40, 1.0);
            }
            case 6 -> { // Respiração do Sábio
                p.heal(p.getMaxHealth());
                for (MobEffectInstance ativo : new ArrayList<>(p.getActiveEffects())) {
                    if (!ativo.getEffect().isBeneficial()) p.removeEffect(ativo.getEffect());
                }
                efeito(p, MobEffects.REGENERATION, 200, 2);
                particulas(p, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 30, 0.8);
            }
            default -> { // Selo do Vazio
                for (LivingEntity a : inimigos(p, 14)) {
                    efeito(a, MobEffects.LEVITATION, 60, 1);
                    efeito(a, MobEffects.WEAKNESS, 200, 2);
                    particulas(p, ParticleTypes.REVERSE_PORTAL, a.position().add(0, 1, 0), 30, 0.5);
                    ferir(p, a, 6.0F);
                }
            }
        }
    }
}
