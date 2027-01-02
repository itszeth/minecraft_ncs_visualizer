# Visualizador de música

Mod para Minecraft Java 1.21.11 (Fabric). Añade el bloque **Proyector de música**,
que dibuja una esfera de puntos que se mueve con lo que suena en tu PC (por ejemplo, Spotify).

## Requisitos
- Minecraft 1.21.11, Fabric Loader 0.18.1 o superior y Fabric API
- Java 21

## Uso
- El bloque está en el inventario creativo, pestaña de Redstone. También se puede fabricar.
- Clic derecho: menú de tamaño, altura, brillo, reacción, giro, puntos y una pantalla de color (selector, RGB, código hex, degradado y arcoíris).
- Los proyectores visibles comparten un límite de puntos para cuidar el rendimiento.

## Audio
- Windows: se capta la salida de audio predeterminada.
- Linux/macOS: elige como entrada predeterminada el "monitor" o BlackHole.
- Reacciona a todo lo que suena, también al juego. El audio no se graba ni se envía.

## Compilar
```
./gradlew build        # en Windows: gradlew.bat build
```
El `.jar` queda en `build/libs/` (usa el que no termina en `-sources`).
Con GitHub Actions, descárgalo del artefacto `mod` de una ejecución correcta.
