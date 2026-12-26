# Pruebas de OBRA

## Estudio 3.1.0-dev

Las pruebas no necesitan una cuenta de IA. [Estudio](ESTUDIO.md) explica los cambios naturales que se admiten al confirmar.

| Comando en la raíz | Comprobación |
|---|---|
| `bash pruebas/unidad.sh InteriorTest` | Alturas de piso 5, 32, 72 y 145, máscara libre con isla, vetas sobre huecos, materiales, exclusiones y pieza central. Encadena piso, muralla, obelisco, cambio de piso, repintado y retirada selectiva. Prueba la interfaz MCP y la validación de los límites en el servidor. |
| `bash pruebas/unidad.sh ModelTest` | Reemplazo y vaciado en una selección común, excepciones del pedido y movimientos de piezas. |
| `bash pruebas/unidad.sh BrushTest` | Aplanar una columna con una cueva y mineral de hierro sin tocar un cofre. Deshacer debe restaurar cada bloque. |
| `bash pruebas/panel.sh` | Controles del editor a 320, 480 y 854 píxeles lógicos, foco del pedido con Tab y al plegar, rueda, paleta, visor y HUD. Comprueba los límites y superposiciones de botones. |
| `bash pruebas/unidad.sh WallTickTest` | Cambios de follaje, nieve, caña, plantas dobles, suelo y enredaderas antes y durante la colocación. Recuperación tras interrupción. Rechazo de cambios manuales, especies distintas, líquidos y cofres. |
| `bash pruebas/unidad.sh GrassTest` | Restauración de los metadatos observados antes de la primera escritura, incluso después de reabrir el historial. |
| `bash pruebas/forge-lab.sh` | Minecraft 1.12.2 retira un tronco y activa el bit de caída de hojas sin simularlo. Se comprueba la hoja vecina al deshacer. Una ladera pierde césped entre pedidos. Hay pinceladas antes y después de la primera muralla, tres revisiones y un cofre con inventario. |
| `bash pruebas/forge-lab.sh -1` | En el Nether, agregar un revestimiento de obsidiana bajo la pared sin afectar el techo. Restaurar los estados mediante Deshacer. |
| `bash pruebas/forge-lab.sh -2` | Ocho vaciados hechos bloque por bloque y por chunks. Bloques, alturas, lluvia y luz tienen que quedar iguales, con cuevas, lava, lámparas y árboles cortados. |
| `bash pruebas/unidad.sh AgentTest` | Ajustes que recibe la IA, pausa, retomar desde lo dibujado y ruta corta, con una IA simulada. |
| `bash pruebas/cliente.sh pruebas/cliente/vaciar.txt` | Vaciar 90 × 90 en terreno normal con el cliente real y comparar su luz con la del servidor. |
| `bash pruebas/forge-lab.sh 300` | Excavar un círculo de radio 150, componer y repintar la pared, colocar el piso, pedir un pabellón por MCP con cuenta simulada, subir sólo el techo, moverlo con Piezas, rechazar un traslado fuera del círculo, revisar con la rueda, copiar una caja, guardar el esquema y deshacer en orden. |
| `bash pruebas/forge-lab.sh 512` | Repetir el recorrido en un cuadrado de 512 × 512 con 262 144 posiciones de piso y verificar la restauración. |
| `bash verificar.sh` | Batería completa. Los escenarios de Forge requieren las bibliotecas del servidor de pruebas. El laboratorio usa el controlador, los paquetes y los bloques reales en memoria. La ventana y la conexión de red se comprueban por separado. |

Si el entorno interrumpe procesos largos, podés correr las mismas pruebas en seis tandas. Cada tanda recompila el JAR y genera los datos que necesita. Ejecutalas por separado y en orden porque comparten la carpeta de trabajo. Con Forge instalado, las seis deben terminar con código cero.

```sh
bash verificar.sh --grupo juego
bash verificar.sh --grupo taller
bash verificar.sh --grupo editor
bash verificar.sh --grupo forge
bash verificar.sh --grupo radio150
bash verificar.sh --grupo escala512
```

