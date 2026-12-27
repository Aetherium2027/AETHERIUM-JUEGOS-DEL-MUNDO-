# IA y funciones dinámicas — Asterion

## Minotauro (prototipo administrativo)

El controlador usa un Ravager como entidad temporal de prueba, no un vindicador renombrado. La IA:
- solo considera jugadores dentro de los límites X/Z/Y de la arena;
- adquiere objetivos por línea de visión y distancia;
- amplía el radio cuando el jugador corre, como señal de ruido;
- conserva la última posición conocida durante 200 ticks e investiga con el pathfinding nativo;
- cuando pierde el rastro, deambula hacia posiciones aleatorias solo en chunks ya cargados;
- no teletransporta entidades ni fuerza la carga de chunks;
- elimina su entidad al apagar el plugin.

Comandos administrativos:
- `/asterion minotauro invocar <arena>`
- `/asterion minotauro retirar <arena>`

Este prototipo todavía necesita una máquina de estados completa, patrulla basada en el grafo del laberinto, balance de daño/velocidad, telemetría y pruebas de rendimiento. El Ravager es una representación provisional; el modelo visual definitivo del Minotauro no está incluido.

## Atajos

`MazeRuntimeFeatures.selectShortcuts` elige hasta 16 celdas de muro interiores con pasillos transitables a ambos lados. El plano original nunca se altera: una rotación descarta la selección anterior y genera otra. Por tanto, retirar todos los atajos devuelve exactamente al laberinto base, cuya conectividad se conserva. El selector es determinista por semilla.

La rotación física ya está conectada mediante `ShortcutRotationService` y se administra con `/asterion atajos iniciar <arena> <semilla-de-construcción>`, `/asterion atajos detener <arena>` y `/asterion atajos estado <arena>`. Se abren hasta 4 de 16 candidatos; el intervalo normal es 60 segundos. El servicio solo abre muros completos del material configurado, no fuerza chunks, impide descargar chunks con puertas abiertas y aplaza el cierre si detecta jugadores o bloques ajenos en la abertura. El intervalo de Ira Final (30 segundos) queda configurado para integración con el futuro controlador de partida, pero aún no se activa automáticamente.

## Escondites elevados

`MazeRuntimeFeatures.planHideouts` detecta callejones sin salida fuera del santuario central y asigna alturas de referencia alternas de 3 y 5 bloques. La salida del plan es determinista por semilla.

Las plataformas físicas ya se añaden al plan de construcción: hasta 12 refugios en callejones sin salida, con andamios escalables y alturas alternas de 3 y 5 bloques. Se agregan después de los prismas originales para conservar los cursores de los diarios de construcción versión 3. Pendiente: validar accesibilidad, colisiones y seguridad en Paper real, y balancear el comportamiento del Minotauro cerca de ellos.

## Pruebas y estado

Las pruebas unitarias cubren selección determinista, límites y preservación de ruta lógica. La rotación física y los refugios requieren pruebas en Paper 1.21.4; aún no se consideran validados en juego. No habilitar partidas públicas ni economía hasta completar sesiones persistentes, temporizadores, restauración y pruebas en un servidor de staging.
