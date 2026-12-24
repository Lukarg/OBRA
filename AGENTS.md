# OBRA · guía para agentes

Mod cliente y servidor para **Minecraft Java 1.12.2 / Forge 14.23.5.2859 / Java 8**. El jugador pide una construcción en castellano desde el panel (tecla **O**), un modelo la diseña, se ve un holograma y recién al confirmar se escribe en el mundo.

Este archivo lo leen Codex (`AGENTS.md`) y Claude Code (`CLAUDE.md` lo importa). Editá sólo este. Lo pendiente está en [TASK.md](TASK.md): leelo al empezar y actualizalo al terminar. Lo que ya se decidió y por qué está en [MEMORY.md](MEMORY.md).

## Cómo viaja un pedido

```
Panel/Client (Java, cliente) → pedir.py (Python, PC del jugador) → codex o claude (CLI)
        ↓ canal Forge "obra20"
Obra.java (servidor) → valida, guarda la revisión → holograma → Confirmar → escribe por ticks
```

El modelo **nunca** escribe en el mundo ni ejecuta código. Devuelve datos que se validan en Python y otra vez en Java.

| Carpeta | Qué hay |
|---|---|
| `mod/obra/` | El mod en Java |
| `puente/` | Python que corre en la PC del jugador y habla con la IA |
| `pruebas/` | `java/`, `python/`, `forge/` y los scripts que las corren |
| `herramientas/` | Compilación, instalación del puente, paquete y galería |
| `docs/` | Diseño, pruebas, estado, investigación |

| Parte | Archivos |
|---|---|
| Entrada del mod, permisos, ticks | `Obra.java` |
| Interfaz | `Panel.java` (pantallas), `Widgets.java` (controles), `Theme.java` (colores e iconos), `Hud.java` |
| Cliente | `Client.java` (teclas, eventos), `Workshop.java` (lógica sin gráficos), `Wire.java` (red) |
| Casas y conjuntos (hasta 131.072 bloques) | `Engine.java`, `arquitectura.py`, `etapas.py`, `proyecto.py`, `croquis.py` (camino rápido), `volumen.py` (edificios), `interior.py` (escaleras y muebles), `relieve.py`, `texturas.py`, `materiales.py` |
| Cajas a edificios | `cajas.py`: encuentra las cajas entre A y B y escribe órdenes `volumen`, sin IA |
| Edición a mano | `Editor.java` (órdenes sobre piezas), `Brush.java` (terreno y su diario), `Hold.java` (herramienta en mano), `Tools.java` (lo elegido), `Diff.java` y `Ghost.java` (holograma), `Schematic.java` (archivos), `Camera.java` (cámara libre), `Commands.java` y `Region.java` (comandos `//`) |
| Murallas de perímetro (hasta 5 millones) | `Wall*.java`, `direccion.py`, `criterios/` |
| Vaciar perímetros (**irreversible**) | `Sweep.java`, `WorldDig.java`, `Excavation.java`, `DigSpec.java` |
| Proveedores de IA | `pedir.py` y `direccion.py` (Codex), `claude.py` (Claude), `cupo.py` (cuenta), `consumo.py` (uso) |

Más detalle: [README](README.md), [diseño](docs/DISENO.md), [pruebas](docs/PRUEBAS.md), [investigación](docs/investigacion). `docs/HISTORICO-0.12.1.md` describe la versión anterior.

## Compilar y probar

Hacen falta Linux, un JDK entre 17 y 21 en el `PATH`, Python 3 con Pillow, `unzip`, `xz` y una instancia de Prism 1.12.2 con ese Forge ya abierta una vez (de ahí salen las bibliotecas).

```bash
bash build.sh        # genera Obra.jar
bash verificar.sh    # todas las pruebas, unos 4 minutos, sin consultas reales a la IA
PYTHONPATH=puente python3 pruebas/python/test_claude.py   # una de Python
bash pruebas/unidad.sh DigTest                            # una de Java
bash pruebas/panel.sh                                     # la interfaz, deja capturas en build/ui-*.png
bash herramientas/muestra.sh 1                            # ocho edificios fotografiados en el juego, sin IA
bash pruebas/cliente.sh pruebas/cliente/pinceles.txt      # Minecraft real sin pantalla, capturas en build/cliente/
```