Los registros de cada prueba quedan en `build/pruebas/`. Los tres últimos grupos fallan si no se encuentra el servidor Forge. En la ejecución sin argumentos aparece un aviso de omisión en ese caso.

### Publicar un paquete sin datos locales

Después de confirmar los cambios en Git y compilar con `bash build.sh`, ejecutá `python3 herramientas/empaquetar.py`. El ZIP incluye los archivos versionados y el JAR. Se rechazan archivos ignorados agregados por la fuerza, enlaces y cambios locales pendientes. La galería usa únicamente las imágenes versionadas. Revisá también el contenido de los archivos antes de publicar, ya que una ruta permitida puede contener información privada.

`bash pruebas/paquete.sh` simula una instalación en un directorio temporal y comprueba que los archivos privados queden afuera incluso con `python3 -O`.

## Taller 2.10.0 · Referencia histórica

El 24/12/2026 pasaron todos los grupos con el JAR 2.10.0. Ejecutá `bash verificar.sh` en la raíz. El script usa un HOME temporal, perfiles de prueba y el motor de la versión de Prism. No llama a un proveedor real. Los casos con una captura privada se omiten en el paquete público porque esa captura no se redistribuye.

| Caso | Qué se verificó |
|---|---|
| Forge, canal y Taller | Jugador creativo de prueba, hacha, A y B, chat sin estado en memoria, puente, agua Y=90 y desnivel hasta Y=96. 16.223 cambios, 1.605 al invertir color, 326 en un paño. Verificación del cofre y de 589.824 estados en cada deshacer |
| Control de sesión | Consultar estado conserva la vista. Editar el texto, usar otra dimensión o enviar otra revisión impide confirmar. Volver a marcar las esquinas al revés recupera la obra. Reemplazo de borrador, pausa, desconexión parcial y recuperación |
| Edición a mano | 753 estados giran igual en Java y en el puente. Mover, girar, espejar, copiar, cambiar material, tomar bloques del mundo, salir del área capturada, límites, cuatro deshacer y cuatro rehacer. El holograma coincide con lo que después se construye. También dentro de Forge |
| Líneas, muros y pegar | Esquinas compartidas, pozos bajo el muro, grosor, copias giradas y deshacer. En el cliente real, con los botones del mouse simulados: `pruebas/cliente/trazos.txt` |
| Pinceles | Los doce sobre una ladera con una casa y un cofre. Nada construido cambia, no quedan huecos, y deshacer todo devuelve el terreno exacto. Radio 24: unos 15 ms por pasada |
| Comandos `//` | `CommandsTest`: cada comando que cambia bloques se deshace, se rehace y vuelve al mundo exacto. Cofre, obra activa, bloque sin cargar, corte a la mitad y 137.781 bloques en un paso. En el cliente real, `pruebas/cliente/comandos.txt`: chat, historial, Tab, hacha y pincel. Con `#servidor host:puerto` el guion entra a un servidor: probado en uno con OBRA y en otro sin OBRA |
| Cámara libre | En el cliente real: vuela 32 bloques, el jugador no se mueve, se coloca una forma desde la cámara y al salir vuelve la vista. `pruebas/cliente/camara.txt` |
| Cajas | `test_cajas.py`: tres edificios, caja hueca, redonda, en L, apilada, ocho estilos y rechazo de piedra natural. En el cliente real, `pruebas/cliente/cajas.txt` |
| Apoyos | `test_apoyos.py`: casa en pendiente con cimiento, y avión, estatua y árbol sin piedra |
| Holograma | `pruebas/cliente/holograma.txt` a 3000 bloques del origen, comparado con la 2.7.0 |
| Otros mods | `MODS=carpeta bash pruebas/cliente.sh guion` copia los mods de una instancia. Probado con Litematica, OptiFine, MiniHUD, Tweakeroo e Item Scroller |
| Archivos | `.schematic` ida y vuelta, `.litematic` con paletas de 2 a 33 estados y medidas negativas, dañados y gigantes rechazados, los cuatro giros. En el cliente real se leyeron 60 `.litematic` ajenos en menos de 0,1 s cada uno |
| Cliente real sin pantalla | `bash pruebas/cliente.sh pruebas/cliente/editor.txt` abre Minecraft con gamescope, corre un guion y deja capturas en `build/cliente/`. No forma parte de `verificar.sh` |
| Buhardillas y postigos | En las dos orientaciones, con vidrio a la vista y cada postigo apoyado contra una pared |
| Fachadas distintas | La misma casa con 24 números al azar da al menos 16 frentes diferentes, siempre con las ventanas libres. Las 400 mezclas de volúmenes y los 240 croquis también usan fachadas al azar |
| Puertas reales | Dos mitades, orientación y marco en los ocho estilos y los cuatro lados, girar, espejar, abierta o cerrada es la misma. En 240 croquis al azar siempre se entra caminando |
| Carteles y espejo | Letras derechas en las cuatro direcciones, trazo repetido con escaleras invertidas y un solo deshacer. En el cliente real: `pruebas/cliente/texto.txt` |
| Camas reales | Media cama se rechaza. La cama completa se coloca con sus datos, aguanta el aviso de un bloque vecino, gira 90° y dos deshacer dejan todo igual |
| Subir sin saltar | 400 edificios y 240 croquis al azar, recorridos con pasos de medio bloque como máximo, con lomas y las cuatro orientaciones |
| Dos jugadores | Sin permiso no entra. Autorizado, construye y deshace en su propio proyecto sin tocar el del primero. Mientras uno construye, el otro recibe un aviso |
| Íconos | Los 253 materiales del panel tienen ícono en el registro real de Minecraft |
| Casa y estanque | 1.587 bloques, girar 90°, dos deshacer y comparación de ID y metadatos sin normalizar. La prueba cubre el estanque sobre hojas, la tierra bajo plantas y el indicador de descomposición que cambia al retirar un tronco |
| Forge con diámetro 300 | Corte circular de 4.099.904 bloques, 18.312 columnas leídas de 110.224. Una respuesta simulada para todo el muro, 2.179 caracteres de texto de entrada. 122.960 bloques y 24.125 repintados con la revisión local |
| Forge con cuadrado de 512 | Corte de 15.204.352 bloques, 43.388 columnas leídas de 295.936. Perfil industrial local con 250.328 posiciones y 45.621 repintadas |
| Forge con Nether | Mundo secundario de dimensión −1, máscara de 32 × 32. 119.808 bloques de excavación, 27.663 de pared. Control de las 131.072 posiciones entre Y=0 y Y=127 tras deshacer. La superficie no recibió un proyecto |
| WorldServer 1.12.2 en proceso sin el canal de Forge | Lectura directa de un chunk, aire, piedra y cofre protegido. Captura, transporte Netty, puente Python, vista y confirmación de 14.721 cambios. Repintado de 3.443 posiciones, ajuste con la mira de 316 y tres deshacer |
| Contorno irregular del mundo anterior | 20.175 columnas interiores, piso Y=6, agua y corona Y=62, pico Y=76, 36 paños y 18 estados. La captura antigua no cubría todo el margen nuevo, por lo que se omitieron posiciones exteriores sin información |
| Migración en copia | 66.923 posiciones antiguas. La propuesta devuelve 27.202 posiciones al terreno y reconstruye el perfil. Sin escribir en el mundo del usuario |
| Círculo de radio 150 | 70.688 columnas interiores y 50 paños. También se probaron cuadrado, rombo, hexágono y triángulo |
| 512 × 512 en memoria | 266.055 cambios. Conflicto antes de escribir, corte durante aplicación, reinicio, recuperación, corte al confirmar y fallo en mitad de deshacer |
| 512 × 512 hasta Y=255 | 977.965 cambios compilados, centro libre, exclusiones y vista comprimida de 166.412 caracteres. Ensayo adicional de fragmentación y rechazo de paquetes desordenados |
| Nether sintético | Y=6–122, protección de techo, piso, cofre, redstone y bedrock. Rechazo de Y=123 y de paleta estricta sin tapa |
| Modelo simulado | Una solicitud, siete ajustes locales simples y dos combinados. Respuesta inválida, ejecutable ausente, foto, datos numéricos y verificación de que no se registran datos sensibles |
| Medición comparativa | Para la misma captura y el mismo pedido, el cuerpo de texto de la ruta anterior de murallas tenía 21.842 caracteres. El nuevo tiene 2.161. Reducción del 90,1 % en ese ejemplo. No mide tokens facturados, esquema, foto ni calidad real del modelo |
| Regresión del Taller | 50 edificios en 256 × 256 con 83.878 bloques y deshacer. Hacha, paleta, colocación de estados, HUD simulado, selección, campos de texto, fotos, geometrías y excavación |

