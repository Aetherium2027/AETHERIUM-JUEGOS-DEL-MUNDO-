# Hoja de ruta

## Etapa 0 — Base del proyecto
- [x] Proyecto Gradle y Paper 1.21.4 / Java 21.
- [x] Registro inicial de comandos.
- [x] Configuración global.
- [x] Generador lógico DFS determinista.
- [x] Validador BFS de conectividad.
- [x] Estados base de partida.
- [x] Contrato desacoplado de recompensas.
- [x] Documentación de diseño, arquitectura y seguridad.

## Etapa 1 — Núcleo de arenas
- [x] Modelo de arena y almacenamiento YAML.
- [x] Comandos administrativos de selección y validación.
- [x] Previsualización y confirmación de volumen.
- [x] Planificador de generación por lotes y cancelación.
- [x] Registro de semilla y diario persistente de construcción.

## Etapa 2 — Sesiones seguras
- [ ] Snapshot persistente completo.
- [ ] Restauración idempotente.
- [ ] Recuperación tras muerte, desconexión y reinicio.
- [ ] Protección de inventario y regiones.

## Etapa 3 — Partidas Asterion
- [ ] Lobby y cola de participantes.
- [ ] Detección de escapes, eliminación y cierre automático por condiciones de victoria.
- [ ] Persistir estado de partida y recuperar tras reinicio (0.6.0 todavía es temporal).
- [x] Reloj administrativo de preparación (7 minutos por defecto).
- [x] Temporizador de cacería con transición automática a Ira Final (últimos 5 minutos por defecto).
- [x] Transición automática a Cacería Eterna cuando termina el tiempo y sigue habilitada.
- [ ] Salida, clasificación y cierre.

## Etapa 4 — Minotauro
- [x] Controlador inicial con adquisición de objetivos, memoria temporal e investigación.
- [x] Percepción limitada por distancia y señales de sprint/ruido.
- [x] Pathfinding nativo sin teletransporte y sin cargar chunks.
- [ ] Máquina de estados avanzada, patrulla inteligente y balance.
- [ ] Pruebas de rendimiento y comportamiento en servidor real.

## Etapa 5 — Mundo dinámico y economía
- [x] Selección lógica determinista de hasta 16 atajos con ruta de salida preservada.
- [x] Detección lógica de callejones sin salida para refugios a alturas 3 y 5.
- [x] Rotación física manual de puertas cada 60 segundos, con cierre seguro y control de chunks.
- [x] Construcción por lotes de plataformas de andamios escalables en alturas 3/5.
- [x] Conectar el intervalo de 30 segundos al estado Ira Final.
- [ ] Validar accesibilidad, colisiones y comportamiento en servidor Paper real.
- [ ] Pistas y eventos.
- [ ] API de estadísticas.
- [ ] Integración de recompensas con AETHERIUM-ECONOMY-AC.

## Etapa 6 — Calidad y publicación
- [ ] Pruebas automatizadas.
- [ ] GitHub Actions de compilación.
- [ ] Prueba en servidor Paper limpio.
- [ ] Artefacto versionado y notas de versión.
