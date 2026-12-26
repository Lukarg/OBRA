# Memoria de OBRA

Decisiones y datos que no se ven en el código. La leen las personas y los agentes (Codex y Claude Code). Una línea por dato, con el porqué. Lo pendiente va en [TASK.md](TASK.md). **El repo es público: nada personal acá.**

## Estudio 3.2.0

- **Vaciar escribe las secciones del chunk directo.** `setBlockState` recalcula la luz en cada bloque y era casi todo el tiempo. La luz se hace una sola vez al final, sólo en paredes y piso.
- **`checkLightFor` del juego llega a 17 bloques.** Alcanza para un bloque y no para un corte entero: quedaban zonas oscuras. Por eso existe `Glow`.
- **El chunk se manda en dos mitades.** Un paquete con las 16 secciones hace que el cliente descargue el chunk y olvide a quien está parado ahí.
- **Mirar un chunk con `getLoadedChunk` lo saca de la lista de descarga.** Hay que volver a pedirla al terminar.
- **Rápida usa el puente, el resto las herramientas.** Con el mismo pedido y Opus, una vez cada uno: 51 s por el puente y 236 s por el agente, que dibujó mejor y sin bloques sueltos.

## Estudio 3.1.0-dev

- En el perímetro se usa un único campo de pedido. La selección indica qué zona leer y la intención distingue pared, nivelación, piso y piezas. El máximo de cuatro bloques aplica al relieve del muro.
- Las selecciones nuevas empiezan en Todo. Las excepciones del texto duran un pedido. Los bloqueos técnicos de Forge, el diario y las comprobaciones del mundo siguen vigentes.
- El piso se mide por la altura de contacto más frecuente. Los objetos usan el centro de la máscara, desplazado a la columna interior más cercana si hay un hueco excluido. La vista y la colocación se calculan con la misma máscara.
- En el historial se reservan 30000 para piso y nivelación interior y 30001 en adelante para piezas. Los recortes tapados por un muro se guardan por intervalos para que las agujas de piedra no vuelvan al retirar el muro.
- En un perímetro, Editor toma las piezas seleccionadas de la captura congelada. Los botones aplican el cambio y las herramientas en mano esperan el clic. Los archivos y la rueda reutilizan ese mismo camino.
- La captura del servidor vence a los 20 minutos para cubrir los 15 minutos permitidos a la CLI y el tiempo de preparación. Las escrituras siempre se comprueban contra la revisión.
- Studio contiene la pantalla, los accesos rápidos y la barra del pedido. Panel aporta los controles reutilizables. En la simulación se prueba el foco al plegar y desplegar el inspector en tres anchos.

## Estudio 3.0.1-dev

- Quitar troncos activa CHECK_DECAY en el mismo tick. La instantánea solo se actualiza antes de escribir. El pegado y la restauración toleran cambios naturales acotados y registran las marcas de hojas vecinas para deshacer.
- Los pinceles se vinculan a la revisión de la muralla. Usar solo el historial de edificios hacía que una pincelada previa consumiera el primer deshacer.
- Las pruebas de regresión se ejecutan con WallTickTest y con troncos reales en el laboratorio de Forge. No se publican archivos de usuarios.

## Estudio 3.0.0-dev

- Se eligió MCP por stdio para que el cliente use la CLI sin abrir puertos. El servidor Forge mantiene la autoridad y el historial.
- Auto se limita a un pedido y una entrega. La edición manual sigue disponible. La profundidad interior de muralla se limita a cuatro.
- Los apartados de Taller sobre Python y el panel anterior se conservan como referencia histórica. Ver [Estudio](docs/ESTUDIO.md).

## Hacia dónde va

- La meta es un **editor tipo Axiom integrado con IA para 1.12.2**. Ver [docs/EDITOR.md](docs/EDITOR.md).
- El servidor compartido entre Lukarg y themortamc quedó para después. Primero interfaz, coherencia y calidad de las construcciones.

## Cómo trabajamos

- Lukarg usa Codex, themortamc usa Claude Code. El mod tiene que andar con los dos.
- Cada cambio terminado se sube a `main` con la documentación al día.
- Los JAR van en Releases, no en el repo.

## Decisiones

