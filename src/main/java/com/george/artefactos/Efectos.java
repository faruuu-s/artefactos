package com.george.artefactos;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.status.Statuses;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.status.PersistentStatus;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lo que hace cada efecto en el servidor. */
public final class Efectos {
    private static final Map<String, Integer> EDAD = new HashMap<>();

    public static void tick(MinecraftServer servidor) {
        for (ServerPlayer jugador : servidor.getPlayerList().getPlayers()) {
            for (Efecto e : Efecto.values()) {
                String clave = jugador.getUUID() + e.id;
                if (!jugador.hasEffect(e.holder)) {
                    EDAD.remove(clave);
                    continue;
                }
                if (e.protegido(jugador) || !jugador.isAlive() || jugador.isCreative() || jugador.isSpectator()) {
                    jugador.removeEffect(e.holder);
                    EDAD.remove(clave);
                    continue;
                }
                int edad = EDAD.merge(clave, 1, Integer::sum);
                if (edad >= Efecto.ENTRADA) aplicar(jugador, e, edad - Efecto.ENTRADA);
            }
        }
    }

    private static void aplicar(ServerPlayer j, Efecto e, int t) {
        switch (e) {
            case CAUSTHROS -> {
                if (t == 0) estadoEquipo(j, Statuses.INSTANCE.getBURN(), "fire", null);
                if (t % 40 == 0) {
                    j.igniteForTicks(30);
                    danar(j, 1f);
                }
                particulas(j, ParticleTypes.FLAME, t, 4);
            }
            case IGNIVAR -> {
                if (t == 0) estadoEquipo(j, Statuses.INSTANCE.getBURN(), "fire", null);
                if (t % 20 == 0) {
                    j.igniteForTicks(30);
                    danar(j, 3f);
                }
                particulas(j, ParticleTypes.LAVA, t, 4);
            }
            case MIASMA_HIDROLICO -> {
                if (t == 0) estadoEquipo(j, Statuses.INSTANCE.getPOISON(), "poison", "steel");
                if (t % 50 == 0) danar(j, 1f);
                particulas(j, ParticleTypes.SNEEZE, t, 5);
            }
            case NEKROSIL -> {
                if (t == 0) estadoEquipo(j, Statuses.INSTANCE.getPOISON_BADLY(), "poison", "steel");
                if (t % 30 == 0) danar(j, 2.5f);
                particulas(j, ParticleTypes.WITCH, t, 4);
            }
            case THANATOSIS -> {
                if (t == 0) estadoEquipo(j, Statuses.INSTANCE.getPARALYSIS(), "electric", null);
                // Cada 2 segundos pega mas fuerte: 1, 2, 3... hasta 6
                if (t % 40 == 0) danar(j, Math.min(6, 1 + t / 40));
                particulas(j, ParticleTypes.ELECTRIC_SPARK, t, 3);
            }
            case VIRIDOX -> {
                if (t % 100 == 0) {
                    j.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, true, false, false));
                }
                if (t % 60 == 0) drenarEquipo(j);
                // Cuanto mas dura, mas seguido se desordenan las cosas
                int cada = Math.max(15, 80 - t / 10);
                if (t > 0 && t % cada == 0) {
                    moverInventario(j);
                    moverEquipo(j);
                }
                particulas(j, ParticleTypes.SPORE_BLOSSOM_AIR, t, 2);
            }
            case INSANIUM -> {
                // Sube unos 2 bloques, se queda un instante y lo estampa
                int paso = t % 60;
                if (paso == 0) empujar(j, new Vec3(0, 0.55, 0));
                if (paso > 6 && paso < 16) empujar(j, new Vec3(0, 0.02, 0));
                if (paso == 16) empujar(j, new Vec3(0, -1.6, 0));
                if (paso == 22) {
                    danar(j, 5f);
                    j.serverLevel().sendParticles(ParticleTypes.CRIT, j.getX(), j.getY() + 0.2, j.getZ(),
                            30, 0.5, 0.1, 0.5, 0.2);
                }
                particulas(j, ParticleTypes.PORTAL, t, 2);
            }
            case LITHORAX -> {
                if (t % 50 == 25) soltarObjeto(j);
            }
        }
    }

    private static void danar(ServerPlayer j, float cantidad) {
        j.hurt(j.damageSources().magic(), cantidad);
    }

    private static void empujar(ServerPlayer j, Vec3 velocidad) {
        j.setDeltaMovement(velocidad);
        j.hurtMarked = true;
    }

    private static void particulas(ServerPlayer j, ParticleOptions tipo, int t, int cada) {
        if (t % cada != 0) return;
        j.serverLevel().sendParticles(tipo, j.getX(), j.getY() + 1, j.getZ(), 6, 0.4, 0.6, 0.4, 0.02);
    }

    private static boolean esTipo(Pokemon p, String tipo) {
        if (tipo == null) return false;
        for (ElementalType t : p.getTypes()) {
            if (t.getName().equalsIgnoreCase(tipo)) return true;
        }
        return false;
    }

    private static void estadoEquipo(ServerPlayer j, PersistentStatus estado, String inmune, String inmune2) {
        for (Pokemon p : Cobblemon.INSTANCE.getStorage().getParty(j)) {
            if (p.getStatus() != null || p.getCurrentHealth() <= 0) continue;
            if (esTipo(p, inmune) || esTipo(p, inmune2)) continue;
            p.applyStatus(estado);
        }
    }

    /** Infestacion: quita vida poco a poco, sin llegar a debilitar. Planta es inmune. */
    private static void drenarEquipo(ServerPlayer j) {
        for (Pokemon p : Cobblemon.INSTANCE.getStorage().getParty(j)) {
            if (p.getCurrentHealth() <= 1 || esTipo(p, "grass")) continue;
            p.setCurrentHealth(Math.max(1, p.getCurrentHealth() - Math.max(1, p.getMaxHealth() / 16)));
        }
    }

    private static void moverEquipo(ServerPlayer j) {
        PlayerPartyStore equipo = Cobblemon.INSTANCE.getStorage().getParty(j);
        equipo.swap(j.getRandom().nextInt(6), j.getRandom().nextInt(6));
    }

    private static void moverInventario(ServerPlayer j) {
        Inventory inv = j.getInventory();
        for (int i = 0; i < 3; i++) {
            int a = j.getRandom().nextInt(36);
            int b = j.getRandom().nextInt(36);
            ItemStack primero = inv.getItem(a);
            inv.setItem(a, inv.getItem(b));
            inv.setItem(b, primero);
        }
    }

    /** Suelta una unidad de un objeto al azar. */
    private static void soltarObjeto(ServerPlayer j) {
        Inventory inv = j.getInventory();
        int inicio = j.getRandom().nextInt(36);
        for (int i = 0; i < 36; i++) {
            int ranura = (inicio + i) % 36;
            if (!inv.getItem(ranura).isEmpty()) {
                j.drop(inv.removeItem(ranura, 1), false, true);
                return;
            }
        }
    }

    private Efectos() {}
}
