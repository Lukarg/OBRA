# Plan: editor tipo Axiom con IA para 1.12.2

Estado de la rama experimental en [Estudio](ESTUDIO.md). El resto de este documento conserva la planificación original.

Un editor dentro del juego donde se construye a mano con herramientas y se le pide a la IA que haga o cambie una parte. Las dos cosas trabajan sobre la misma obra, con la misma vista previa y el mismo deshacer.

## Límite legal

| Mod | Versión | Licencia | Código público |
|---|---|---|---|
| [Axiom](https://modrinth.com/mod/axiom) | 1.20 en adelante | All Rights Reserved | No |
| [Kryxiom](https://modrinth.com/mod/kryxiom) | 1.12.2 Forge | All Rights Reserved | No |
| [Forma](https://www.curseforge.com/minecraft/mc-mods/froma), de Kristihack | 1.12.2 Forge | All Rights Reserved | No lo declara |

OBRA es MIT y público. **No se descompila ni se copia código, texturas ni textos de esos mods.** Las funciones de abajo salen de sus páginas públicas y se programan de cero. Una idea como "mover con flechas" se puede usar. Su código no. Para mirar código de verdad: WorldEdit (LGPL 3), respetando su licencia.

## Qué ofrecen y qué tenemos

| Herramienta | Forma | Kryxiom | OBRA hoy | Dónde engancha |
|---|---|---|---|---|
| Vista previa antes de aplicar | sí | sí | **sí** | `Engine.plan`, holograma |
| Deshacer y rehacer | 50 pasos | sí | **sí**, 100 pasos en disco | `Engine.undo`, `Brush.Replay` |
| Pedir con palabras | no figura | no figura | **sí** | `pedir.py` |
| Mover, girar, espejar, repetir | sí | sí | **sí**, también lo que ya estaba construido | `Editor.java` |
| Mover con flechas | sí | sí | **sí**, con la rueda | `Hold.java`, `Ghost.java` |
| Selección por caja | sí | sí | A y B | `Selection.java`, `Wand.java` |
| Selección mágica (bloques iguales vecinos) | sí | sí | **sí** | `Editor.flood` |
| Reemplazar, borrar | sí | sí | **sí** | `Editor.swap` |
| Formas (esfera, cilindro, cubo) | sí | sí | **sí**, seis | `Editor.filled` |
| Líneas y muros entre puntos | sí | sí | **sí** | `Editor.line` |
| Copiar y pegar a mano, cuentagotas | sí | sí | **sí** | `Hold.stamp`, `Client.held` |
| Lápiz, goma, reemplazar, derretir | sí | sí | **sí** | `Brush.ball` |
| Pinceles de terreno (elevar, suavizar, aplanar) | sí | no figura | **sí** | `Brush.java` |
| Bosques | esparcir | sí | **sí**, a mano y con la orden `arbol` | `Brush.trees`, `paisaje.py` |
| Cámara libre | sí | noclip | **sí**, tecla G | `Camera.java` |
| Cajas que se vuelven edificios | sin comprobar | sin comprobar | **sí**, sin IA | `cajas.py` |
| Guardar y cargar `.schematic` | sí | sí | **sí**, y lee `.litematic` | `Schematic.java` |
| Colocar en el aire y reemplazar al clic | sin comprobar | sí | **sí**, Lápiz y Reemplazar con radio 1 | `Brush.ball` |
| Espejo en vivo | sin comprobar | sí, como «Mirror & Array» | **sí**, en todos los pinceles | `Hold.places`, `Brush.paint` |
| Comandos por zona, estilo WorldEdit | sin comprobar | sin comprobar | **sí**, `//set` y [más de cuarenta](COMANDOS.md) | `Region.java` |
| Texto con bloques | sin comprobar | no figura | **sí**, letras propias de 5×7 | `Editor.text` |

## Lo que OBRA suma

- **Seleccionar y pedir**: "hacé este techo más alto", "repetí esta ventana en toda la pared", "convertí esta casa en taberna".
- **La IA devuelve piezas con nombre**, así lo generado se sigue editando a mano.
- **Todo pasa por la misma validación**: zona, permisos, cofres protegidos, comparar antes de escribir.

## Orden de trabajo

Cada paso se puede usar solo y se sube cuando pasa `verificar.sh`.

1. ~~Editar piezas sin IA.~~ Hecho en 2.3.0.
2. ~~Formas y reemplazo.~~ Hecho en 2.3.0.
3. ~~Selección mágica.~~ Hecho en 2.3.0. "Pedir cambio" manda a la IA sólo la pieza elegida.
4. ~~Flechas 3D con la rueda.~~ Hecho en 2.3.0. Arrastrar con el mouse queda para la cámara libre.
5. ~~Guardar y cargar `.schematic`.~~ Hecho en 2.3.0. Falta redstone y bloques con datos.
6. ~~Pinceles de terreno.~~ Hecho en 2.3.0.
7. ~~Cámara libre.~~ Hecho en 2.3.0.
8. ~~Copiar y pegar a mano, líneas, muros, bosque, reemplazar, derretir y cuentagotas.~~ Hecho en 2.4.0. Un camino se hace con Pintar.
9. ~~Colocar en el aire, espejo en vivo y texto.~~ Hecho en 2.6.0.
10. ~~Comandos `//`.~~ Hecho en 2.9.0.
11. **Archivos completos.** Puertas hechas en 2.7.0. Falta redstone y cofres vacíos en `.schematic` y `.litematic`.

## Reglas para cada herramienta

- El servidor valida, nunca el cliente.
- Se deshace. Si no se puede deshacer, no entra.
- Funciona sin IA y sin conexión.
- Trae su prueba en `pruebas/python/` o `pruebas/forge/`.