La prueba de arranque dedicado cargó Forge 14.23.5.2859. El entorno de ejecución denegó la creación de sockets. No hubo conexión a localhost, inicio de sesión en ChatGPT ni prueba en Windows 10. La prueba en proceso no mide latencia de red ni FPS.

## Cómo repetir la prueba en proceso

`bash build.sh` prepara el JAR. Los cuatro casos siguientes necesitan una instalación local del servidor de pruebas en `server/` o en el directorio absoluto indicado por `OBRA_FORGE`. Debe contener `forge.jar`, el servidor vanilla 1.12.2 y las bibliotecas instaladas por Forge con LaunchWrapper 1.12 y Log4j 2.17.1. Si no encuentra esa instalación, el verificador anuncia la omisión. El cliente se localiza mediante `PRISM`.

| Desde la raíz | Escenario |
|---|---|
| `bash pruebas/forge-lab.sh` | Desnivel, agua, cofre, revisiones, recuperación, casa y giro |
| `bash pruebas/forge-lab.sh -1` | Nether con piso y techo protegidos |
| `bash pruebas/forge-lab.sh 300` | Círculo de radio 150 y cliente de Codex simulado |
| `bash pruebas/forge-lab.sh 512` | Excavación y paredes del cuadrado grande |

El laboratorio levanta el cargador de Forge y el JAR de producción con dos canales Netty en memoria, un jugador de prueba, mundos temporales y un directorio de usuario aislado. El controlador del Taller ejecuta `pedir.py`. Un adaptador sustituye el teclado y la ventana. Se entregan eventos de tick al mod sin esperar los 50 ms de una partida normal ni simular el paso completo del mundo. Las mediciones de tiempo no predicen la espera en juego. Los casos grandes vuelven a comprobar todo el volumen excavado después de retirar las dos revisiones. Deshacer la pared deja el hueco vacío. Vaciar sigue siendo irreversible.

La verificación de captura parcial compara los mismos planes con y sin lectura de la franja en seis contornos, incluyendo la captura privada si existe. Los números de columnas varían con la mira y la extensión de la zona.

## Galería reproducible

Usá `bash herramientas/galeria.sh` para regenerar los ocho perfiles de este círculo sintético de 128 bloques. Las vistas se calculan con el renderizador del cliente sin pantalla. Los planos de integración quedan en `build/vistas` y pueden compararse en [la galería](galeria.html#ensayos). Compará el remate de cada pilar, el peso de la base y el ritmo de los motivos.

| Clásico | Gótico |
|---|---|
| ![Clásico](ejemplos/clasico.png) | ![Gótico](ejemplos/gotico.png) |
| Industrial | Futurista |
| ![Industrial](ejemplos/industrial.png) | ![Futurista](ejemplos/futuro.png) |
| Oriental | Fantasía |
| ![Oriental](ejemplos/oriental.png) | ![Fantasía](ejemplos/fantasia.png) |
| Caliza | Nether |
| ![Caliza](ejemplos/caliza.png) | ![Nether](ejemplos/nether.png) |
