# Arquitectura técnica

## Objetivo
Mantener el núcleo de minijuegos separado de las reglas específicas de cada modo. Asterion es el primer módulo de juego, no el límite de la plataforma.

## Capas
- `bootstrap`: ciclo de vida del plugin, registro de comandos y servicios.
- `command`: entrada de jugador y administración.
- `arena`: definición, validación y persistencia de arenas (siguiente etapa).
- `asterion.maze`: generación lógica y validación pura, sin dependencias Bukkit.
- `asterion.match`: estados y ciclo de partida.
- `asterion.ai`: futura IA del Minotauro.
- `session`: captura, persistencia y restauración de jugadores (prioridad antes de abrir partidas).
- `reward`: adaptador económico desacoplado.

## Reglas de diseño
1. La lógica pura no debe depender de Bukkit cuando no sea necesario.
2. Las tareas que modifican el mundo se ejecutan en el hilo principal y por lotes.
3. Los cálculos pesados se pueden preparar fuera del hilo principal si operan sobre datos inmutables.
4. Las operaciones sobre inventario, entidades, chunks y bloques deben respetar el modelo de concurrencia de Paper.
5. Los servicios deben ser inyectables y testeables.
6. Toda operación de partida debe tener un identificador persistente.

## Persistencia y recuperación
Antes de permitir el primer `join` real, se implementará almacenamiento duradero de snapshots: inventario, armadura, mano secundaria, modo de juego, ubicación, salud, hambre, experiencia, efectos y estado de vuelo. El snapshot se escribirá y verificará antes del teletransporte. La restauración será idempotente y cubrirá muerte, salida, desconexión, cierre normal y recuperación tras reinicio.

## Pruebas
- Semillas deterministas y dimensiones inválidas.
- Conectividad del laberinto.
- Transiciones válidas de estado.
- No duplicación de recompensas.
- Restauración repetida de snapshots.
- Recuperación después de reinicio.
- Generación cancelada sin dejar una arena parcial activa.
