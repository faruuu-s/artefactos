package com.george.artefactos;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.Arrays;

public class ArtefactosMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Efecto.registrar();
        Amuleto.registrar();
        material("cubo_igneo");
        material("yunque_reforzado");
        ServerTickEvents.END_SERVER_TICK.register(Efectos::tick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registros, entorno) -> dispatcher.register(
                Commands.literal("artefactos").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("efecto")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .then(Commands.argument("nombre", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(Efecto.values()).map(e -> e.id), b))
                                                .executes(c -> dar(c.getSource(),
                                                        EntityArgument.getPlayer(c, "jugador"),
                                                        StringArgumentType.getString(c, "nombre"), 30))
                                                .then(Commands.argument("segundos", IntegerArgumentType.integer(3, 3600))
                                                        .executes(c -> dar(c.getSource(),
                                                                EntityArgument.getPlayer(c, "jugador"),
                                                                StringArgumentType.getString(c, "nombre"),
                                                                IntegerArgumentType.getInteger(c, "segundos")))))))
                        .then(Commands.literal("quitar")
                                .then(Commands.argument("jugador", EntityArgument.player())
                                        .executes(c -> {
                                            ServerPlayer j = EntityArgument.getPlayer(c, "jugador");
                                            for (Efecto e : Efecto.values()) j.removeEffect(e.holder);
                                            return 1;
                                        })))));
    }

    private static int dar(CommandSourceStack origen, ServerPlayer jugador, String nombre, int segundos) {
        for (Efecto e : Efecto.values()) {
            if (!e.id.equals(nombre)) continue;
            if (e.protegido(jugador)) {
                origen.sendFailure(Component.literal("Su amuleto lo protege de este efecto."));
                return 0;
            }
            if (jugador.isCreative() || jugador.isSpectator()) {
                origen.sendFailure(Component.literal("Usa supervivencia para probar los efectos."));
                return 0;
            }
            jugador.addEffect(new MobEffectInstance(e.holder, segundos * 20, 0, false, false, true));
            return 1;
        }
        origen.sendFailure(Component.literal("No existe el efecto: " + nombre));
        return 0;
    }

    private static void material(String id) {
        Item item = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("artefactos", id),
                new Item(new Item.Properties().stacksTo(16)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(e -> e.accept(item));
    }
}
