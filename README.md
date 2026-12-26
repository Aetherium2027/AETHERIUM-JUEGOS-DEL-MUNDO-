# AETHERIUM — Juegos del Mundo

Repositorio oficial de los minijuegos de AETHERIUM.

## Tecnología
- Minecraft Paper 1.21.4
- Java 21
- Gradle 8.10.2
- API Paper, sin dependencias de pago

## Primer juego: Asterion — Laberinto del Minotauro

La fase actual implementa:
- Generación lógica DFS determinista, validación de conectividad y semilla reproducible.
- Registro y validación de arenas.
- Construcción incremental de suelo, muros, accesos norte/sur y santuario central.
- Altar, obelisco y cuatro monolitos decorativos.
- Protección de bloques existentes: solo se construye en aire.
- División del trabajo por chunks, sin forzar su carga.
- Diario persistente con checkpoints y reanudación manual tras interrupciones.

**Estado:** desarrollo técnico temprano. La construcción física compila en CI, pero todavía no se ha probado en un servidor Paper real. No se considera una versión lista para producción ni para abrir partidas públicas. No incluye todavía IA del Minotauro, atajos dinámicos, escondites, temporizadores de partida ni recompensas conectadas a una economía real.

## Compilar

Requiere JDK 21 y Gradle 8.10.2 o compatible.

```bash
gradle clean build
```

El JAR se genera en `build/libs/`.

## Comandos

- `/juegos ayuda`
- `/asterion ayuda`
- `/asterion reglas`
- `/asterion estado`
- `/asterion arena crear <id>`
- `/asterion arena pos1 <id>` y `/asterion arena pos2 <id>`
- `/asterion arena validar <id>`
- `/asterion arena plan <id> [semilla]`
- `/asterion arena construir <id> CONFIRMAR <semilla>`
- `/asterion arena reanudar <id>`

La construcción debe realizarse primero en un mundo de pruebas con copia de seguridad. Consulta [la guía de construcción y recuperación](docs/CONSTRUCCION_FISICA.md) antes de ejecutarla.

## Documentación

- [Diseño de Asterion](docs/ASTERION_DISENO.md)
- [Arquitectura técnica](docs/ARQUITECTURA.md)
- [Reglas y seguridad](docs/REGLAS_Y_SEGURIDAD.md)
- [Construcción física y recuperación](docs/CONSTRUCCION_FISICA.md)
- [Plan de desarrollo](docs/ROADMAP.md)

## Principios

1. No modificar mundos sin validación, confirmación y una zona objetivo explícita.
2. No teletransportar jugadores a una partida sin registrar primero su sesión.
3. Toda salida de partida debe poder recuperarse tras desconexión, muerte o reinicio.
4. Las recompensas deben ser idempotentes y desacopladas de la economía concreta.
5. La generación debe ejecutarse por lotes y validar conectividad antes de colocar bloques.
6. Ningún minijuego incompleto debe anunciarse como disponible.
