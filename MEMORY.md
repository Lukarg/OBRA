# Memoria de OBRA

Decisiones y datos que no se ven en el código. La leen las personas y los agentes (Codex y Claude Code). Una línea por dato, con el porqué. Lo pendiente va en [TASK.md](TASK.md). **El repo es público: nada personal acá.**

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
- **Kryxiom, Forma y Axiom son cerrados.** Miramos qué hacen, no su código.

## Trampas conocidas

- Un nombre SRG equivocado compila mal o falla recién en el juego. Las pruebas de Forge lo detectan.
- El CLI de Claude no permite apagar el razonamiento con variables ni ajustes.
- La IA a veces omite la altura en `volumen` y el nombre en `ritmo`. El compilador lo tolera.
- Si una prueba con varios procesos se cuelga, mirá si la excepción se puede copiar entre procesos (`Misplaced` no se puede).
- `verificar.sh` tarda unos 4 minutos. No edites el repo mientras corre.
