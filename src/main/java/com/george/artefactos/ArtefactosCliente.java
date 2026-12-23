package com.george.artefactos;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Random;

/** Pantalla de cada efecto y los movimientos al azar. */
public class ArtefactosCliente implements ClientModInitializer {
    private final EnumMap<Efecto, Integer> edad = new EnumMap<>(Efecto.class);
    private final Random azar = new Random();

    @Override
    public void onInitializeClient() {
        AmuletoRender.registrar();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((g, contador) -> dibujar(g));
    }

    private void tick(Minecraft cliente) {
        LocalPlayer j = cliente.player;
        if (j == null) {
            edad.clear();
            return;
        }
        if (cliente.isPaused()) return;
        for (Efecto e : Efecto.values()) {
            if (j.hasEffect(e.holder)) edad.merge(e, 1, Integer::sum);
            else edad.remove(e);
        }

        int v = edad.getOrDefault(Efecto.VIRIDOX, 0) - Efecto.ENTRADA;
        if (v > 0) {
            float fuerza = Math.min(1f, v / 400f);
            // La mira y el movimiento se van solos, cada vez mas
            j.turn((azar.nextFloat() - 0.5f) * (10 + 60 * fuerza), (azar.nextFloat() - 0.5f) * (6 + 30 * fuerza));
            if (v % 12 == 0 && j.onGround()) {
                Vec3 m = j.getDeltaMovement();
                double f = 0.15 + 0.25 * fuerza;
                j.setDeltaMovement(m.x + (azar.nextDouble() - 0.5) * f * 2, m.y, m.z + (azar.nextDouble() - 0.5) * f * 2);
            }
            if (azar.nextFloat() < 0.01f + 0.04f * fuerza) j.getInventory().selected = azar.nextInt(9);
        }

        // Sacudida de pantalla
        float sacudida = 0;
        if (edad.getOrDefault(Efecto.LITHORAX, 0) > 0) sacudida = 18f;
        else if (edad.getOrDefault(Efecto.THANATOSIS, 0) > Efecto.ENTRADA) sacudida = 5f;
        if (sacudida > 0) {
            j.turn((azar.nextFloat() - 0.5f) * sacudida, (azar.nextFloat() - 0.5f) * sacudida);
        }
    }

    private void dibujar(GuiGraphics g) {
        for (var entrada : edad.entrySet()) {
            Efecto e = entrada.getKey();
            int t = entrada.getValue();
            float aparece = Math.min(1f, t / (float) Efecto.ENTRADA);
            switch (e) {
                case CAUSTHROS -> llamas(g, t, aparece, 0xE0641E, 0xFFC040, t <= Efecto.ENTRADA ? 1f : 0.45f);
                case IGNIVAR -> llamas(g, t, aparece, 0xB00A05, 0xFF6A10, t <= Efecto.ENTRADA ? 1.3f : 0.75f);
                case MIASMA_HIDROLICO -> nubes(g, t, Math.min(1f, t / 160f), 0x8DAA45, 0xC9D46A);
                case NEKROSIL -> nubes(g, t, aparece, 0x54137A, 0x9B35C4);
                case VIRIDOX -> nubes(g, t, aparece, 0x1F6B36, 0x58C46A);
                case THANATOSIS -> chispas(g, t);
                case INSANIUM -> marco(g, 0xD0307E, (int) (60 + 50 * Math.sin(t * 0.2)));
                case LITHORAX -> {
                    marco(g, 0x5A3C1C, 90);
                    escombros(g, t);
                }
            }
        }
    }

    private static int color(int rgb, int alfa) {
        return (Math.max(0, Math.min(255, alfa)) << 24) | rgb;
    }

