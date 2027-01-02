package com.visualizador.client;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Selector de color: cuadro saturación/brillo, barra de tono, RGB, hex y muestras. */
public class ColorScreen extends Screen {
    private static final String[] MODOS = {"Sólido", "Degradado", "Arcoíris"};
    private static final int[] MUESTRAS = {0x46E6FF, 0x2F7BFF, 0x8A4DFF, 0xFF46C8, 0xFF3B3B, 0xFF8A2A,
            0xFFD93B, 0x8CFF3B, 0x2EE66B, 0x20D6B5, 0xFFFFFF, 0x9AA4B8};

    private final ProyectorScreen padre;
    private int cual; // 0 = color principal, 1 = segundo color
    private float tono, saturacion, valor;
    private EditBox hex;
    private Canal[] canales;
    private boolean actualizando;

    ColorScreen(ProyectorScreen padre) {
        super(Component.literal("Color del proyector"));
        this.padre = padre;
        leerHsv(color());
    }

    private int color() {
        return cual == 0 ? padre.color1 : padre.color2;
    }

    private void leerHsv(int c) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        if (d > 0) {
            float h = max == r ? (g - b) / d : max == g ? 2 + (b - r) / d : 4 + (r - g) / d;
            tono = (h / 6f + 1f) % 1f;
        }
        saturacion = max == 0 ? 0 : d / max;
        valor = max;
    }

    private static int rgb(float h, float s, float v) {
        return Mth.hsvToRgb(Math.min(h, 0.999f), s, v) & 0xFFFFFF;
    }

    /** Aplica un color y refresca los controles. releerHsv es falso si viene del cuadro o la barra. */
    private void elegir(int c, boolean releerHsv, boolean escribirHex) {
        if (cual == 0) padre.color1 = c;
        else padre.color2 = c;
        if (releerHsv) leerHsv(c);
        actualizando = true;
        if (escribirHex) hex.setValue(String.format(Locale.ROOT, "%06X", c));
        for (Canal canal : canales) canal.leer(c);
        actualizando = false;
        padre.vistaPrevia();
    }

    @Override
    protected void init() {
        int izq = width / 2 - 155, der = width / 2 + 5, y = height / 2 - 95;

        addRenderableWidget(Button.builder(Component.literal("Modo: " + MODOS[padre.modo]), b -> {
            padre.modo = (padre.modo + 1) % 3;
            padre.vistaPrevia();
            if (padre.modo != 1) cual = 0;
            leerHsv(color());
            rebuildWidgets();
        }).bounds(izq, y + 12, 150, 20).build());

        Button elegido = Button.builder(Component.literal("Editando: color " + (cual + 1)), b -> {
            cual = 1 - cual;
            leerHsv(color());
            rebuildWidgets();
        }).bounds(der, y + 12, 150, 20).build();
        elegido.active = padre.modo == 1;
        addRenderableWidget(elegido);

        addRenderableWidget(new Cuadro(izq, y + 38, 150, 88));
        addRenderableWidget(new Barra(izq, y + 132, 150, 12));

        hex = new EditBox(font, der + 20, y + 38, 106, 18, Component.literal("Código hex"));
        hex.setMaxLength(6);
        hex.setValue(String.format(Locale.ROOT, "%06X", color()));
        hex.setResponder(texto -> {
            if (!actualizando && texto.matches("[0-9a-fA-F]{6}")) elegir(Integer.parseInt(texto, 16), true, false);
        });
        addRenderableWidget(hex);

        canales = new Canal[] {new Canal(der, y + 62, "Rojo", 16), new Canal(der, y + 84, "Verde", 8),
                new Canal(der, y + 106, "Azul", 0)};
        for (Canal canal : canales) addRenderableWidget(canal);

        for (int i = 0; i < MUESTRAS.length; i++) {
            addRenderableWidget(new Muestra(izq + i * 26, y + 152, MUESTRAS[i]));
        }

        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> onClose())
                .bounds(width / 2 - 75, y + 176, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int y = height / 2 - 95;
        g.drawCenteredString(font, title, width / 2, y, 0xFFFFFFFF);
        g.drawString(font, "#", width / 2 + 13, y + 43, 0xFFFFFFFF);
        g.fill(width / 2 + 133, y + 38, width / 2 + 155, y + 56, 0xFF000000 | color());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(padre);
    }

    @Override
    public void removed() {
        padre.enviar();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Base de los controles que se arrastran con el ratón. */
    private abstract static class Zona extends AbstractWidget {
        Zona(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty());
        }

        abstract void usar(double fx, double fy);

        private void desde(MouseButtonEvent e) {
            usar(Mth.clamp((e.x() - getX()) / width, 0, 1), Mth.clamp((e.y() - getY()) / height, 0, 1));
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            desde(event);
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            desde(event);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    private class Cuadro extends Zona {
        Cuadro(int x, int y, int w, int h) {
            super(x, y, w, h);
        }

        @Override
        void usar(double fx, double fy) {
            saturacion = (float) fx;
            valor = 1f - (float) fy;
            elegir(rgb(tono, saturacion, valor), false, true);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            for (int i = 0; i < width; i += 2) {
                g.fillGradient(getX() + i, getY(), getX() + i + 2, getY() + height,
                        0xFF000000 | rgb(tono, i / (width - 2f), 1f), 0xFF000000);
            }
            int px = getX() + (int) (saturacion * (width - 1)), py = getY() + (int) ((1 - valor) * (height - 1));
            g.fill(px - 3, py - 3, px + 4, py + 4, 0xFF000000);
            g.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | color());
        }
    }

    private class Barra extends Zona {
        Barra(int x, int y, int w, int h) {
            super(x, y, w, h);
        }

        @Override
        void usar(double fx, double fy) {
            tono = (float) Math.min(fx, 0.999);
            elegir(rgb(tono, saturacion, valor), false, true);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            for (int i = 0; i < width; i += 2) {
                g.fill(getX() + i, getY(), getX() + i + 2, getY() + height, 0xFF000000 | rgb(i / (float) width, 1f, 1f));
            }
            int px = getX() + (int) (tono * (width - 1));
            g.fill(px - 2, getY() - 2, px + 3, getY() + height + 2, 0xFF000000);
            g.fill(px - 1, getY() - 1, px + 2, getY() + height + 1, 0xFFFFFFFF);
        }
    }

    private class Muestra extends Zona {
        private final int tinte;

        Muestra(int x, int y, int tinte) {
            super(x, y, 22, 18);
            this.tinte = tinte;
        }

        @Override
        void usar(double fx, double fy) {
            elegir(tinte, true, true);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(getX(), getY(), getX() + width, getY() + height, isHovered() ? 0xFFFFFFFF : 0xFF000000);
            g.fill(getX() + 2, getY() + 2, getX() + width - 2, getY() + height - 2, 0xFF000000 | tinte);
        }
    }

    private class Canal extends AbstractSliderButton {
        private final String nombre;
        private final int desplazamiento;

        Canal(int x, int y, String nombre, int desplazamiento) {
            super(x, y, 150, 20, Component.empty(), (ColorScreen.this.color() >> desplazamiento & 255) / 255.0);
            this.nombre = nombre;
            this.desplazamiento = desplazamiento;
            updateMessage();
        }

        void leer(int c) {
            value = (c >> desplazamiento & 255) / 255.0;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(nombre + ": " + Math.round(value * 255)));
        }

        @Override
        protected void applyValue() {
            if (actualizando) return;
            int n = (int) Math.round(value * 255);
            elegir(ColorScreen.this.color() & ~(255 << desplazamiento) | n << desplazamiento, true, true);
        }
    }
}
