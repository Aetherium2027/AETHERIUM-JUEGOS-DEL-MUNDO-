# Administración de arenas de Asterion

Esta etapa incorpora el registro persistente de límites de arena. No genera el laberinto ni cambia bloques.

## Flujo de configuración

1. Ejecutar `/asterion arena crear <id>` (ID de 2 a 32 caracteres: letras, números, guion o guion bajo).
2. Situarse en una esquina inferior/superior del volumen y ejecutar `/asterion arena pos1 <id>`.
3. Situarse en la esquina opuesta y ejecutar `/asterion arena pos2 <id>`.
4. Consultar `/asterion arena info <id>`.
5. Ejecutar `/asterion arena validar <id>`.

También están disponibles `/asterion arena lista` y `/asterion admin`.

## Validaciones actuales

- Las dos esquinas deben pertenecer al mismo mundo.
- El mundo debe existir y estar cargado al validar.
- Base mínima de 15 × 15 bloques.
- Altura mínima de 8 y máxima de 128 bloques.
- Volumen máximo de 2.000.000 bloques.
- La selección debe respetar los límites verticales del mundo.

## Persistencia y seguridad

Las definiciones se guardan en `plugins/AetheriumJuegosDelMundo/arenas.yml`. Una selección incompleta permanece incompleta después de reiniciar. Las operaciones de esta etapa solo leen ubicaciones y escriben el archivo YAML: no colocan, rompen ni reemplazan bloques.

## Próxima etapa

La generación física deberá usar un plan de bloques calculado y validado antes de ejecutarse, procesamiento por lotes en el hilo principal, límite configurable por tick, cancelación y registro de los bloques originales para restauración. No debe comenzar hasta contar con un mecanismo de rollback probado.
