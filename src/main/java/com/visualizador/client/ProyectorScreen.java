package com.visualizador.client;

import com.visualizador.Ajustes;
import com.visualizador.AjustesPayload;
import com.visualizador.ProyectorBlockEntity;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Menú del proyector. Los cambios se ven al momento y se guardan al cerrar. */
public class ProyectorScreen extends Screen {
    private static final String[] CALIDADES = {"Baja", "Media", "Alta"};
    private final ProyectorBlockEntity be;
    private float tamano, altura, brillo, sensibilidad, giro;
    private int calidad;
    int modo, color1, color2;

    public ProyectorScreen(ProyectorBlockEntity be) {
        super(Component.literal("Proyector de música"));
        this.be = be;
        cargar(be.ajustes());
    }

    private void cargar(Ajustes a) {
        tamano = a.tamano(); altura = a.altura(); brillo = a.brillo(); sensibilidad = a.sensibilidad();
        giro = a.giro(); calidad = a.calidad(); modo = a.modo(); color1 = a.color1(); color2 = a.color2();
    }

    private Ajustes actuales() {
        return new Ajustes(tamano, altura, brillo, sensibilidad, giro, calidad, modo, color1, color2);
    }

    void vistaPrevia() {
        be.aplicar(actuales());
    }

    void enviar() {
        vistaPrevia();
        if (ClientPlayNetworking.canSend(AjustesPayload.TYPE)) {
            ClientPlayNetworking.send(new AjustesPayload(be.getBlockPos(), be.ajustes()));
        }
    }

    @Override
    protected void init() {
        int izq = width / 2 - 155, der = width / 2 + 5, y = height / 2 - 60;
        deslizador(izq, y, "Tamaño", tamano, 0.5f, 5f, v -> tamano = (float) v);
        deslizador(der, y, "Altura", altura, 1f, 10f, v -> altura = (float) v);
        deslizador(izq, y + 24, "Brillo", brillo, 0.2f, 1f, v -> brillo = (float) v);
        deslizador(der, y + 24, "Reacción", sensibilidad, 0f, 2f, v -> sensibilidad = (float) v);
        addRenderableWidget(Button.builder(Component.literal("Color..."),
                b -> minecraft.setScreen(new ColorScreen(this))).bounds(izq, y + 48, 310, 20).build());
        deslizador(izq, y + 72, "Giro", giro, 0f, 3f, v -> giro = (float) v);

        addRenderableWidget(Button.builder(Component.literal("Puntos: " + CALIDADES[calidad]), b -> {
            calidad = (calidad + 1) % 3;
            b.setMessage(Component.literal("Puntos: " + CALIDADES[calidad]));
            vistaPrevia();
        }).bounds(der, y + 72, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Restablecer"), b -> {
            cargar(Ajustes.INICIALES);
            vistaPrevia();
            rebuildWidgets();
        }).bounds(width / 2 - 75, y + 100, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(width / 2 - 75, y + 128, 150, 20).build());
    }

    private void deslizador(int x, int y, String nombre, float valor, float min, float max, DoubleConsumer guardar) {
        addRenderableWidget(new AbstractSliderButton(x, y, 150, 20, Component.empty(), (valor - min) / (max - min)) {
            { updateMessage(); }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal(nombre + ": " + String.format(Locale.ROOT, "%.2f", Mth.lerp(value, min, max))));
            }

            @Override
            protected void applyValue() {
                guardar.accept(Mth.lerp(value, min, max));
                vistaPrevia();
            }
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int y = height / 2 - 60;
        g.drawCenteredString(font, title, width / 2, y - 24, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        enviar();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
