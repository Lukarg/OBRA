# OBRA Estudio · 3.2.0

Editor de construcción con agente local para Minecraft Java 1.12.2, Forge 14.23.5.2859 y Java 8. Para probarla usá una copia del mundo.

**Novedad en 3.2.0** · Vaciar trabaja por chunks enteros con todos los núcleos, y murallas, obras, comandos y deshacer usan el tiempo libre de cada tick. Calidad, Detalle, Desniveles, Al editar, Revisar y Estilo vuelven a llegar a la IA. **Retomar** sigue desde lo que ya estaba dibujado.

**Desde 3.1.0** · Podés diseñar el piso, las paredes y las construcciones del interior desde el mismo campo. El editor reúne selección, terreno, paleta, archivos, cuenta y ajustes en el panel derecho. Actualizá cliente y servidor juntos.

## Cliente en CachyOS

1. Abrí una vez en Prism una instancia con esas versiones. Cerrá el juego. Si compilás desde el repositorio, ejecutá `bash build.sh` con un JDK 17 a 21 y las dependencias de [AGENTS.md](AGENTS.md).
2. Con Bash y jq, ejecutá `bash instalar-cliente.sh "1.12.2 Forge"` desde la carpeta que contiene Obra.jar. Reemplazá el argumento por el nombre del directorio de tu instancia base. La variable PRISM permite cambiar la raíz de Prism. El script crea o actualiza **OBRA Estudio**, sin copiar mundos ni mods de la base.
3. Verificá Java 8 en Prism. Para la IA usá la CLI de tu cuenta en `~/.local/bin/codex` o `~/.local/bin/claude`. Autenticate con la suscripción y elegí el modelo en Cuenta. Las herramientas manuales funcionan sin cuenta. El cliente ejecuta Java y la CLI. Python 3 es optativo: si está, el instalador copia el puente, que resuelve «convertí las cajas en casas» y los edificios en calidad **Rápida**.
4. Abrí **OBRA Estudio** en Prism o usá `bash iniciar-estudio.sh --cliente`. Conectate a tu servidor desde Multijugador.

## Servidor de prueba en Windows 10 o Linux

1. Instalá Forge 14.23.5.2859 para Minecraft 1.12.2 con Java 8. Iniciá y detené el servidor de pruebas. Guardá una copia del mundo y de la configuración antes de actualizar.
2. Con Forge detenido, dejá una sola copia del mismo Obra.jar en mods. Copiá obra.properties.example como obra.properties junto a server.properties. Indicá en player los UUID permitidos, en world la ruta absoluta del mundo y en box un directorio privado para el historial. Ajustá dim y zone al volumen autorizado, en orden X mínima, Y mínima, Z mínima, X máxima, Y máxima, Z máxima. Para el Nether configurá zoneNether.
3. Usá online-mode=true, white-list=true, enable-rcon=false y creativo. Iniciá Forge en su consola visible. Agregá al usuario con `whitelist add Nombre` y usá `gamemode creative Nombre`. Conectate por la IP privada de esa PC y el puerto de Minecraft. El servidor sólo necesita el mod, sin cuenta de IA, carpetas compartidas ni puerto MCP.
4. En la instalación local existente con server/iniciar.sh, `bash iniciar-estudio.sh --comprobar` comprueba JAR y configuración. `bash iniciar-estudio.sh` abre Forge en primer plano y pide a Prism que conecte a 127.0.0.1:25566 al quedar listo. Cerrá con `stop`. El paquete no incluye un servidor ni un mundo.

## Prueba rápida

