# Plan: editor tipo Axiom con IA para 1.12.2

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
| Deshacer | 50 pasos | sí | **sí**, guardado en disco | `Engine.undo` |
| Pedir con palabras | no figura | no figura | **sí** | `pedir.py` |
| Mover, girar, espejar, repetir | sí | sí | **sólo piezas de la obra**, como órdenes | `arquitectura.edit` |
| Mover con flechas | sí | sí | no | nuevo, sobre `edit` |
| Selección por caja | sí | sí | A y B | `Selection.java`, `Wand.java` |
| Selección mágica (bloques iguales vecinos) | sí | sí | no | servidor, sobre la captura |
| Rellenar, reemplazar, borrar | sí | sí | reemplazar por paleta | `arquitectura.py` |
| Formas (esfera, cilindro, cubo) | sí | sí | cubo, torre, arco | `arquitectura.py` |
| Lápiz, camino | sí | sí | orden `line` | `arquitectura.py` |
| Pinceles de terreno (elevar, suavizar, aplanar) | sí | no figura | no | nuevo |
| Bosques | esparcir | sí | orden `arbol` | `paisaje.py` |
| Cámara libre con paneles | sí | noclip | no | cliente, nuevo |
| Guardar y cargar `.schematic` | sí | sí | no | nuevo |
| Alcance largo, colocar en el aire, reemplazar al clic | no figura | sí | no | servidor, con permiso |

## Lo que OBRA suma

- **Seleccionar y pedir**: "hacé este techo más alto", "repetí esta ventana en toda la pared", "convertí esta casa en taberna".
- **La IA devuelve piezas con nombre**, así lo generado se sigue editando a mano.
- **Todo pasa por la misma validación**: zona, permisos, cofres protegidos, comparar antes de escribir.

## Orden de trabajo

Cada paso se puede usar solo y se sube cuando pasa `verificar.sh`.

1. **Editar piezas sin IA.** Botones en Piezas: mover en los tres ejes, girar, espejar, duplicar, borrar. Las órdenes ya existen. Cero tokens y respuesta inmediata.
2. **Formas y reemplazo.** Esfera, cilindro, cúpula y "cambiar este material por este otro" en la obra.
3. **Selección mágica** y pedir a la IA sólo sobre lo seleccionado.
4. **Flechas 3D** sobre el holograma, con la rueda o arrastrando.
5. **Guardar y cargar `.schematic`.** El formato es público.
6. **Pinceles de terreno.** Requiere decidir qué bloques naturales se pueden tocar. Hoy se protegen a propósito.
7. **Cámara libre y paneles.** Va último: es lo más grande y lo que menos se puede probar sin abrir el juego.

## Reglas para cada herramienta

- El servidor valida, nunca el cliente.
- Se deshace. Si no se puede deshacer, no entra.
- Funciona sin IA y sin conexión.
- Trae su prueba en `pruebas/python/` o `pruebas/forge/`.
