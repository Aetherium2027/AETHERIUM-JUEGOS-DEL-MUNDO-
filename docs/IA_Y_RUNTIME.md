# IA y funciones dinámicas — Asterion

## Minotauro (controlador de IA 0.5.0)

El controlador continúa usando un Ravager como entidad temporal de prueba; el modelo visual definitivo todavía no está incluido. Se amplió la lógica de decisión con estados explícitos:

- **Patrulla:** recorre destinos aleatorios dentro de los límites de la arena. Los destinos se actualizan por intervalo, no en cada tick.
- **Percepción:** adquiere jugadores dentro de la arena por línea de visión y distancia. Correr amplía el radio de detección como señal de ruido.
- **Persecución:** utiliza el objetivo nativo del mob y su pathfinding.
- **Investigación:** conserva la última posición conocida durante 200 ticks y camina hacia ella.
- **Rastro perdido:** al llegar a la última posición, busca en puntos cercanos y después retoma la patrulla.
- **Ira Final:** perfil de pruebas con mayor alcance visual/ruido, memoria de 300 ticks y velocidades de movimiento incrementadas.

El movimiento usa exclusivamente el pathfinder nativo. No teletransporta al Minotauro, no fuerza la carga de chunks y descarta posiciones fuera de los límites de la arena. El controlador expone setFinalRage(boolean) para que el futuro gestor de partidas active automáticamente el perfil durante los últimos cinco minutos.

Comandos administrativos:
- `/asterion minotauro invocar <arena>`
- `/asterion minotauro retirar <arena>`
- `/asterion minotauro ira <activar|desactivar>`

La activación manual de Ira Final sirve para pruebas; todavía no existe un controlador de partida que sincronice automáticamente ese perfil con el temporizador de la partida.

## Atajos

`MazeRuntimeFeatures.selectShortcuts` elige hasta 16 celdas de muro interiores con pasillos transitables a ambos lados. El plano original nunca se altera: una rotación descarta la selección anterior y genera otra. Por tanto, retirar todos los atajos devuelve exactamente al laberinto base, cuya conectividad se conserva. El selector es determinista por semilla.

La rotación física ya está conectada mediante `ShortcutRotationService` y se administra con `/asterion atajos iniciar <arena> <semilla-de-construcción>`, `/asterion atajos detener <arena>` y `/asterion atajos estado <arena>`. Se abren hasta 4 de 16 candidatos; el intervalo normal es 60 segundos. El servicio solo abre muros completos del material configurado, no fuerza chunks, impide descargar chunks con puertas abiertas y aplaza el cierre si detecta jugadores o bloques ajenos en la abertura. El intervalo de Ira Final (30 segundos) queda configurado para integración con el futuro controlador de partida, pero aún no se activa automáticamente.

## Escondites elevados

`MazeRuntimeFeatures.planHideouts` detecta callejones sin salida fuera del santuario central y asigna alturas de referencia alternas de 3 y 5 bloques. La salida del plan es determinista por semilla.

Las plataformas físicas ya se añaden al plan de construcción: hasta 12 refugios en callejones sin salida, con andamios escalables y alturas alternas de 3 y 5 bloques. Se agregan después de los prismas originales para conservar los cursores de los diarios de construcción versión 3. Pendiente: validar accesibilidad, colisiones y seguridad en Paper real, y balancear el comportamiento del Minotauro cerca de ellos.

## Pruebas y estado

La lógica de estados se ejecuta en el hilo principal de Bukkit y limita la búsqueda a un número pequeño de destinos por actualización. Las pruebas unitarias existentes cubren selección determinista, límites y preservación de ruta lógica. La IA, la rotación física y los refugios requieren pruebas en Paper 1.21.4; todavía no se consideran validados en juego. No habilitar partidas públicas ni economía hasta completar sesiones persistentes, temporizadores, restauración y pruebas en un servidor de staging.
