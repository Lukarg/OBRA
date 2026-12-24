# Comandos `//`

Salen de [Client World Edit](https://github.com/themortamc/Client-World-Edit-1.12.2), el mod de themortamc (MIT). Acá se programaron de nuevo sobre el motor de OBRA: los aplica el servidor, un comando es un paso de deshacer y Z también lo deshace.

`//wand` da el hacha. Clic izquierdo marca el punto 1 y derecho el punto 2, sin romper ni abrir nada. **Tab** completa nombres de bloques y direcciones, y las flechas del chat traen los comandos anteriores. `//help` los lista en el juego.

| Para qué | Comandos |
|---|---|
| Selección | `//wand` `//pos1` `//pos2` (con `cursor`, el bloque de la mira) `//chunk` `//info` `//sel` |
| Cambiar la selección | `//expand 5 up` `//expand vert` `//contract` `//outset` `//inset` `//shift` |
| Zona | `//set` `//replace` `//walls` `//faces` `//hollow` `//line` `//drain` `//noiseset` |
| Terreno | `//overlay` `//naturalize` `//smooth` `//green` `//snow` `//rockify` `//fuzzify` |
| Copiar | `//copy` `//paste` (`-a` sin aire, `-o` en el lugar original) `//flip x` `//rotate 90` `//move 5 up` `//stack 3 north` |
| Formas en tus pies | `//sphere stone 5` `//vsphere` hueca, `//cyl stone 4 10` `//hcyl` hueco, `//pyramid` `//hpyramid` `//torus stone 10 3` `//cone stone 5 12` `//polygon stone 6 8 4` (`-h` hueco, `-d` punta abajo) |
| Pincel con el hacha | `//brush sphere stone 3` `//brush cyl stone 3 2` `//brush smooth 5` `//brush none` |
| Contar y deshacer | `//count` `//distr` `//undo 3` `//redo` |
| Moverse | `//up 5` `//ascend` `//descend` `//ceil` `//thru` `//jumpto` |

- **Bloques.** `stone`, `stone:3`, `35:14`, `red_wool`. Mezclas con porcentaje: `70%stone,30%cobblestone`.
- **Buscar.** En `//replace`, `//count` y `//gmask`, `wool` es lana de cualquier color y `wool:14` sólo la roja.
- **Máscara.** `//gmask stone,dirt` limita todos los comandos a esos bloques y `//gmask !stone` los excluye. `//gmask` sola la saca.
- **Direcciones.** `up down north south east west`, su inicial, o en castellano. Sin dirección usa hacia donde mirás.

## Qué no toca

Cofres, carteles y todo lo que guarda datos, lo que está fuera de la zona permitida y las piezas de la obra activa. La respuesta dice cuántos bloques quedaron afuera y por qué. La arena sin apoyo no se coloca porque se caería. Máximo por comando: 2.000.000 de bloques leídos y 500.000 cambiados.

Funcionan en servidores con OBRA. En otro servidor el texto sigue de largo y lo contesta ese servidor. No instales los dos mods juntos: Client World Edit intercepta el chat antes que OBRA.

## Qué cambió respecto del mod original

| Antes | Ahora |
|---|---|
| Los comandos no quedaban en el historial del chat | Quedan, con Tab incluido, sin depender de otro mod |
| Con el hacha, el clic 1 rompía y el 2 interactuaba | El clic se consume antes de llegar al juego |
| Con más de 100.000 bloques no se podía deshacer, y sólo avisaba el registro | Todo se deshace, también después de reiniciar |
| Una operación grande congelaba el juego | Se reparte entre ticks, muestra el avance y se puede cancelar |
| `//rotate` y `//flip` dejaban escaleras y troncos mirando para el lado viejo | Giran con la copia. En `y` también se invierten losas y trampillas |
| `//move` vaciaba cofres | Los cofres no se mueven |
| `//replace wool:14` cambiaba toda la lana | Sólo la roja. Entre escaleras conserva la dirección |
| `//smooth` rellenaba la columna entera con el bloque de arriba | Mueve sólo el suelo natural |
| `//naturalize` convertía agua, árboles y casas | Sólo suelo natural |
| `//expand` crecía para el lado contrario según el orden de los puntos | Crece hacia donde se pide |
| `//paste -o` pegaba en 0, 0, 0 | Pega donde se copió |
| `//ceil` te metía la cabeza en el techo | Deja lugar para el jugador |
| `//cone` de un bloque de alto no hacía nada | Hace el disco |
| `//gmask` no regía en `//paste` ni `//drain` | Rige en todos |

`//regen` no está: borraría lo construido sin poder deshacerlo. `//clearhistory` tampoco hace falta, OBRA guarda los últimos 100 cambios.
