# Asterion — Laberinto del Minotauro

## Concepto
Asterion es un modo de supervivencia y escape ambientado en un laberinto mitológico. Los participantes entran en una arena aislada, se preparan y luego intentan alcanzar la salida mientras una criatura inteligente los persigue.

## Diseño de arena de referencia
Las medidas proceden del diseño recuperado del prototipo anterior y se consideran valores de partida, no límites rígidos del generador:
- Área principal aproximada: 500 × 500 bloques.
- Muros: 30 bloques de alto.
- Corredores: 5 bloques de ancho.
- Patio de preparación: 100 × 100.
- Zona de salida: 50 × 50.
- Santuario central: aproximadamente 36 × 36.
- Escondites en desniveles y plataformas elevadas.
- Cuatro sectores con identidad visual mitológica.

La conversión de celdas lógicas a bloques será configurable. El generador lógico no debe asumir que cada celda equivale siempre a un bloque.

## Secuencia temporal propuesta
1. Lobby / espera.
2. Preparación: 7 minutos.
3. Cacería: 60 minutos.
4. Ira Final: últimos 5 minutos de la cacería.
5. Cacería Eterna: si nadie ha escapado al concluir el tiempo principal, continúa sin límite hasta que se cumpla una condición de cierre.

El controlador 0.6.0 programa la preparación y las fases de cacería; los cambios de atajos usan 60 segundos en cacería y 30 segundos durante Ira Final. Cada cambio deberá conservar al menos una ruta válida hacia la salida y no podrá encerrar permanentemente a un jugador.

## Estado de implementación del ciclo (0.6.0)\n- La administración inicia el ciclo indicando la arena y la semilla exacta de construcción.\n- El reloj ejecuta preparación, cacería, Ira Final y Cacería Eterna.\n- La Ira Final activa el perfil de IA y acelera los atajos.\n- El cierre todavía es administrativo: no hay cola, registro de escapes, clasificación ni persistencia de la sesión tras reiniciar.\n\n## Reglas de victoria
- Escapar significa entrar en la región de salida validada por el servidor.
- Un jugador solo puede reclamar una recompensa de escape una vez por partida.
- Los dos primeros escapes pueden recibir bonificación de posición.
- La muerte, desconexión o reinicio no deben permitir duplicar premios ni borrar el estado de recuperación.

## Minotauro
La IA final no será un vindicador renombrado. Se diseñará como controlador propio con:
- percepción limitada por distancia, línea de visión y señales de ruido;
- memoria temporal de objetivos y última posición conocida;
- búsqueda de rutas con presupuesto por tick;
- estados de patrulla, investigación, persecución, pérdida de rastro y furia;
- límites de entidades y chunks para proteger el rendimiento;
- telemetría y cooldowns configurables.

No se permitirá teletransporte arbitrario junto al jugador como sustituto del pathfinding.

## Generación segura
- Crear primero una representación lógica y su semilla.
- Validar conectividad y rutas antes de tocar el mundo.
- Comprobar mundo, límites, chunks y volumen de construcción.
- Exigir confirmación administrativa explícita para colocar la arena.
- Ejecutar la colocación por lotes configurables y cancelables.
- Guardar un manifiesto de generación para poder identificar y reparar una arena.
- No borrar ni reemplazar bloques ajenos al área autorizada.

## Recompensas
El diseño de referencia contempla 30 dracmas por escape, más bonificación para los dos primeros. No se implementa todavía una economía física ni se generan nuggets. La entrega final se hará mediante un RewardProvider idempotente, con identificador único de partida y clave de premio, para integrarse con AETHERIUM-ECONOMY-AC sin duplicaciones.