- Marcá A y B con el hacha de madera. Abrí **O**. Usá **Tab** para ocultar paneles, **Ctrl+K** para buscar y mantené **V** para elegir con la rueda. Elegí una herramienta y trabajá en primera persona. En pantallas angostas, abrí **Selección** para escribir dentro del panel o **Tab** para darle espacio al pedido.
- Probá primero `casa de prueba 1`, revisá la propuesta, confirmá y deshacé. Para una muralla marcá las esquinas opuestas del pozo o usá el perímetro excavado. Pedí «Diseñá una muralla gótica oscura con contrafuertes y un acceso monumental en el norte». Probá después «Modificá sólo los pilares del paño norte». Revisá el contorno antes de confirmar.
- Con el mismo perímetro seleccionado, escribí «Hacé un piso de ciencia ficción», «Construí un observatorio en el centro» o «Nivelá el terreno exterior». El piso se adapta a la altura medida. Para indicar otra usá, por ejemplo, «Piso de cuarzo en Y=28». Los objetos parten del centro salvo que indiques otra ubicación. Revisá, confirmá y usá **Deshacer** para revertir el último pedido.
- En **Piezas** elegí una parte de la obra para moverla, girarla o copiarla. También podés escribir «Subí el techo dos bloques» si la pieza se llama techo. **Archivos** permite guardar una pieza localmente.
- Las selecciones nuevas arrancan en **Todo**. OBRA puede reemplazar y quitar los bloques que necesita para el diseño. Podés acotar un pedido con «solo aire», «sin tocar la madera» o «conservá el agua». Los bloques con inventario, la bedrock y los mecanismos protegidos siguen excluidos. **Retirar obra** en Piezas presenta una revisión de todo el proyecto. «Retirá la muralla» deja el interior instalado.
- **Auto** es optativo. Con selección completa y pedido escrito sin foto, revisá los límites que aparecen antes de habilitarlo. Sólo autoriza ese pedido. La ladera natural puede sumar hasta 16 bloques exteriores cuando se habilita el ajuste. El límite de cuatro bloques de profundidad corresponde al relieve de la pared. El piso y las piezas pueden ocupar todo el contorno interior. Si el permiso deja de coincidir, revisá la propuesta manualmente.
- Ante un conflicto, inspeccioná la posición señalada. Se conserva la vista cuando falla la validación previa. Una operación parcial requiere recuperación. **Vaciar es irreversible** y queda fuera de Auto.

[Arquitectura, pruebas y límites de Estudio](docs/ESTUDIO.md) · [Tareas](TASK.md) · [Comandos](docs/COMANDOS.md)

---

<details>
<summary>Referencia histórica de Taller 2.10.1. La instalación y el puente de esta sección son de la versión anterior.</summary>

# OBRA 2.0 · Taller de perímetros

Versión **2.10.1** del mod cliente y servidor para Minecraft Java 1.12.2, Forge 14.23.5.2859 y Java 8. El Taller sigue en **O**. La especialidad de esta versión es proyectar una pared continua desde el mismo campo de pedido, incluso en un perímetro curvo. Los pedidos de casas y conjuntos siguen usando el compilador del Taller anterior.

[Tareas](TASK.md) · [Memoria del proyecto](MEMORY.md) · [Plan del editor](docs/EDITOR.md) · [Guía para agentes](AGENTS.md) · [Galería interactiva](docs/galeria.html) · [Pruebas](docs/PRUEBAS.md) · [Cómo se diseña y qué se envía](docs/DISENO.md) · [IA, velocidad y construcción](docs/investigacion/IA-y-construccion.md)

![Panel de construcción](docs/interfaz.png)

![Posada, catedral, casa moderna y templo, dentro del juego](docs/ejemplos/edificios.jpg)

![Ejemplo local industrial](docs/ejemplos/industrial.png)

## Construir a mano

No usa IA ni gasta cupo. Lo que se hace con botones se aplica al instante y se deshace con un clic.

