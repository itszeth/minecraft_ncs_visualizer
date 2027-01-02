package com.visualizador;

/** Opciones de un proyector. Colores en 0xRRGGBB; modo: 0 sólido, 1 degradado, 2 arcoíris. */
public record Ajustes(float tamano, float altura, float brillo, float sensibilidad, float giro,
                      int calidad, int modo, int color1, int color2) {
    public static final Ajustes INICIALES = new Ajustes(1.6f, 3.2f, 1f, 1f, 1f, 1, 0, 0x46E6FF, 0xFF46C8);

    private static float limite(float v, float min, float max) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : min;
    }

    public Ajustes validados() {
        return new Ajustes(limite(tamano, 0.5f, 5f), limite(altura, 1f, 10f), limite(brillo, 0.2f, 1f),
                limite(sensibilidad, 0f, 2f), limite(giro, 0f, 3f), Math.max(0, Math.min(2, calidad)),
                Math.max(0, Math.min(2, modo)), color1 & 0xFFFFFF, color2 & 0xFFFFFF);
    }
}
