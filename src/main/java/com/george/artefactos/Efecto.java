package com.george.artefactos;

import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** Los 8 efectos de los gimnasios. Su logica esta en Efectos. */
public enum Efecto {
    CAUSTHROS("causthros", 0xE0641E, "roca"),
    MIASMA_HIDROLICO("miasma_hidrolico", 0x7FA83C, "agua"),
    THANATOSIS("thanatosis", 0xF2E23A, "electrico"),
    VIRIDOX("viridox", 0x2FAE55, "planta"),
    NEKROSIL("nekrosil", 0x7A1FA8, "veneno"),
    INSANIUM("insanium", 0xE8489A, "psiquico"),
    IGNIVAR("ignivar", 0xC4120A, "calor"),
    LITHORAX("lithorax", 0x8A6436, "tierra");

    /** Ticks que dura la entrada en pantalla antes de que empiece el dano (2 segundos). */
    public static final int ENTRADA = 40;

    public final String id;
    public final int color;
    private final String amuleto;
    public Holder<MobEffect> holder;

    Efecto(String id, int color, String amuleto) {
        this.id = id;
        this.color = color;
        this.amuleto = amuleto;
    }

    private static final class Simple extends MobEffect {
        Simple(int color) {
            super(MobEffectCategory.HARMFUL, color);
        }
    }

    public static void registrar() {
        for (Efecto e : values()) {
            e.holder = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
                    ResourceLocation.fromNamespaceAndPath("artefactos", e.id), new Simple(e.color));
        }
    }

    public boolean protegido(LivingEntity entidad) {
        Item item = BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("artefactos", "amuleto_" + amuleto));
        return TrinketsApi.getTrinketComponent(entidad).map(c -> c.isEquipped(item)).orElse(false);
    }
}