- **O → Piezas → Pieza.** Elegí una parte de la obra y movela, girala, espejala, copiala o borrala. **Pegar** te da una copia en la mano, que gira con la rueda. **Rueda** te la da en la mano: la rueda la mueve hacia donde mirás, clic derecho la deja, clic izquierdo la suelta.
- **O → Piezas → Formas.** Caja, esfera, cúpula, cilindro, cono o pirámide, llena o hueca. Sigue a la mira y la rueda cambia el tamaño. **Línea** y **Muro** se trazan con dos clics y siguen desde el último punto. El muro baja hasta el suelo en terreno desparejo. **Texto** escribe un cartel con bloques, de frente a vos.
- **O → Piezas → Selección.** Convertí en pieza los bloques iguales que mirás, o todo lo que hay entre A y B, aunque lo haya construido otro. También cambia un material por otro.
- **O → Piezas → Archivos.** Coloca construcciones `.schematic` y `.litematic` de la carpeta `schematics` del juego, la misma que usa Litematica, con sus subcarpetas. Con Prism o MultiMC también lee la de tus otras instancias, sin tocarla, y guarda cualquier pieza como `.schematic`. La rueda gira y Shift con rueda sube o baja. Omite lo que OBRA no puede restaurar, como redstone, cofres y líquidos, y dice cuántos bloques quedaron afuera.
- **Cajas a casas.** Armá cajas de lana o de cualquier bloque puesto a mano, marcá A y B, elegí Terreno: Se puede cambiar y pedí `convertí las cajas en casas`. Cada caja es un volumen, las que se tocan son un edificio y una redonda es una torre. No usa IA y muestra el holograma antes de confirmar.
- **O → Terreno.** Doce pinceles: subir, bajar, suavizar, aplanar, ruido, pintar, plantar, árboles, reemplazar, lápiz, goma y derretir. Con un tronco elegido en Materiales, el bosque es de esa madera. Mantené apretado el clic derecho y arrastrá. Rueda cambia el radio y Shift con rueda la fuerza. No hace falta marcar A. Lo construido y los cofres no se tocan. **Espejo** repite cada trazo del otro lado de donde estabas al activarlo.
- **Cuentagotas.** Con una herramienta en la mano, el clic del medio toma el material que mirás.
- **Comandos `//`.** Escribí `//wand`, marcá dos puntos y usá `//set`, `//replace`, `//copy`, `//smooth`, `//sphere` y más de cuarenta. Un comando es un paso de deshacer. Lista en [docs/COMANDOS.md](docs/COMANDOS.md).
- **Cámara libre.** G despega la vista del jugador, que queda quieto. WASD, espacio y agacharse vuelan, correr acelera, y atraviesa bloques. Todas las herramientas apuntan desde la cámara. Un clic sin herramienta no rompe nada. Sólo en creativo.
- **Teclas.** Z deshace, Y rehace, V devuelve a la mano la última herramienta. Se cambian en Controles → Obra.

La propuesta de la IA también se ve ahora como holograma en el mundo, con los bloques reales. En rojo, lo que se va.

## Prueba rápida en este equipo

1. En la carpeta `OBRA 2.0` de CachyOS hacé doble clic en **Abrir OBRA 2.0.desktop** o ejecutá `./iniciar-obra.py`. Se verifican la instancia, el puente, los JAR, la lista blanca y el mundo. Se abre una consola visible y el lanzador espera a que Forge anuncie la versión del mod, el puerto local y **Done** antes de abrir Prism. Para guardar y cerrar, escribí `stop` en la consola. Si el servidor ya estaba abierto, se conserva su consola.
2. La conexión automática usa `127.0.0.1:25566` con autenticación y lista blanca. Si Prism no muestra la instancia nueva, reinicialo. El servidor de pruebas tiene un mundo plano independiente con césped en Y=63. En este mundo está habilitada toda la superficie para el jugador de pruebas y en el Nether se limita a X y Z de −256 a 256. El mundo anterior queda separado. Para arrancar por separado usá `bash server/consola.sh` y **OBRA 2.0 → Multijugador → OBRA 2.0 local**.
3. Con el jugador autorizado en creativo, pulsá **O**. Si querés usar tu cuenta de ChatGPT, revisá Cuenta e iniciá sesión en Codex en tu PC. También podés usar Claude. Instalá Claude Code, ejecutá `claude auth login` en una terminal y elegí `opus`, `sonnet` o `haiku` en Cuenta → Modelo. Para probar sin conexión al modelo hay ocho perfiles locales. La autenticación de Minecraft sí requiere conexión.
4. Si ya hay un hueco, activá `/obra hacha`, equipá el hacha de madera y marcá dos esquinas opuestas con clic izquierdo y derecho. Incluí el corte completo y una pequeña franja exterior. La altura de las marcas no limita el muro. Si ya hay obra activa, marcá A desde el panel para iniciar otro proyecto.
5. En un mundo plano nuevo, marcá A en el centro y probá primero un círculo de **64 × 64** desde **Vaciar**. **Vaciar todo es destructivo e irreversible**. Borra el volumen del dibujo y puede retirar inventarios y entidades. Usalo sólo en un terreno de pruebas. Pide confirmar con un segundo toque. En modo normal conserva Y=5 y la bedrock. El Nether usa Y=6–122, **Sacar el techo** incluye 123–127 y **Sacar el piso** incluye 0–5. Al terminar, volvé a Construir sin cambiar A. El contorno se recuerda. Para un radio de 150 usá diámetro 300.
6. En **Construir**, escribí `Decorá las paredes internas del perímetro con una muralla gótica, arcos apuntados, basamento de piedra oscura, nervios de cuarzo y acentos rojos`. Pulsá **Diseñar**. La opción **Terreno: Ajustar laderas** puede recortar terreno natural en la franja exterior de hasta 16 bloques. Elegí **No tocar** si querés conservarlo. Las dos opciones permiten cambiar bloques propios de una revisión anterior.
7. El plano se abre solo al terminar, y vuelve con **Ver plano**. Ahí vas a ver el interior, el contorno, la fachada y un perfil. Ampliá el plano con la rueda o un clic. Arrastrá para recorrerlo y usá clic derecho para restablecerlo. También funcionan +, −, las flechas y 0. Esc cierra el plano y luego el Taller para poder volar y revisar el holograma. Verde marca el contorno, ámbar los retiros o el terreno afectado, rosa las posiciones protegidas y dorado el paño elegido. Pulsá **Confirmar** en el plano o en O. No se escribe al generar la vista.
8. Probá `pintá los pilares de cuarzo`, `invertí el degradado`, `subí la muralla dos bloques` o `separá los pilares cada 24 bloques`. Para una edición localizada apuntá al paño **antes de abrir O** y pedí `sacá los pilares de este tramo`. Para copiar el resultado, volvé a apuntarle y pedí `repetí este paño en todo el perímetro`. Confirmá cada revisión. **Deshacer** vuelve un paso. `Retirá la muralla` prepara una revisión que devuelve el terreno original.

