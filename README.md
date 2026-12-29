# AETHERIUM — Juegos del Mundo

Plataforma de minijuegos para AETHERIUM. El primer modo en desarrollo es **Asterion — Laberinto del Minotauro**.

## Tecnología

- Minecraft Paper 1.21.4
- Java 21
- Gradle 8.10.2
- Paper API; sin dependencias de pago

## Asterion

Asterion es un juego de supervivencia y escape en un laberinto mitológico. Incluye generación lógica reproducible, validación de conectividad, construcción física por lotes, atajos rotativos y refugios elevados.

El prototipo del Minotauro usa pathfinding nativo y percepción limitada. En la versión 0.5.0 incorpora patrulla, persecución, investigación de la última posición conocida, búsqueda al perder el rastro y un perfil de Ira Final ajustable para pruebas. Sigue siendo un Ravager provisional; el modelo definitivo y el controlador de partidas todavía no están implementados.

## Estado del proyecto

El proyecto continúa en desarrollo y no está habilitado para partidas públicas. El controlador 0.6.0 es temporal y administrativo: todavía no incluye lobby, cola, detección de escapes, clasificación ni recuperación de partidas después de reiniciar. La construcción, la IA y los mecanismos físicos deben validarse en un servidor Paper 1.21.4 de pruebas antes de considerarlos listos para producción.

Consulta `docs/ROADMAP.md`, `docs/ASTERION_DISENO.md`, `docs/CONSTRUCCION_FISICA.md` y `docs/IA_Y_RUNTIME.md` para conocer el diseño, los comandos administrativos y las tareas pendientes.

## Compilar

Requiere JDK 21 y Gradle 8.10.2:

```bash
gradle clean build
```

El JAR se genera en `build/libs/`.
