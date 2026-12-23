package com.george.artefactos;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/** Los 18 amuletos de tipo. Cada uno va en una ranura de Trinkets. */
public class Amuleto extends TrinketItem {
    private record Poder(Holder<MobEffect> efecto, int nivel) {}
    private record Tipo(String id, Poder... poderes) {}

    public static final List<Item> ITEMS = new ArrayList<>();
    private final Tipo tipo;

    private Amuleto(Tipo tipo, Item.Properties propiedades) {
        super(propiedades);
        this.tipo = tipo;
    }

    public static void registrar() {
        Tipo[] tipos = {
            new Tipo("normal", new Poder(MobEffects.LUCK, 0)),
            new Tipo("calor", new Poder(MobEffects.FIRE_RESISTANCE, 0)),
            new Tipo("agua", new Poder(MobEffects.WATER_BREATHING, 0), new Poder(MobEffects.DOLPHINS_GRACE, 0)),
            new Tipo("planta", new Poder(MobEffects.REGENERATION, 0)),
            new Tipo("electrico", new Poder(MobEffects.MOVEMENT_SPEED, 1)),
            new Tipo("hielo", new Poder(MobEffects.DAMAGE_RESISTANCE, 0)),
            new Tipo("lucha", new Poder(MobEffects.DAMAGE_BOOST, 0)),
            new Tipo("veneno"),
            new Tipo("tierra", new Poder(MobEffects.DIG_SPEED, 1)),
            new Tipo("volador", new Poder(MobEffects.SLOW_FALLING, 0)),
            new Tipo("psiquico", new Poder(MobEffects.NIGHT_VISION, 0)),
            new Tipo("bicho", new Poder(MobEffects.JUMP, 1)),
            new Tipo("roca", new Poder(MobEffects.DAMAGE_RESISTANCE, 0)),
            new Tipo("fantasma", new Poder(MobEffects.INVISIBILITY, 0)),
            new Tipo("dragon", new Poder(MobEffects.DAMAGE_BOOST, 0), new Poder(MobEffects.SLOW_FALLING, 0)),
            new Tipo("siniestro", new Poder(MobEffects.NIGHT_VISION, 0), new Poder(MobEffects.MOVEMENT_SPEED, 0)),
            new Tipo("acero", new Poder(MobEffects.DAMAGE_RESISTANCE, 0), new Poder(MobEffects.DIG_SPEED, 0)),
            new Tipo("hada", new Poder(MobEffects.REGENERATION, 0), new Poder(MobEffects.LUCK, 0))
        };
        for (Tipo t : tipos) {
            ITEMS.add(Registry.register(BuiltInRegistries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("artefactos", "amuleto_" + t.id()),
                    new Amuleto(t, new Item.Properties().stacksTo(1).fireResistant())));
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> ITEMS.forEach(e::accept));
    }

    @Override
    public void tick(ItemStack stack, SlotReference slot, LivingEntity entidad) {
        if (entidad.level().isClientSide) return;
        if (tipo.id().equals("hielo")) entidad.setTicksFrozen(0);
        if (tipo.id().equals("veneno")) entidad.removeEffect(MobEffects.POISON);
        for (Poder p : tipo.poderes()) {
            MobEffectInstance actual = entidad.getEffect(p.efecto());
            if (actual == null || actual.getDuration() < 220) {
                entidad.addEffect(new MobEffectInstance(p.efecto(), 320, p.nivel(), true, false, true));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext contexto, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