    private void llamas(GuiGraphics g, int t, float aparece, int fuera, int dentro, float tamano) {
        int ancho = g.guiWidth(), alto = g.guiHeight();
        g.fill(0, 0, ancho, alto, color(fuera, (int) (35 * aparece)));
        int paso = 6;
        for (int x = 0; x < ancho; x += paso) {
            double onda = Math.sin(x * 0.11 + t * 0.35) + Math.sin(x * 0.037 - t * 0.22);
            int h = (int) ((alto * 0.20 + onda * alto * 0.06) * aparece * tamano);
            if (h <= 2) continue;
            g.fillGradient(x, alto - h, x + paso, alto, color(fuera, 0), color(fuera, 235));
            g.fillGradient(x, alto - h / 2, x + paso, alto, color(dentro, 0), color(dentro, 220));
            g.fillGradient(x, 0, x + paso, h / 2, color(fuera, 200), color(fuera, 0));
        }
        for (int y = 0; y < alto; y += paso) {
            double onda = Math.sin(y * 0.13 + t * 0.4) + Math.sin(y * 0.05 - t * 0.27);
            int an = (int) ((ancho * 0.08 + onda * ancho * 0.025) * aparece * tamano);
            for (int k = 0; k < an; k += 3) {
                int c = color(k < an / 3 ? dentro : fuera, 210 - 200 * k / Math.max(1, an));
                g.fill(k, y, k + 3, y + paso, c);
                g.fill(ancho - k - 3, y, ancho - k, y + paso, c);
            }
        }
    }

    private void nubes(GuiGraphics g, int t, float densidad, int oscuro, int claro) {
        int ancho = g.guiWidth(), alto = g.guiHeight();
        g.fill(0, 0, ancho, alto, color(oscuro, (int) (100 * densidad)));
        Random r = new Random(42);
        int cantidad = (int) (70 * densidad);
        for (int i = 0; i < cantidad; i++) {
            int radio = 10 + r.nextInt(28);
            float velocidad = 0.3f + r.nextFloat();
            int x = (int) (r.nextInt(ancho) + Math.sin(t * 0.03 + i) * 20);
            int y = alto + radio - (int) ((t * velocidad + r.nextInt(alto + 80)) % (alto + radio * 2));
            circulo(g, x, y, radio, color(i % 3 == 0 ? claro : oscuro, (int) (55 * densidad)));
        }
    }

    private void circulo(GuiGraphics g, int cx, int cy, int radio, int c) {
        for (int y = -radio; y <= radio; y += 3) {
            int medio = (int) Math.sqrt(radio * radio - y * y);
            g.fill(cx - medio, cy + y, cx + medio, cy + y + 3, c);
        }
    }

    private void chispas(GuiGraphics g, int t) {
        int ancho = g.guiWidth(), alto = g.guiHeight();
        marco(g, 0xF2E23A, 50 + (t % 8 < 2 ? 60 : 0));
        Random r = new Random(t / 2);
        int rayos = 4 + Math.min(12, t / 40);
        for (int i = 0; i < rayos; i++) {
            boolean lateral = r.nextBoolean();
            int x = lateral ? (r.nextBoolean() ? 0 : ancho) : r.nextInt(ancho);
            int y = lateral ? r.nextInt(alto) : (r.nextBoolean() ? 0 : alto);
            for (int s = 0; s < 14; s++) {
                int nx = x + (int) Math.signum(ancho / 2 - x) * r.nextInt(9) + r.nextInt(11) - 5;
                int ny = y + (int) Math.signum(alto / 2 - y) * r.nextInt(7) + r.nextInt(11) - 5;
                linea(g, x, y, nx, ny, s < 7 ? 0xFFFFF27A : 0xFFFFFFFF);
                x = nx;
                y = ny;
            }
        }
    }

    private void linea(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        int pasos = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= pasos; i += 2) {
            int x = x0 + (x1 - x0) * i / pasos, y = y0 + (y1 - y0) * i / pasos;
            g.fill(x, y, x + 2, y + 2, c);
        }
    }

    private void marco(GuiGraphics g, int rgb, int alfa) {
        int ancho = g.guiWidth(), alto = g.guiHeight();
        for (int k = 0; k < 8; k++) {
            int d = k * 5;
            int c = color(rgb, alfa * (8 - k) / 8);
            g.fill(d, d, ancho - d, d + 5, c);
            g.fill(d, alto - d - 5, ancho - d, alto - d, c);
            g.fill(d, d + 5, d + 5, alto - d - 5, c);
            g.fill(ancho - d - 5, d + 5, ancho - d, alto - d - 5, c);
        }
    }

    private void escombros(GuiGraphics g, int t) {
        Random r = new Random(7);
        for (int i = 0; i < 40; i++) {
            int x = r.nextInt(g.guiWidth());
            int y = (int) ((r.nextInt(g.guiHeight()) + t * (3 + r.nextInt(4))) % g.guiHeight());
            int s = 2 + r.nextInt(4);
            g.fill(x, y, x + s, y + s, i % 2 == 0 ? 0xCC6B4A28 : 0xCC4A3218);
        }
    }
}
