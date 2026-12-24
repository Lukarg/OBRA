# OBRA 2.0 · Taller de perímetros

Mod cliente y servidor para Minecraft Java 1.12.2, Forge 14.23.5.2859 y Java 8. El Taller sigue en **O**. La especialidad de esta versión es proyectar una pared continua desde el mismo campo de pedido, incluso en un perímetro curvo. Los pedidos de casas y conjuntos siguen usando el compilador del Taller anterior.

[Galería interactiva](docs/galeria.html) · [Pruebas](docs/PRUEBAS.md) · [Cómo se diseña y qué se envía](docs/DISENO.md)

![Ejemplo local industrial](docs/ejemplos/industrial.png)

## Prueba rápida en este equipo

1. Abrí una terminal en la carpeta de OBRA 2.0 y ejecutá `bash server/consola.sh`. Dejá la consola abierta hasta que indique **Done**. Para guardar y cerrar, escribí `stop` en esa consola. El servidor de prueba tiene su propio mundo plano con césped en Y=63. Usa el puerto **25566** y acepta únicamente conexiones locales, con autenticación y lista blanca. El mundo anterior no se copia.
2. Reiniciá Prism si estaba abierto. Entrá en **OBRA 2.0 → Multijugador → OBRA 2.0 local**. Dirección manual `127.0.0.1:25566`. La instancia tiene su propio directorio de juego. En el equipo local ya están instalados el cliente y el puente.
3. Con el jugador autorizado en creativo, pulsá **O**. Si querés usar tu cuenta de ChatGPT, revisá Cuenta e iniciá sesión en Codex en tu PC. Para probar sin conexión al modelo hay ocho perfiles locales. La autenticación de Minecraft sí requiere conexión.
4. Si ya hay un hueco, activá `/obra hacha`, equipá el hacha de madera y marcá dos esquinas opuestas con clic izquierdo y derecho. Incluí el corte completo y una pequeña franja exterior. La altura de las marcas no limita el muro. Si ya hay obra activa, marcá A desde el panel para iniciar otro proyecto.
5. En un mundo plano nuevo, marcá A en el centro y probá primero un círculo de **64 × 64** desde **Vaciar**. **Vaciar todo es destructivo e irreversible**. Borra el volumen del dibujo y puede retirar inventarios y entidades. Usalo sólo en un terreno de pruebas. En modo normal conserva Y=5 y la bedrock. El Nether usa Y=6–122, Quitar techo incluye 123–127 y Void Perimeter incluye 0–5. Al terminar, volvé al Taller sin cambiar A. El contorno se recuerda. Para un radio de 150 usá diámetro 300.
6. En **Taller**, escribí `Decorá las paredes internas del perímetro con una muralla gótica, arcos apuntados, basamento de piedra oscura, nervios de cuarzo y acentos rojos`. Pulsá **Diseñar**. La opción **Natural +16** puede recortar terreno natural en la franja exterior de hasta 16 bloques. Elegí **Solo aire** si querés conservarlo. Las dos opciones permiten cambiar bloques propios de una revisión anterior.
7. Mirá **Plano** para ver el interior, el contorno, la fachada y un perfil. Con Esc podés volar y revisar el holograma. Verde agua marca el contorno, ámbar los retiros o el terreno afectado, rosa las posiciones protegidas y dorado el paño elegido. Volvé a O y pulsá **Confirmar** una vez. No se escribe al generar la vista.
8. Probá `pintá los pilares de cuarzo`, `invertí el degradado`, `subí la muralla dos bloques` o `separá los pilares cada 24 bloques`. Para una edición localizada apuntá al paño **antes de abrir O** y pedí `sacá los pilares de este tramo`. Para copiar el resultado, volvé a apuntarle y pedí `repetí este paño en todo el perímetro`. Confirmá cada revisión. **Deshacer** vuelve un paso. `Retirá la muralla` prepara una revisión que devuelve el terreno original.

### Atajos dentro de Minecraft

