# Tareas de OBRA

Lista corta para nosotros y para los agentes. Al empezar algo poné tu nombre. Al terminar marcá `[x]`.

## Ahora

- [ ] **Probarlo jugando.** Nunca se probó en una partida real, sólo en laboratorio. Marcar A y B, pedir una muralla, confirmar y deshacer.
- [ ] Probar los dos conectados al mismo servidor.
- [ ] Probar el panel con Codex y con Claude (O → Cuenta → Modelo).
- [ ] Anotar acá abajo lo que falle.

## Después

- [ ] **Permitir más de un jugador.** Hoy `obra.properties` acepta un solo UUID, así que no podemos construir los dos.
- [ ] **Pedir confirmación en Vaciar.** Hoy borra todo con un clic y no se puede deshacer.
- [ ] Publicar el JAR en Releases de GitHub para no tener que compilar.
- [ ] Probar el servidor en Windows 10.

## Más adelante

- [ ] Murallas en terreno plano, sin un hueco excavado.
- [ ] Repetir y mover edificios enteros ya construidos.
- [ ] Mover las pruebas a una carpeta propia y borrar lo viejo que no se use (`obra.py`, `remoto.py`, `test06.sh` a `test11.sh`).
- [ ] Pruebas automáticas en GitHub.

## Fallas encontradas

Qué hiciste, qué pasó y qué esperabas.

- `empaquetar.py` arma el ZIP pero corta en la galería fuera de la PC de Lukarg: compara las imágenes byte a byte y en otra máquina salen distintas.

## Hecho

- [x] OBRA 2.0.1: murallas curvas, Nether, revisión por paño (Lukarg)
- [x] Claude además de Codex dentro del juego (themortamc)
- [x] Repo con contexto para Codex y Claude Code (themortamc)