- `OBRA_JAVA8=/ruta/bin/java` si Prism no tiene Azul 8.
- `PRISM=/ruta` si Prism no está en `~/.local/share/PrismLauncher`.
- `OBRA_FORGE=/ruta/al/servidor` para las cuatro pruebas de Forge. Sin eso se omiten y lo avisa: no digas que pasaron.

No digas "listo" sin `verificar.sh` en verde. No abren el juego: si tocaste algo que se ve en el mundo o teclas, corré también `pruebas/cliente.sh` y mirá las capturas. Ahí aparecieron fallas que ninguna otra prueba veía.

## Codex y Claude dentro del juego

El **modelo elegido** en el panel decide el proveedor. `opus`, `sonnet`, `haiku`, `fable` o `claude-*` usan `~/.local/bin/claude`. Los demás usan `~/.local/bin/codex`. En automático usa Codex, o Claude Sonnet si Codex no está instalado.

Si tocás el pedido, el esquema o la foto, mantené los dos caminos funcionando. Pruebas: `test_direccion.py` y `test_pedir.py` (Codex), `test_claude.py` (Claude).

## Reglas

- Java 8 en `mod/obra/` (`--release 8`). Se compila contra nombres SRG (`func_…`, `field_…`), no hay Gradle ni MCP.
- El mundo se lee y escribe **sólo en el hilo del servidor**, por tandas dentro del tick. Los hilos aparte trabajan con copias.
- No aflojes validaciones: jugador autorizado, creativo, zona, dimensión, bloques protegidos (cofres, redstone, bedrock) y comparación antes de escribir.
- Todo lo del Taller y las murallas tiene que poder deshacerse. Vaciar es la única excepción.
- Las IA se usan con la suscripción. `consumo.py` saca las claves de API del entorno a propósito.
- Los registros guardan sólo números: nunca pedidos, fotos, nombres ni rutas.
- Lo que esté en `puente/` se instala solo. No hay listas que mantener.
- La versión está en `mod/obra/Obra.java` e `iniciar-obra.py`. Cliente y servidor necesitan el mismo JAR.
- `INSTRUCTIONS` en `pedir.py` es fijo a propósito: el proveedor lo reutiliza de caché. Lo que cambia por pedido va en los datos.
- Lo que el compilador puede hacer solo (relieve, vetas, apoyos) no se le pide al modelo. Cada token de salida es tiempo de espera.
- En la interfaz hay una sola acción amarilla (`MAIN`) por pantalla. Rojo (`RISK`) es para lo que borra. Mirá las capturas de `panel.sh` antes de dar por buena una pantalla.
- Nadie tiene que saltar para subir. `test_volumen.py` y `test_croquis.py` caminan cada edificio con `caminar.py`, que sube medio bloque como máximo.
- No descompiles ni copies código de Axiom, Kryxiom o Forma: son *All Rights Reserved* y este repo es MIT. Ver [docs/EDITOR.md](docs/EDITOR.md).
- `Editor.transform` y `transform` de `arquitectura.py` son la misma tabla. `pruebas/editor.sh` compara todos los estados.
- Lo que se hace con un botón se aplica al instante y se deshace con un clic. La IA y Quitar todo muestran antes el holograma.
- Textos del juego en castellano rioplatense y cortos: el panel es chico.
- **El repo es público.** No subas `server/`, mundos, `obra.properties`, UUID, capturas privadas, JAR de Minecraft o Forge ni credenciales.

## Trabajo compartido

Lukarg usa Codex y themortamc usa Claude Code. Antes de empezar hacé `git pull`. Commits chicos en castellano, que digan qué cambia.

**Cada cambio terminado se sube con la documentación al día**: código, pruebas, `TASK.md`, `MEMORY.md` si hubo una decisión, y `docs/`. El otro tiene que poder seguir sin preguntar.