| Comando | Función |
|---|---|
| `/obra`, `/obra hacha`, `/obra caja` | Abrir, alternar el hacha, mostrar u ocultar selección y holograma |
| `/obra a`, `/obra b`, `/obra estado` | Marcar con la mira o consultar el sitio |
| `/obra pedir …` | El mismo flujo del campo de pedido. El cliente intercepta el texto localmente |
| `/obra ver`, `/obra confirmar` | Recuperar la vista vigente y aplicar el identificador revisado |
| `/obra pausar`, `/obra retomar`, `/obra cancelar` | Controlar la aplicación de una muralla en curso. Cancelar revierte el trabajo parcial |
| `/obra deshacer`, `/obra recuperar` | Revertir la última revisión o recuperar una aplicación interrumpida |
| `/obra vaciar` | Abrir la herramienta de excavación, separada de la construcción reversible |

Si un bloque que iba a cambiar fue editado por alguien más, la operación se detiene con sus coordenadas. Revisá la discrepancia antes de recuperar. Mantené copias de seguridad del mundo completo, incluidos los directorios `obra-0` y `obra--1`. El diario local no sustituye un backup frente a corrupción de archivos o guardados parciales de Minecraft.

## Instalación reproducible

**Cliente CachyOS.** Partí de una instancia Prism llamada `1.12.2 Forge` con la versión indicada. Requiere Python 3 y Pillow para funciones de imágenes del Taller. El ejecutable del cliente de Codex se busca en `~/.local/bin/codex`. Descomprimí el paquete y ejecutá `bash instalar-cliente.sh`. Podés pasar el nombre de la instancia de referencia como primer argumento y cambiar el directorio de Prism con PRISM. Sólo se copian las versiones necesarias a una instancia nueva. El puente queda en `~/.local/share/obra2`, aparte del anterior. Los ajustes del juego viven en `config/obra2-client.properties`.

**Servidor Forge en Windows 10.** Instalá Forge 1.12.2-14.23.5.2859 en un directorio de pruebas y usá Java 8. Con el servidor detenido y una copia del mundo, dejá una sola versión de `Obra.jar` en `mods`, copiá `obra.properties.example` a `obra.properties` junto a `server.properties` y ajustá estos valores.

- `player` contiene tu UUID con guiones, verificable en la lista blanca. Se exige ese jugador en creativo, sin necesidad de OP ni RCON.
- `world` es el directorio real del mundo cargado y `box` es una ruta local del servidor. Usá barras como en `C:/MC/world`. No se comparte esta carpeta.
- `zone` tiene los límites inclusivos X mínima, Y mínima, Z mínima, X máxima, Y máxima, Z máxima. Reservá margen para la ladera. `zoneNether` es opcional. No habilites dimensiones o terrenos ajenos a las pruebas.
- Usá `online-mode=true`, `white-list=true` y `enable-rcon=false`. Arrancá Forge como de costumbre en su carpeta de trabajo. Limitá el puerto de juego en el firewall a tu red privada. En Prism agregá la IP privada de Windows con su puerto. El servidor de Windows no necesita Python, Codex, credenciales de ChatGPT ni el puente local.

**Compilar y verificar.** En esta máquina, con JDK moderno para compilar a Java 8, los artefactos de Prism ya descargados, Python 3, Pillow, unzip y xz, ejecutá `bash build.sh` y `bash verificar.sh`. Los registros quedan en `build/pruebas/`. Para actualizar repetí el instalador y reemplazá el JAR del servidor con el juego y el servidor cerrados. El ZIP no distribuye el juego, Forge, cuentas, el mundo ni la configuración privada.

### Alcance

Las murallas admiten un contorno exterior conectado de 8 a 512 por eje, con espacio para un muro, una altura común determinada por terreno y agua, y hasta cuatro bloques hacia dentro. En el Nether no suben de 122. El servidor sólo abre chunks existentes. Si falta parte del borde, recorré el lugar para generarla y volvé a diseñar. Las zonas centrales no se rellenan. A escala máxima se admiten hasta cinco millones de bloques de muro y seis millones de posiciones por diseño, sujetas a memoria y fragmentación. Sigue vigente el presupuesto de 131.072 posiciones del Taller general.

Paleta permite preferir o excluir materiales. Para murallas se admiten cubos estables, losas inferiores y vidrio. En modo estricto incluí al menos un cubo y una losa inferior o vidrio. Las excepciones de terreno y la restitución de un estado previo no son materiales decorativos. Una pared de piedra natural colocada a mano puede ser indistinguible de la roca del paisaje. Elegí Solo aire cerca de obras sensibles. El generador protege los estados desconocidos, máquinas, cofres, redstone y bedrock. No modela ticks futuros de otros mods, cambios de fluidos ni todos los efectos indirectos de la física.
