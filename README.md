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
- Controlador inicial del Minotauro basado en Ravager: percepción por distancia/ruido, memoria temporal, pathfinding nativo y límites de arena.
- Rotación física de atajos: hasta 16 candidatos y 4 puertas abiertas; cierre aplazado si hay jugadores o bloques ajenos.
- Hasta 12 refugios elevados de andamios escalables a alturas 3/5 integrados en el constructor por lotes.

**Estado:** desarrollo técnico temprano. La construcción física y las nuevas clases compilan correctamente en CI, pero todavía no se han probado en un servidor Paper real. El Minotauro puede invocarse para pruebas administrativas, pero su comportamiento requiere balance y pruebas en mundo real. Los atajos físicos y los refugios elevados ya están implementados en el código y deben superar pruebas en Paper real. Los atajos se activan manualmente; el intervalo de Ira Final todavía no está conectado al futuro controlador de partida. No está listo para producción ni para partidas públicas; faltan sesiones, temporizadores, protecciones, recompensas idempotentes y validación en servidor.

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
- `/asterion minotauro invocar <arena>` (solo pruebas administrativas)
- `/asterion minotauro retirar <arena>`
- `/asterion atajos iniciar <arena> <semilla-de-construcción>`
- `/asterion atajos detener <arena>`
- `/asterion atajos estado <arena>`

La construcción debe realizarse primero en un mundo de pruebas con copia de seguridad. Consulta [la guía de construcción y recuperación](docs/CONSTRUCCION_FISICA.md) antes de ejecutarla.

## Documentación

- [Diseño de Asterion](docs/ASTERION_DISENO.md)
- [Arquitectura técnica](docs/ARQUITECTURA.md)
- [Reglas y seguridad](docs/REGLAS_Y_SEGURIDAD.md)
- [Construcción física y recuperación](docs/CONSTRUCCION_FISICA.md)
- [IA del Minotauro y funciones dinámicas](docs/IA_Y_RUNTIME.md)
- [Plan de desarrollo](docs/ROADMAP.md)

## Principios

1. No modificar mundos sin validación, confirmación y una zona objetivo explícita.
2. No teletransportar jugadores a una partida sin registrar primero su sesión.
3. Toda salida de partida debe poder recuperarse tras desconexión, muerte o reinicio.
4. Las recompensas deben ser idempotentes y desacopladas de la economía concreta.
5. La generación debe ejecutarse por lotes y validar conectividad antes de colocar bloques.
6. Ningún minijuego incompleto debe anunciarse como disponible.
