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

**Pendiente:** temporizador de 60 segundos (30 durante Ira Final), sincronización con bloques del mundo y validación de que ningún jugador quede atrapado antes de cerrar una puerta. La clase actual planifica ubicaciones; no cambia bloques en vivo.

## Escondites elevados

`MazeRuntimeFeatures.planHideouts` detecta callejones sin salida fuera del santuario central y asigna alturas de referencia alternas de 3 y 5 bloques. La salida del plan es determinista por semilla.

**Pendiente:** construir plataformas, escaleras/accesos y protecciones contra caídas; comprobar espacio libre, chunks, accesibilidad real y que no se pueda escapar por encima de los muros. Los puntos calculados no son todavía refugios físicos jugables.

## Pruebas y estado

Las pruebas unitarias cubren selección determinista, límites y preservación de ruta lógica. No sustituyen una prueba en Paper 1.21.4. No habilitar partidas públicas ni economía hasta completar sesiones persistentes, temporizadores, restauración y pruebas en un servidor de staging.
