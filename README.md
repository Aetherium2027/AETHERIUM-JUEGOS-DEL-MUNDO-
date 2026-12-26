# AETHERIUM — Juegos del Mundo

Repositorio oficial de los minijuegos de AETHERIUM.

## Tecnología
- Minecraft Paper 1.21.4
- Java 21
- Gradle 8.10.2
- API Paper, sin dependencias de pago

## Primer juego: Asterion — Laberinto del Minotauro
Asterion será el primer modo desarrollado en este repositorio. Esta primera base establece el plugin, el ciclo de vida, los comandos, el generador lógico de laberintos, la configuración y la documentación de diseño.

**Estado:** foundation / desarrollo inicial. No se considera todavía una versión lista para producción ni para abrir partidas públicas.

## Compilar
Requiere JDK 21 y Gradle 8.10.2 o compatible.

```bash
gradle clean build
```

El JAR se genera en `build/libs/`.

## Comandos iniciales
- `/juegos ayuda`
- `/asterion ayuda`
- `/asterion reglas`
- `/asterion estado`

Estos comandos informativos forman parte de la base inicial. La administración de arenas y las partidas reales se incorporarán por etapas.

## Documentación
- [Diseño de Asterion](docs/ASTERION_DISENO.md)
- [Arquitectura técnica](docs/ARQUITECTURA.md)
- [Reglas y seguridad](docs/REGLAS_Y_SEGURIDAD.md)
- [Plan de desarrollo](docs/ROADMAP.md)

## Principios
1. No modificar mundos sin validación, confirmación y una zona objetivo explícita.
2. No teletransportar jugadores a una partida sin registrar primero su sesión.
3. Toda salida de partida debe poder recuperarse tras desconexión, muerte o reinicio.
4. Las recompensas deben ser idempotentes y desacopladas de la economía concreta.
5. La generación debe ejecutarse por lotes y validar conectividad antes de colocar bloques.
6. Ningún minijuego incompleto debe anunciarse como disponible.
