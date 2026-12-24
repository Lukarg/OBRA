# OBRA · guía para agentes

Mod cliente y servidor para **Minecraft Java 1.12.2 / Forge 14.23.5.2859 / Java 8**. El jugador pide una construcción en castellano desde el panel (tecla **O**), un modelo la diseña, se ve un holograma y recién al confirmar se escribe en el mundo.

Este archivo lo leen Codex (`AGENTS.md`) y Claude Code (`CLAUDE.md` lo importa). Editá sólo este. Lo pendiente está en [TASK.md](TASK.md): leelo al empezar y actualizalo al terminar.

## Cómo viaja un pedido

```
Panel/Client (Java, cliente) → pedir.py (Python, PC del jugador) → codex o claude (CLI)
        ↓ canal Forge "obra20"
Obra.java (servidor) → valida, guarda la revisión → holograma → Confirmar → escribe por ticks
```

El modelo **nunca** escribe en el mundo ni ejecuta código. Devuelve datos que se validan en Python y otra vez en Java.

| Parte | Archivos |
|---|---|
| Entrada del mod, permisos, ticks | `obra/Obra.java` |
| Interfaz | `obra/Client.java`, `Panel.java`, `Workshop.java` (lógica del cliente sin gráficos) |
| Red | `obra/Wire.java` |
| Casas y conjuntos (hasta 131.072 bloques) | `obra/Engine.java`, `arquitectura.py`, `etapas.py`, `proyecto.py`, `texturas.py`, `materiales.py` |
| Murallas de perímetro (hasta 5 millones) | `obra/Wall*.java`, `direccion.py`, `criterios/` |
| Vaciar perímetros (**irreversible**) | `obra/Sweep.java`, `WorldDig.java`, `Excavation.java`, `DigSpec.java` |
| Proveedores de IA | `pedir.py` y `direccion.py` (Codex), `claude.py` (Claude), `cupo.py` (cuenta), `consumo.py` (uso) |
| Pruebas | `*Test.java`, `*Lab.java`, `test_*.py`, `*-test.sh`, `qa/forge/` |

Más detalle: [README](README.md), [diseño](docs/DISENO.md), [pruebas](docs/PRUEBAS.md), [investigación](docs/investigacion). `HISTORICO-0.12.1.md` describe la versión anterior.

## Compilar y probar

Hacen falta Linux, un JDK entre 17 y 21 en el `PATH`, Python 3 con Pillow, `unzip`, `xz` y una instancia de Prism 1.12.2 con ese Forge ya abierta una vez (de ahí salen las bibliotecas).

```bash
bash build.sh        # genera Obra.jar
bash verificar.sh    # todas las pruebas, unos 4 minutos, sin consultas reales a la IA
python3 test_claude.py   # una sola prueba de Python
```

- `OBRA_JAVA8=/ruta/bin/java` si Prism no tiene Azul 8.
- `PRISM=/ruta` si Prism no está en `~/.local/share/PrismLauncher`.
- `OBRA_FORGE=/ruta/al/servidor` para las cuatro pruebas de Forge. Sin eso se omiten y lo avisa: no digas que pasaron.

No digas "listo" sin `verificar.sh` en verde. Las pruebas no abren el juego: si algo sólo se ve jugando, decilo.

## Codex y Claude dentro del juego

El **modelo elegido** en el panel decide el proveedor. `opus`, `sonnet`, `haiku`, `fable` o `claude-*` usan `~/.local/bin/claude`. Los demás usan `~/.local/bin/codex`. En automático usa Codex, o Claude si Codex no está instalado.

Si tocás el pedido, el esquema o la foto, mantené los dos caminos funcionando. Pruebas: `test_direccion.py` y `test_pedir.py` (Codex), `test_claude.py` (Claude).

## Reglas

- Java 8 en `obra/` (`--release 8`). Se compila contra nombres SRG (`func_…`, `field_…`), no hay Gradle ni MCP.
- El mundo se lee y escribe **sólo en el hilo del servidor**, por tandas dentro del tick. Los hilos aparte trabajan con copias.
- No aflojes validaciones: jugador autorizado, creativo, zona, dimensión, bloques protegidos (cofres, redstone, bedrock) y comparación antes de escribir.
- Todo lo del Taller y las murallas tiene que poder deshacerse. Vaciar es la única excepción.
- Las IA se usan con la suscripción. `consumo.py` saca las claves de API del entorno a propósito.
- Los registros guardan sólo números: nunca pedidos, fotos, nombres ni rutas.
- Un módulo Python nuevo del puente se agrega en `instalar-puente.sh` y en `iniciar-obra.py`.
- La versión está en `obra/Obra.java` e `iniciar-obra.py`. Cliente y servidor necesitan el mismo JAR.
- Textos del juego en castellano rioplatense y cortos: el panel es chico.
- **El repo es público.** No subas `server/`, mundos, `obra.properties`, UUID, capturas privadas, JAR de Minecraft o Forge ni credenciales.

## Trabajo compartido

Lukarg usa Codex y themortamc usa Claude Code. Antes de empezar hacé `git pull`. Commits chicos en castellano, que digan qué cambia.
