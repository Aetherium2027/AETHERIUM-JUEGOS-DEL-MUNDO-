# Construcción física y recuperación de Asterion

El constructor genera el suelo, los muros, las entradas, el santuario central y sus elementos decorativos. La construcción es incremental y utiliza un diario persistente para permitir reanudación manual tras una interrupción.

## Preparación

1. Crea el registro: `/asterion arena crear asterion`.
2. Marca las esquinas opuestas con `/asterion arena pos1 asterion` y `/asterion arena pos2 asterion`.
3. La huella predeterminada debe medir exactamente 500x500 bloques. La esquina inferior define el nivel de referencia: el piso generado queda un bloque por encima y los muros comienzan otro bloque más arriba. Reserva altura suficiente para los 30 bloques de muro.
4. Ejecuta `/asterion arena validar asterion`.
5. Genera el plano con `/asterion arena plan asterion`. Guarda la semilla exacta que muestra.
6. Inicia con `/asterion arena construir asterion CONFIRMAR <semilla>`, usando exactamente la semilla del plano.

## Estructuras de esta fase

- Piso continuo de 500x500 bloques, colocado en aire por encima del nivel de referencia.
- Laberinto DFS determinista con muros de 30 bloques de alto.
- Acceso de entrada al norte y salida al sur, con arcos de piedra clara.
- Santuario central abierto de 36x36 bloques, integrado en el trazado lógico.
- Altar central, obelisco y cuatro monolitos decorativos en las esquinas del santuario.
- Hasta 12 refugios elevados en callejones sin salida: plataformas de andamios a 3 o 5 bloques sobre el suelo, con torre central escalable. Se agregan al final del plan para mantener compatibles los cursores de diarios de construcción existentes.
- Materiales configurables en `asterion.generation`: `floor-material`, `wall-material`, `gate-material`, `sanctuary-material` y `decoration-material`.

## Recuperación segura

- Cada arena mantiene un diario YAML en `plugins/AetheriumJuegosDelMundo/build-journals/<arena>.yml`.
- El diario versión 3 registra mundo (UUID), límites de origen, semilla, parámetros del generador, materiales y cursor de construcción. Los formatos antiguos o incompatibles se rechazan para impedir reanudaciones con un orden de bloques distinto.
- Se guarda un checkpoint cada 2048 bloques procesados, al pausar por chunks descargados y al deshabilitar el plugin.
- La escritura usa archivo temporal y reemplazo atómico cuando el sistema de archivos lo permite.
- Tras reiniciar, un administrador debe entrar al mundo original y ejecutar `/asterion arena reanudar <id>`.
- Antes de reanudar se comprueba que el mundo y el origen de la arena coincidan con el diario.
- Si el servidor cayó entre checkpoints, se vuelven a recorrer algunos bloques. Como el constructor solo coloca en aire, los bloques ya colocados se omiten y no se reemplazan.
- El diario se elimina únicamente al terminar correctamente la construcción.

No borres ni edites manualmente el diario. Si está dañado o la arena cambió, el plugin se niega a reanudar para evitar construir en coordenadas incorrectas. Haz copia de seguridad del mundo y de la carpeta del plugin antes de operaciones grandes.

## Protecciones y límites

- Construcción incremental por lotes, con límite configurable por tick.
- Solo se coloca material configurado en bloques de aire; nunca se reemplazan bloques existentes.
- Las regiones se dividen y ordenan por chunks en recorrido serpenteante para avanzar entre zonas contiguas.
- No se fuerza la carga de chunks. Si el siguiente chunk no está cargado, la tarea pausa y conserva el diario; el administrador debe acercarse a la zona activa para mantenerla cargada.
- La huella X/Z está limitada a la selección registrada.
- La conectividad se valida antes de construir.
- Los bloques no aire se omiten y se cuentan como protegidos. Si el terreno ocupa el volumen previsto para el piso o hay estructuras dentro del laberinto, pueden quedar zonas sin completar.
- La recuperación reanuda el trabajo; no realiza rollback automático de los bloques ya colocados.
- Los atajos físicos se activan por separado con `/asterion atajos iniciar <id> <semilla-de-construcción>`. El servicio selecciona hasta 16 muros candidatos y abre hasta 4 simultáneamente; rota cada 60 segundos (configurable). Antes de cerrar una puerta verifica que no haya jugadores dentro y que no existan bloques ajenos que deban sobrescribirse. Si un jugador está dentro, el cierre se aplaza. Los chunks de puertas abiertas no se descargan; nunca se fuerzan chunks nuevos. Para detener: `/asterion atajos detener <id>`; si no es seguro cerrar, el servicio espera.

Los refugios elevados se construyen automáticamente con el plano del laberinto. No son zonas invulnerables: todavía falta balancear la IA del Minotauro para que los refugios tengan una respuesta de juego coherente. La rotación de atajos y la construcción de refugios requieren pruebas reales en Paper antes de habilitar partidas públicas.