Podés combinar instrucciones conocidas en el mismo pedido, por ejemplo `subí la muralla dos bloques y pintá los pilares de cuarzo, después invertí el degradado`. Si editás el texto, la foto o la paleta antes de confirmar, se invalida la propuesta visible. Para volver a una muralla ya construida, marcá las mismas esquinas A y B, incluso en orden inverso. Si te desconectaste antes de confirmar, pulsá **Revisar** para volver a cargar la propuesta.

### Atajos dentro de Minecraft

| Comando | Función |
|---|---|
| `/obra`, `/obra hacha`, `/obra caja` | Abrir, alternar el hacha, mostrar u ocultar selección y holograma |
| `/obra a`, `/obra b`, `/obra estado` | Marcar con la mira o consultar el sitio |
| `/obra pedir …` | El mismo flujo del campo de pedido. El cliente intercepta el texto localmente |
| `/obra ver`, `/obra confirmar` | Recuperar la vista vigente y aplicar el identificador revisado |
| `/obra pausar`, `/obra retomar`, `/obra cancelar` | Controlar la aplicación de una muralla en curso. Cancelar revierte el trabajo parcial |
| `/obra deshacer`, `/obra recuperar` | Revertir la última revisión o recuperar una aplicación interrumpida |
| `/obra editar …` | Una orden a mano, por ejemplo `/obra editar mover torre 3 0 0`, `girar torre 90`, `repetir torre 1 0 0 3` o `nombrar seleccion_1 muro` |
| `//help` | Los comandos de edición por zona, [explicados acá](docs/COMANDOS.md) |
| `/obra camara` | Entrar y salir de la cámara libre |
| `/obra rehacer` | Volver a aplicar lo que se deshizo |
| `/obra vaciar` | Abrir la herramienta de excavación, separada de la construcción reversible |

Si un bloque que iba a cambiar fue editado por alguien más, la operación se detiene con sus coordenadas. Revisá la discrepancia antes de recuperar. Mantené copias de seguridad del mundo completo, incluidos los directorios `obra-0`, `obra--1` y `obra-jugadores`. El diario local no sustituye un backup frente a corrupción de archivos o guardados parciales de Minecraft.

## Instalación reproducible

**Cliente CachyOS.** Partí de una instancia Prism llamada `1.12.2 Forge` con la versión indicada. Requiere Python 3 y Pillow para funciones de imágenes del Taller. El ejecutable de Codex se busca en `~/.local/bin/codex` y el de Claude en `~/.local/bin/claude`. Alcanza con uno. Descomprimí el paquete y ejecutá `bash instalar-cliente.sh`. Podés pasar el nombre de la instancia de referencia como primer argumento y cambiar el directorio de Prism con PRISM. Sólo se copian las versiones necesarias a una instancia nueva. El puente queda en `~/.local/share/obra2`, aparte del anterior. Los ajustes del juego viven en `config/obra2-client.properties`.

El acceso directo y la carpeta `server` pertenecen a esta instalación local. El ZIP permite instalar el mod en otro servidor. Usá `./iniciar-obra.py --comprobar` en el equipo local para verificar la instalación sin abrir el juego. Para jugar en Windows desde CachyOS ejecutá `./iniciar-obra.py --cliente` y elegí el servidor remoto en Multijugador.

