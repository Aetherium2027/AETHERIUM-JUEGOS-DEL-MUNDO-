# Reglas y seguridad

## Para participantes
- No romper ni colocar bloques del laberinto.
- No usar exploits, comandos, teleportación o interferencias externas.
- Seguir las indicaciones de preparación y las señales del entorno.
- La salida solo cuenta cuando el servidor confirma la región de escape.
- Las condiciones de desconexión y recuperación se comunicarán antes de iniciar una partida pública.

## Para administradores
- No generar una arena sobre construcciones existentes sin inspección y autorización.
- Validar mundo, coordenadas, altura y volumen antes de iniciar.
- La generación debe poder cancelarse sin marcar la arena como lista.
- No activar recompensas reales hasta conectar un proveedor idempotente.
- Registrar errores, cambios de estado y operaciones administrativas.

## Protección del servidor
- Presupuesto por tick para cambios de bloques.
- Cola limitada de trabajos de generación.
- Límites de entidades y búsquedas de IA.
- No cargar chunks indefinidamente.
- No ejecutar pathfinding extenso en el hilo principal.
- Fallar de forma segura si falta configuración o persistencia.
