# Construcción física de Asterion

La primera fase de construcción crea únicamente los muros verticales del laberinto. El suelo, la decoración, el santuario y las estructuras de los cuatro sectores se implementarán en fases separadas.

## Preparación

1. Crea el registro: `/asterion arena crear asterion`.
2. Marca las esquinas opuestas con `/asterion arena pos1 asterion` y `/asterion arena pos2 asterion`.
3. La base debe medir exactamente 500x500 bloques con la configuración predeterminada. La altura seleccionada debe incluir el suelo y al menos 30 bloques por encima.
4. Ejecuta `/asterion arena validar asterion` y `/asterion arena plan asterion`.
5. Revisa el terreno y los chunks. Para iniciar, ejecuta `/asterion arena construir asterion CONFIRMAR` desde dentro del mismo mundo.

## Protecciones actuales

- El constructor trabaja en lotes por tick, con límite configurable.
- Solo coloca el material configurado en bloques de aire; nunca reemplaza bloques existentes.
- No fuerza la carga de chunks. Si el siguiente bloque cae en un chunk descargado, la construcción queda pausada hasta que se cargue.
- Los límites X/Z se derivan de la selección y el plan no sale de la huella de 500x500.
- El generador valida la conectividad antes de construir.
- Al apagar o deshabilitar el plugin, la tarea se cancela.

## Limitaciones conocidas de esta fase

- Si el servidor se apaga o el plugin se deshabilita durante la construcción, los muros ya colocados permanecen. Revisa la arena antes de volver a ejecutar el comando; no existe todavía un diario persistente de rollback/reanudación.
- Los bloques no aire se omiten y se cuentan como protegidos. La construcción puede quedar visualmente incompleta si hay estructuras dentro del volumen.
- Todavía no se construyen suelo, techo, salida, santuario, atajos, escondites ni decoraciones.
- No hay partidas públicas ni IA del Minotauro en esta versión.
