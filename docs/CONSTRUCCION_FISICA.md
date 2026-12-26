# Construcción física y recuperación de Asterion

La construcción actual crea únicamente los muros verticales del laberinto. Esta fase incorpora recuperación persistente para que una interrupción no obligue a empezar desde cero.

## Preparación

1. Crea el registro: `/asterion arena crear asterion`.
2. Marca las esquinas opuestas con `/asterion arena pos1 asterion` y `/asterion arena pos2 asterion`.
3. La base debe medir exactamente 500x500 bloques con la configuración predeterminada. La altura seleccionada debe incluir el suelo y al menos 30 bloques por encima.
4. Ejecuta `/asterion arena validar asterion`.
5. Genera el plano con `/asterion arena plan asterion`. El comando muestra una semilla reproducible.
6. Inicia con `/asterion arena construir asterion CONFIRMAR <semilla>`, usando exactamente la semilla mostrada por el plano.

## Recuperación segura

- Cada arena mantiene un diario YAML en `plugins/AetheriumJuegosDelMundo/build-journals/<arena>.yml`.
- El diario registra mundo (UUID), límites de origen, semilla, parámetros del generador, material y cursor de construcción.
- Se guarda un checkpoint cada 128 bloques procesados, al pausar por chunks descargados y al deshabilitar el plugin.
- La escritura usa archivo temporal y reemplazo atómico cuando el sistema de archivos lo permite.
- Tras reiniciar, un administrador debe entrar al mundo original y ejecutar `/asterion arena reanudar <id>`.
- Antes de reanudar se comprueba que el mundo y el origen de la arena coincidan con el diario.
- Si el servidor cayó entre checkpoints, se vuelven a recorrer algunos bloques. Como el constructor solo coloca en aire, los bloques ya colocados se omiten y no se reemplazan.
- El diario se elimina únicamente al terminar correctamente la construcción.

No borres ni edites manualmente el diario. Si el archivo está dañado o la arena cambió, el plugin se niega a reanudar para evitar construir en coordenadas incorrectas. Haz copia de seguridad del mundo y de la carpeta del plugin antes de operaciones grandes.

## Protecciones actuales

- Construcción incremental por lotes, con límite configurable por tick.
- Solo se coloca material configurado en bloques de aire; nunca se reemplazan bloques existentes.
- No se fuerza la carga de chunks. Si el siguiente bloque cae en un chunk descargado, la tarea pausa y conserva el diario.
- La huella X/Z está limitada a la selección registrada.
- La conectividad del laberinto se valida antes de construir.
- Las semillas mostradas en el plano pueden pasarse al comando de construcción para generar exactamente el mismo trazado.

## Limitaciones de esta fase

- La recuperación reanuda el trabajo de muros; todavía no existe rollback automático de los bloques ya colocados.
- Los bloques no aire se omiten y se cuentan como protegidos. La construcción puede quedar visualmente incompleta si hay estructuras dentro del volumen.
- Todavía no se construyen suelo, salida, santuario, atajos, escondites ni decoraciones.
- No hay partidas públicas ni IA del Minotauro en esta versión.