- **Un solo agente por diseño.** Varios en paralelo ganaron 20 % de tiempo y gastaron 2,2 veces más.
- **La IA decide la idea, el compilador hace las cuentas.** Es lo que bajó un edificio de 35-52 s a 3 s.
- **Sonnet para el croquis.** Haiku 5.5 tardó el triple porque razona más.
- **La crítica visual está apagada por defecto.** Cuesta mucho y mejora poco.
- **Ladrillo del Nether sólo si piden infierno o Nether.** Antes salía en casi todo.
- **Camas reales, no lana.** Sólo rojas y sólo en el mundo normal.
- **Nadie salta para subir.** Las pruebas caminan sin saltar.
- **Sin pestaña Perímetro.** Las murallas se piden desde Construir.
- **Los botones aplican al instante, la IA confirma.** Lo eligió themortamc: para un cambio chico confirmar son dos clics de más.
- **Los pinceles no piden permiso de terreno.** Usarlos ya es pedirlo. Lo construido actúa como pared.
- **Tomar bloques del mundo guarda su lugar original.** Quitar todo los devuelve ahí, no los borra.
- **Tres paletas completas por estilo** (`PALETTES` en `taller.py`). Cada pedido nuevo usa la siguiente. Antes sólo cambiaba el muro y todo parecía el mismo edificio.
- **Si tocás cómo se ve un edificio, miralo con `herramientas/muestra.sh`.** Las pruebas dicen que está bien armado, no que sea lindo.
- **Las puertas son dos bloques, como las camas.** `Nature.paired` y `PAIRED` las tratan juntas. El servidor lee una puerta abierta como cerrada, si no usarla contaría como cambio externo.
- **Si detrás de la puerta hay una escalera o un tabique, queda el vano abierto.** Con la puerta angosta no se podía entrar en 4 de 240 croquis.
- **Un número por pedido elige la fachada.** `look` se guarda con el proyecto y `volumen.features` lo traduce a ventanas, muros, hastiales, alféizares, postes, buhardillas y ritmo. Al retomar o agregar un ala se conserva. Sin número sale la fachada simple.
- **Calidad Máxima también empieza por el croquis.** Después una consulta pide sólo los detalles propios de ese edificio. Con Opus y la misma herrería: 101 s antes, 77 s ahora, una medición de cada uno.
- **La IA escribe `palette techo 164`, sin meta.** El croquis lo acepta. Antes se descartaba entero y el pedido caía al camino largo sin aviso.
- **Los comandos `//` son del mod de themortamc, reescritos.** `Commands.java` traduce nombres en el cliente, `Region.java` lee la zona a memoria, calcula y escribe en el diario de los pinceles. Por eso deshacer es el mismo.
- **El cliente no conserva la lista de mods del servidor.** `Obra.greeting` la guarda en el saludo de Forge. Sin eso los comandos se iban a un servidor dedicado como texto.
- **La cámara libre vive sólo en el cliente.** El mouse sigue girando al jugador, así cada herramienta apunta igual con o sin cámara.
- **El holograma se dibuja relativo a su sección.** Con coordenadas del mundo un float pierde precisión y aparecen triángulos del bloque viejo. Prueba: `pruebas/cliente/holograma.txt`.
- **Sólo los edificios llevan cimiento.** `Builder.support` mira `houses` y los volúmenes, nunca árboles ni `box` sueltos.
- **Los archivos ajenos no son de fiar.** `Schematic.java` acota tamaño y profundidad, y el servidor vuelve a validar cada bloque.
- **Kryxiom, Forma y Axiom son cerrados.** Miramos qué hacen, no su código.

## Trampas conocidas

- Un nombre SRG equivocado compila mal o falla recién en el juego. Las pruebas de Forge lo detectan.
- El laboratorio de Forge no tiene cámara ni paquetes grandes partidos como el juego. `pruebas/cliente.sh` sí.
- Las pruebas Java dejan mundos temporales. En `/tmp` llenaron la cuota y todo falló con errores raros. Por eso `env.sh` los manda a `build/tmp`.
- El JAR de prueba del cliente va adentro de `Obra.jar`: dos JAR con el paquete `obra` hacen caer al cargador.
- El CLI de Claude no permite apagar el razonamiento con variables ni ajustes.
- La IA a veces omite la altura en `volumen` y el nombre en `ritmo`. El compilador lo tolera.
- Si una prueba con varios procesos se cuelga, mirá si la excepción se puede copiar entre procesos (`Misplaced` no se puede).
- `verificar.sh` tarda unos 4 minutos. No edites el repo mientras corre.