**Servidor Forge en Windows 10.** Instalá Forge 1.12.2-14.23.5.2859 en un directorio de pruebas y usá Java 8. Con el servidor detenido y una copia del mundo, dejá una sola versión de `Obra.jar` en `mods`, copiá `obra.properties.example` a `obra.properties` junto a `server.properties` y ajustá estos valores.

- `player` contiene los UUID con guiones de quienes pueden construir, separados por comas y verificables en la lista blanca. Se exige modo creativo, sin necesidad de OP ni RCON. Cada jugador tiene su propia selección, propuesta y deshacer. Agregá los nuevos **al final**: el primero usa la carpeta `obra-0` de siempre y los demás `obra-jugadores/<UUID>`. Se aplica de a una obra por vez. Vaciar no distingue de quién es lo que borra.
- `world` es el directorio real del mundo cargado y `box` es una ruta local del servidor. Usá barras como en `C:/MC/world`. No se comparte esta carpeta.
- `zone` tiene los límites inclusivos X mínima, Y mínima, Z mínima, X máxima, Y máxima, Z máxima. Reservá margen para la ladera. Por ejemplo, un cuadrado de 512 × 512 centrado en 0,0 con el margen completo requiere `zone=-272,0,-272,271,255,271`. El archivo de ejemplo arranca con una zona chica. `zoneNether` es opcional. No habilites dimensiones o terrenos ajenos a las pruebas.
- Usá `online-mode=true`, `white-list=true` y `enable-rcon=false`. Arrancá Forge como de costumbre en su carpeta de trabajo. Limitá el puerto de juego en el firewall a tu red privada. En Prism agregá la IP privada de Windows con su puerto. El servidor de Windows no necesita Python, Codex, credenciales de ChatGPT ni el puente local.

**Sin compilar.** Bajá `Obra.jar` de [Releases](https://github.com/Lukarg/OBRA/releases/latest), ponelo en la raíz del repo y ejecutá `bash instalar-cliente.sh`. En el servidor va el mismo archivo, en `mods`.

**Compilar y verificar.** En esta máquina, con JDK 17 actualizado o posterior para compilar a Java 8, los artefactos de Prism ya descargados, Python 3, Pillow, unzip y xz, ejecutá `bash build.sh` y `bash verificar.sh`. Los registros quedan en `build/pruebas/`. Para actualizar repetí el instalador y reemplazá el JAR del servidor con el juego y el servidor cerrados. El ZIP no distribuye el juego, Forge, cuentas, el mundo ni la configuración privada.

### Diagnóstico

En el registro `logs/latest.log` de la instancia y del servidor buscá `[OBRA2]`. La carga indica la versión. El puente indica código de salida, tiempo y si se usó un perfil de respaldo. El servidor indica columnas leídas, dimensión, duración, ticks y cambios. Los eventos de Obra omiten contenido de pedidos, fotos, identificadores de jugador y secretos. Otros componentes pueden registrar datos propios. En la PC cliente, `~/.local/share/obra2/uso.jsonl` guarda sólo métricas y estados. Si el cliente indica **Respaldo**, se usó un perfil local. Si hay una obra previa y el pedido necesita IA sin especificar un estilo de reemplazo, se conserva el diseño anterior ante un fallo.

### Alcance

Las murallas admiten un contorno exterior conectado de 8 a 512 por eje, con espacio para un muro, una altura común determinada por terreno y agua, y hasta cuatro bloques hacia dentro. En el Nether no suben de 122. El servidor sólo abre chunks existentes. Si falta parte del borde, recorré el lugar para generarla y volvé a diseñar. Las zonas centrales no se rellenan. A escala máxima se admiten hasta cinco millones de bloques de muro y seis millones de posiciones por diseño, sujetas a memoria y fragmentación. Sigue vigente el presupuesto de 131.072 posiciones del Taller general.

Paleta permite preferir o excluir materiales. Para murallas se admiten cubos estables, losas inferiores y vidrio. En modo estricto incluí al menos un cubo y una losa inferior o vidrio. Las excepciones de terreno y la restitución de un estado previo no son materiales decorativos. Una pared de piedra natural colocada a mano puede ser indistinguible de la roca del paisaje. Elegí **Terreno: No tocar** cerca de obras sensibles. El generador protege los estados desconocidos, máquinas, cofres, redstone y bedrock. No modela ticks futuros de otros mods, cambios de fluidos ni todos los efectos indirectos de la física.

</details>
