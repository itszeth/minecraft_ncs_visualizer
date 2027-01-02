package com.visualizador.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.visualizador.Ajustes;
import com.visualizador.ProyectorBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3f;

/**
 * Esfera de puntos optimizada: la forma se calcula una vez y la comparten los proyectores,
 * y los proyectores visibles se reparten un presupuesto de puntos.
 */
public class ProyectorRenderer implements BlockEntityRenderer<ProyectorBlockEntity, ProyectorRenderer.Estado> {
    private static final int[][] MALLAS = {{24, 40}, {36, 60}, {56, 96}, {80, 128}};
    private static final int PRESUPUESTO = 16000;

    private record Clave(int malla, float giro, float sensibilidad) {}

    /** x, y, z (dirección) y radio de cada punto, para el fotograma de audio actual. */
    private static final Map<Clave, float[]> FORMAS = new HashMap<>();
    private static long instante;

    private static final Set<BlockPos> VISTOS = new HashSet<>();
    private static long inicioVentana;
    private static int visibles = 1;

    public static class Estado extends BlockEntityRenderState {
        Ajustes ajustes = Ajustes.INICIALES;
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(ProyectorBlockEntity be, Estado state, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, state, crumbling);
        state.ajustes = be.ajustes();
    }

    @Override
    public void submit(Estado state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Ajustes a = state.ajustes;
        float camX = (float) (camera.pos.x - state.blockPos.getX() - 0.5);
        float camY = (float) (camera.pos.y - state.blockPos.getY() - a.altura());
        float camZ = (float) (camera.pos.z - state.blockPos.getZ() - 0.5);
        float dist = (float) Math.sqrt(camX * camX + camY * camY + camZ * camZ);

        // no dibujar lo que queda fuera de la vista (margen amplio para FOV altos)
        float alcance = a.tamano() * 2f;
        if (dist > alcance) {
            Vector3f frente = camera.orientation.transform(new Vector3f(0, 0, -1));
            double coseno = -(frente.x * camX + frente.y * camY + frente.z * camZ) / dist;
            double angulo = Math.acos(Math.max(-1, Math.min(1, coseno)));
            if (angulo - Math.asin(alcance / dist) > Math.toRadians(80)) return;
        }

        long ahora = System.nanoTime();
        if (ahora - inicioVentana > 250_000_000L) {
            visibles = Math.max(1, VISTOS.size());
            VISTOS.clear();
            inicioVentana = ahora;
        }
        VISTOS.add(state.blockPos);

        int tope = a.calidad() + 1;
        if (dist > 48) tope = 0;
        else if (dist > 24) tope = Math.min(tope, 1);
        int parte = PRESUPUESTO / Math.max(visibles, VISTOS.size());
        int malla = tope;
        while (malla > 0 && puntos(malla) > parte) malla--;

        float[] forma = forma(new Clave(malla, a.giro(), a.sensibilidad()), ahora);
        boolean halo = dist < 24 && visibles <= 6;
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0));
        Vector3f up = camera.orientation.transform(new Vector3f(0, 1, 0));

        collector.submitCustomGeometry(poseStack, RenderTypes.lightning(),
                (pose, out) -> dibujar(pose, out, a, forma, halo, right, up, camX, camY, camZ));
    }

    private static int puntos(int malla) {
        return (MALLAS[malla][0] - 1) * MALLAS[malla][1];
    }

    private static float[] forma(Clave clave, long ahora) {
        long actual = ahora / 16_666_667L; // como máximo 60 actualizaciones por segundo
        if (actual != instante) {
            instante = actual;
            FORMAS.clear();
        }
        return FORMAS.computeIfAbsent(clave, ProyectorRenderer::calcular);
    }

    private static float[] calcular(Clave clave) {
        float bass = Analyzer.bass * clave.sensibilidad(), mid = Analyzer.mid * clave.sensibilidad(),
                high = Analyzer.high * clave.sensibilidad();
        float t = (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f;
        int lat = MALLAS[clave.malla()][0], lon = MALLAS[clave.malla()][1];
        float[] datos = new float[(lat - 1) * lon * 4];
        float[] cos = new float[lon], sin = new float[lon];
        for (int j = 0; j < lon; j++) {
            double phi = 2 * Math.PI * j / lon + t * 0.15 * clave.giro();
            cos[j] = (float) Math.cos(phi);
            sin[j] = (float) Math.sin(phi);
        }
        int k = 0;
        for (int i = 1; i < lat; i++) {
            double theta = Math.PI * i / lat;
            float st = (float) Math.sin(theta), y = (float) Math.cos(theta);
            float ondaY = (float) Math.sin(4 * y - 1.7 * t), rizoY = (float) Math.sin(9 * y + 6 * t);
            for (int j = 0; j < lon; j++) {
                float x = st * cos[j], z = st * sin[j];
                float wave = Mth.sin(3 * x + 2.1f * t) * ondaY * Mth.sin(3 * z + 1.3f * t);
                float ripple = rizoY * Mth.sin(8 * x - 5 * t);
                datos[k++] = x;
                datos[k++] = y;
                datos[k++] = z;
                datos[k++] = (1f + 0.18f * bass)
                        * (1f + wave * (0.04f + 0.30f * mid + 0.15f * bass) + ripple * 0.07f * high);
            }
        }
        return datos;
    }

    private static int mezclar(int c1, int c2, float f) {
        int r = (int) Mth.lerp(f, c1 >> 16 & 255, c2 >> 16 & 255);
        int g = (int) Mth.lerp(f, c1 >> 8 & 255, c2 >> 8 & 255);
        int b = (int) Mth.lerp(f, c1 & 255, c2 & 255);
        return r << 16 | g << 8 | b;
    }

    private static void dibujar(PoseStack.Pose pose, VertexConsumer out, Ajustes a, float[] forma, boolean halo,
                                Vector3f right, Vector3f up, float camX, float camY, float camZ) {
        float t = (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f;
        int[] paleta = new int[32];
        for (int n = 0; n < paleta.length; n++) {
            float f = n / 31f;
            paleta[n] = a.modo() == 2 ? Mth.hsvToRgb((f * 0.5f + t * 0.05f) % 1f, 0.8f, 1f)
                    : a.modo() == 1 ? mezclar(a.color2(), a.color1(), f) : a.color1();
        }
        float base = a.tamano();
        int total = forma.length / 4;
        // menos puntos = puntos un poco más grandes
        float grosor = base * Math.min(2.5f, (float) Math.sqrt(10112f / total));

        for (int k = 0; k < forma.length; k += 4) {
            float x = forma[k], y = forma[k + 1], z = forma[k + 2], r = base * forma[k + 3];
            float px = x * r, py = y * r, pz = z * r;
            float vx = camX - px, vy = camY - py, vz = camZ - pz;
            float facing = Math.abs(x * vx + y * vy + z * vz) / Math.max(Mth.sqrt(vx * vx + vy * vy + vz * vz), 0.001f);
            float rim = 1f - Math.min(facing, 1f);
            rim = rim * rim * rim;

            int color = paleta[Mth.clamp((int) ((y + 1f) * 15.5f), 0, 31)];
            float size = grosor * (0.006f + 0.006f * rim);
            float ox = 0.5f + px, oy = a.altura() + py, oz = 0.5f + pz;
            quad(out, pose, ox, oy, oz, size, right, up, color, (int) ((90 + 165 * rim) * a.brillo()));
            // el halo es lo más caro para la tarjeta gráfica: solo de cerca y en 1 de cada 2 puntos
            if (halo && rim > 0.45f && (k & 4) == 0) {
                quad(out, pose, ox, oy, oz, size * 4f, right, up, color, (int) (65 * rim * a.brillo()));
            }
        }
    }

    private static void quad(VertexConsumer out, PoseStack.Pose m, float x, float y, float z, float s,
                             Vector3f r, Vector3f u, int c, int alpha) {
        vertex(out, m, x + (-r.x - u.x) * s, y + (-r.y - u.y) * s, z + (-r.z - u.z) * s, c, alpha);
        vertex(out, m, x + (r.x - u.x) * s, y + (r.y - u.y) * s, z + (r.z - u.z) * s, c, alpha);
        vertex(out, m, x + (r.x + u.x) * s, y + (r.y + u.y) * s, z + (r.z + u.z) * s, c, alpha);
        vertex(out, m, x + (-r.x + u.x) * s, y + (-r.y + u.y) * s, z + (-r.z + u.z) * s, c, alpha);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose m, float x, float y, float z, int c, int alpha) {
        out.addVertex(m, x, y, z).setColor(c >> 16 & 255, c >> 8 & 255, c & 255, alpha);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
