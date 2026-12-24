# Obra 0.12.1 · Minecraft Java 1.12.2

El mismo Obra.jar va en Forge de Prism y en Forge del servidor. El panel y la integración con ChatGPT se ejecutan en CachyOS. La conexión normal de Minecraft transporta capturas y planos. Windows solo necesita Forge, el JAR y la configuración de la zona. Sin RCON, SFTP, cuenta de ChatGPT en el servidor ni puertos adicionales.

## Murallas desde el prompt · actualización del puente 0.12.1

Marcá A y B en esquinas opuestas que incluyan el hueco entero y algo de terreno exterior. Una marca debe estar cerca del piso para que la captura lo incluya. En Taller escribí, por ejemplo, «Hacé una muralla de piedra clara alrededor del perímetro hueco, con contrafuertes y almenas». Usá **Diseñar**, revisá la propuesta y confirmala como siempre. **Deshacer** restaura la revisión. No hace falta entrar en Perímetro ni usar Vaciar.

El puente reconoce pared, muro o muralla junto con perímetro, hueco, pozo, foso o cráter. Busca un piso común con al menos diez bloques de despeje, toma el hueco conectado más grande y sigue su contorno interior hasta el terreno vecino. Omite los bloques ocupados incluso con Todo seguro. El modelo elige seis materiales, separación y remate según el prompt y la foto opcional. Si devuelve una respuesta vacía, inválida o tarda más de 45 segundos, se usa una paleta local. Se respetan las exclusiones de Paleta.

Los tramos se reúnen en una sola propuesta y se aplican en tandas con la confirmación habitual. Primero se reserva el muro entero y después se agrega relieve según el presupuesto disponible. Si el muro solo supera el presupuesto, se cancela sin modificar el mundo. El máximo del Taller sigue en 131072 posiciones por revisión. Esta función necesita la captura del hueco excavado, no sirve para trazar murallas arbitrarias en terreno plano. El Nether se mide hasta Y=122.

Prueba local con el proveedor simulado y WorldServer 1.12.2 después de compilar el mod con build.sh — `python test_muralla.py`.

## Guía rápida de 0.12

Reiniciá el cliente y el servidor con el mismo JAR. Actualizá también el puente Python con instalar-cliente.sh. En Windows solo hacen falta el mod de servidor y la configuración de la zona. Conservá tus archivos de mundo y preferencias.

### Paleta para el Taller

Abrí **O → Taller → Paleta** o **Ajustes → Paleta → Bloques**. Elegí un color arriba y cambiá de página con las flechas. El cursor muestra el nombre de inventario y el ID con metadatos de la 1.12.2. Las preferencias se guardan en la instancia.

- Clic izquierdo marca un preferido en verde. Clic derecho excluye en rojo. Repetí el clic para quitar la marca. El filtro Elegidos muestra ambos grupos.
- En Preferidos, el valor inicial, todos los bloques compatibles siguen disponibles salvo los excluidos. Si marcás un material se prioriza en superficies compatibles. Solo elegidos es opcional y requiere una alternativa para cada forma utilizada. Si falta alguna, volvé a Preferidos o agregá materiales.
- Las exclusiones cubren también las orientaciones, losas superiores y escaleras invertidas. Se verifican en los planos nuevos del generador del Taller. No borran bloques que ya tenías ni modifican propuestas ya presentadas. Después de cambiar la paleta, generá de nuevo para usarla. El decorador procedural de paredes de Perímetro y Vaciar funcionan aparte.
- Vetas finas y Vetas grandes ajustan la escala del acabado. Sin textura quita el desgaste adicional. Elegí también estilo Libre para controlar las mezclas desde el pedido.
- El catálogo apunta a bloques vanilla 1.12.2 que el mod puede representar. Quedan fuera los contenedores con NBT, bloques técnicos o de caída, estructuras de varios bloques y otros estados sin colocación fiable. El agua y las plantas usan operaciones con validación especial. Las órdenes de mueble permiten armarios decorativos sin inventario.

### Selecciones grandes

1. Marcá dos esquinas opuestas de un área de hasta 256×256 con el hacha. A es el origen. Si podés, arrancá por la esquina noroeste para que X y Z crezcan hacia B. Dejá el margen de altura para los tejados. Esperá a que termine la lectura.
2. Pulsá Ampliar a 128k en el Taller o seleccioná el presupuesto en Ajustes. 128k equivale a 131.072 posiciones, incluidas las que conserva una revisión. La superficie de selección puede ser mucho mayor que el número de bloques que se colocarán. A y B pueden estar a cualquier altura de la zona autorizada. Con una o dos marcas se lee hasta el techo de la zona, como máximo Y=255. Si la selección es de una versión anterior, usá Leer antes de diseñar.
3. Probá este pedido en una superficie despejada de 256×256, con el presupuesto máximo.

> Diseñá un distrito portuario medieval con cuatro manzanas separadas por una plaza y calles anchas. Usá barrio para las casas de 2 y 3 pisos, reservá una parcela para un mercado con arcadas y una torre de reloj. Diferenciá los tejados y escaloná los volúmenes. Zócalos de piedra envejecida, vigas oscuras, balcones, lucarnas y árboles agrupados. Ajustá accesos al terreno y dejá una calle libre de A a B.

4. Revisá el plano antes de confirmar. Para acercarte al resultado de laboratorio en suelo plano, el compilador reconoce `barrio puerto 4 1 4 5 5 15 13 3` y `barrio mercado 138 1 139 5 5 15 15 3` como operaciones internas, no como comandos de chat. La geometría del modelo puede variar. Si una etapa falla, usá Retomar. Cada etapa permite un reintento. Si todavía no se guardó la primera etapa y había una imagen, hay que volver a pegarla.

[Investigación, pruebas y límites](investigacion/Obra12.md)

## Marcar con el hacha de madera

Actualizá el JAR en los dos lados y reiniciá ambos. En creativo, activá `/obra hacha` o **O → HUD → Activar hacha**. Equipá un hacha de madera en la mano principal. En el mundo, con la interfaz cerrada, apuntá a un bloque al alcance normal del juego. El clic izquierdo marca A y reinicia la selección. El derecho marca B conservando A. La respuesta del servidor muestra las coordenadas. Si hiciste ambos clics seguidos, B espera la respuesta de A. Para cambiar solo B volvé a hacer clic derecho. El modo captura ambos botones del ratón, incluso al apuntar al aire. No usa atajos de ataque asignados al teclado.

Repetí `/obra hacha` para devolver al hacha su uso normal o usar WorldEdit. El modo se apaga al desconectar. Si hay una obra aplicada o un perímetro abierto, el hacha protege el proyecto. Para empezar otro usá el botón A del panel. Vaciar sigue centrado en A, con el tamaño y la forma del lienzo. B se usa en Taller y respeta los límites de su captura.

El servidor comprueba el hacha, el sitio, la dimensión, el alcance y la línea de visión al bloque pulsado. Si te moviste y quedó obstruido, repetí el clic. Las opciones anteriores del panel y los comandos /obra a y /obra b siguen disponibles. Para probar la herramienta después de compilar usá `bash wand-test.sh`. El controlador de ratón se prueba con eventos simulados y los rayos con WorldServer 1.12.2.

## Vaciar un perímetro con un clic

1. En creativo, marcá A en el centro con el hacha o con `/obra a`. Abrí `/obra vaciar` o **O → Vaciar**. Solo importa la posición X/Z de A. No hace falta B.
2. Elegí la figura y ajustá X y Z de 1 a 512. Elipse de 300 × 300 da un círculo de radio 150. En Libre arrastrá con el botón izquierdo para pintar y con el derecho para borrar. Pulsá Pincel para cambiar a Rellenar y hacé clic dentro de un contorno cerrado. El lienzo de 128 × 128 se escala a las medidas elegidas. El norte queda arriba. La cruz marca el centro. En el mundo, el contorno verde muestra la figura y el marco dorado sus límites.
3. Pulsá **Crear perímetro**. Se vacía todo lo pintado sin pedir otra confirmación. El servidor carga los chunks necesarios, puede generar terreno nuevo y avanza por tandas automáticamente. Podés cerrar el panel y seguir jugando en la misma dimensión. El HUD muestra el avance.

**Borrado permanente.** Incluye bloques, inventarios, máquinas y entidades dentro del corte, salvo jugadores. Hacé una copia del mundo antes de usarlo. Pausa y Seguir controlan el avance. Detener, desconectarte o cambiar de dimensión deja lo ya excavado. Para completar una operación interrumpida podés volver a ejecutar la misma figura en el mismo sitio. El dibujo libre se pierde al desconectarte o cambiar de dimensión. No se revierten reacciones de otros mods ni se impide que entren líquidos o criaturas después del corte. Deshacer en Taller sigue funcionando para las construcciones.

| Modo | Superficie | Nether |
|---|---|---|
| Normal | Y 6–255 | Y 6–122 |
| Quitar techo | No disponible | Y 6–127, incluye bedrock superior |
| Void Perimeter | Y 0–255 | Y 0–122 |
| Void y techo | No disponible | Y 0–127 |

Los extremos son inclusivos. Normal conserva la bedrock incluso dentro del corte. Void permite retirarla en el rango excavado. En el Nether el techo requiere su propio permiso. Por encima de Y 127 el Nether queda intacto.

### Permisos de excavación

Para habilitar Vaciar en las dos dimensiones del mismo mundo de pruebas, con dim=0, usá límites explícitos en obra.properties. Ejemplo para una zona centrada en el origen, si está autorizada en ambos lados:

    zone=-256,0,-256,256,255,256
    zoneNether=-256,0,-256,256,127,256

La segunda línea es opcional y habilita las marcas A y B, estado y excavación en el Nether. Las coordenadas son de la propia dimensión. No se aplica la conversión de portales. Dejá allow-nether=true. La figura completa debe quedar dentro de la zona. El servidor comprueba el mundo, dimensión, marca A, UUID y creativo. Si quedó pendiente una excavación de 0.10, usá Recuperar para resolverla antes de iniciar una nueva.

Ejecutá `bash test11.sh` para probar el botón, las seis formas, el trazado, las marcas y la excavación. SweepTest comprueba en simulación hasta 512 × 512. DigLab usa WorldServer 1.12.2 aislado y el adaptador remapeado al bytecode local. No utiliza tu partida ni mide el rendimiento con jugadores conectados.

## Interfaz y HUD movible

Cerrá el juego, detené Forge con stop y arrancá los dos con el mismo Obra.jar de esta entrega. Pulsá O. Taller reúne la selección, el texto y la confirmación. Cuenta agrupa la sesión, el modelo y el cupo. Ajustes conserva los parámetros de generación. HUD controla el recuadro y la parte fija. Las imágenes ui-*.png de ejemplos son pruebas del panel en un adaptador gráfico sin Minecraft, con una tipografía aproximada.

En **HUD → Mover HUD**, arrastrá el panel por la pantalla o ajustalo con las flechas. Fijar HUD o Enter guarda la posición relativa y activa el modo fijo. Esc o Cancelar conserva la posición anterior. Reiniciar devuelve la vista a la esquina superior izquierda. El modo Automático vuelve a ocultar el panel cuando está inactivo.

## Perímetro técnico

1. Abrí O → Perímetro. Apuntá al bloque del centro del piso y pulsá Marcar A. Si tenías una obra convencional activa, una marca nueva comienza otro historial. La herramienta no excava el hueco. Trabaja en la cara interior de un perímetro ya vaciado.
2. Elegí Círculo con radio 150 o Cuadrado con lado de hasta 512. Ajustá con + o −, o Shift para saltos de 16 en radio o altura. La pared empieza en Y de A + 1. El alto inicial de 64 es un ejemplo. Para cubrir toda la pared, volá hasta la parte superior, apuntá a un bloque de la última fila deseada a menos de 48 bloques de distancia y pulsá Medir cima. También podés indicar el alto a mano.
3. El selector de estilo alterna Abisal, Industrial, Cuarzo y Basalto. Hay iluminación, nervios y paños de vidrio con patrones continuos. Los remates expuestos usan losas inferiores. Revisá las reglas de aparición de mobs y las condiciones de tus granjas antes de utilizarlo junto a sistemas activos.
4. Abrir cerca mío elige el sector que corresponde a tu dirección desde el centro. Abrir desde el norte arranca justo al este del norte y avanza en sentido horario. Verás el contorno completo y la caja del tramo. Acercate a las coordenadas X y Z indicadas para que Minecraft cargue los chunks. No se teletransporta al jugador ni se fuerza la carga de chunks.
5. Pulsá Preparar tramo, revisá el recuento y pulsá Confirmar. La herramienta coloca únicamente en aire o sobre bloques de ese mismo tramo. Si encuentra un obstáculo, una posición desconocida o un cambio externo, detiene la operación. No elimina máquinas ni habilita Todo seguro. Si hay una aplicación parcial, usá /obra recuperar. Las modificaciones indirectas de iluminación y otras actualizaciones del juego no se revierten por separado.
6. Usá Siguiente, Anterior, Cerca mío o Mapa para seleccionar otro tramo. El mapa distingue los tramos registrados de los pendientes y marca el activo en dorado. Cambiar de tramo descarta la propuesta sin confirmar. Deshacer afecta la última revisión del tramo activo. Seleccioná el tramo correspondiente para revertirlo. Salir conserva las revisiones y vuelve al taller con la marca central. Para retomarlas usá el mismo mundo, dimensión, A, forma, tamaño y altura. Cambiar estilo y volver a preparar permite repintar cada tramo.
7. El centro geométrico está en las coordenadas enteras X/Z del bloque A. Para radio 150 se reservan X y Z de A−150 a A+149. Solo se escribe en los tres bloques más externos de esa zona, nunca dentro del disco central de radio 147. El cuadrado de 512 usa A−256 a A+255, también con un borde de hasta tres bloques. La altura está limitada por la zona autorizada y por Y=255. Para un cuadrado de 512 dentro de una zona de −256 a 256, elegí X=0 y Z=0.
8. La generación del perímetro es procedural en el servidor y no usa ChatGPT. Cada tramo requiere confirmación. No hay una solicitud única de cientos de miles de bloques al modelo. El Taller admite 131072 posiciones por revisión y hasta 72000 columnas con márgenes. Se amplió el alcance lineal hasta 512 bloques contando ambos extremos, si la captura entra en el límite. Los extremos lejanos pueden no estar cargados.

### Verificación

Ejecutá bash test09.sh para compilar y ejecutar los ensayos. RingLab coloca y lee el círculo R150 de 64 de alto y vuelve a retirar todos sus tramos en WorldServer 1.12.2, aislado. RingTest comprueba el cuadrado de 512 y alturas mayores por generación y validación geométrica. panel-test.sh prueba pestañas, arrastre, cancelación y selección desde el mapa con controles simulados. La suite no abre una conexión Prism–Forge ni mide los TPS del servidor de juego.

## Arquitectura y paisaje

Reiniciá tanto el cliente como el servidor con el JAR actualizado. En CachyOS el puente incorpora taller.py y paisaje.py. Los dos se instalan con instalar-cliente.sh. El servidor Windows necesita solamente el nuevo JAR junto a su configuración habitual.

### Comparar las formas sin consumir consultas

En terreno plano, marcá A en el suelo de una zona despejada. Dejá B sin marcar y elegí un presupuesto de 8192. En el chat de Minecraft probá estas órdenes, una por vez.

- `/obra pedir casa de prueba 1` propone un molino con rueda lateral, planta superior en voladizo y tejado a cuatro aguas.
- `/obra pedir casa de prueba 2` propone un patio porticado de alas desiguales, terraza y estanque central.
- `/obra pedir casa de prueba 3` propone un observatorio con cúpula de prismarina, linterna y acceso abovedado.
- `/obra pedir isla de prueba` usa hojas persistentes, flores y un estanque conectado a una columna de agua entre cristales.

Cada ejemplo requiere una selección sin obra aplicada. Podés comparar propuestas antes de confirmar, o deshacer la aplicada antes de cambiar de ejemplo. Los atajos exactos ignoran la foto y trabajan sin modelo. Para un diseño diferente escribí tu propio pedido. La vista local representa los bloques como cubos de color y no reproduce transparencia, escaleras o plantas con exactitud.

### Cómo varían los pedidos normales

Cada pedido nuevo en la misma marca alterna entre tres sugerencias de composición y acabados. Se usan en diseños nuevos o reconstrucciones completas con detalle Detallado o Avanzado y paleta diferente de Libre. La rotación se guarda con el último borrador, se reinicia al expirar y no cambia al retomar. La paleta elegida y el pedido condicionan el resultado. Las órdenes literales y pedidos de un único material tienen prioridad. No se requiere usar los módulos de prueba para construir una casa. El modelo puede elegir otras formas y detallar las partes. No se descargan edificios de terceros.

Las referencias de trabajo son el [material de construcción de Grian](https://www.youtube.com/watch?v=OaZg7_F0_Co) y la [muestra de Builder’s Refuge](https://www.youtube.com/watch?v=XbdVZW0ih1w). La implementación utiliza composiciones propias. No se identificó una colección concreta de The Foundry.

### Vegetación y agua

- Las operaciones arbol y jardin generan troncos, hojas persistentes, tierra estéril, hierba, helechos y flores. Los canteros incorporan su propio suelo. El estado de las plantas en una partida puede cambiar con las condiciones del mundo.
- estanque y cascada usan fuentes reales 9:0, con un máximo de 256 por plano. La cascada es una columna de fuentes encerrada en vidrio. No se habilitan caídas libres, lava, agua en el Nether ni sustitución de agua natural. La zona debe incluir también las paredes y el fondo.
- El servidor comprueba la contención durante la revisión y vuelve a comprobarla antes de llenar. Reserva un paso de escritura para las fuentes, que puede superar el objetivo de 4 ms. Al deshacer retira las fuentes antes de desmontar los bordes. Evitá romper los cristales o modificar las paredes mientras haya agua. El historial no abarca los cambios provocados por fluidos que escapen después.
- Para revisar el resultado usá `bash test08.sh` en el entorno de desarrollo. La suite incluye un laboratorio WorldServer 1.12.2 sin conexión, pruebas con grillas simuladas, validación de estados y comparación de propuestas locales. No ensaya la calidad de un modelo remoto ni el comportamiento prolongado de los fluidos.

## Paletas y selección

Actualizá cliente y servidor. Al entrar al mundo abrí O para cargar la selección, o marcá A. En O → Ajustes podés cambiar Paleta y en HUD podés cambiar Recuadro. Ambos valores se guardan en el cliente. El comando /obra caja alterna la visualización.

- **Verde agua** muestra la captura completa, con una cuadrícula lateral de ocho bloques. Incluye márgenes bajo tierra, zonas no cargadas y posiciones protegidas. El servidor usa los mismos límites al capturar y sigue rechazando posiciones desconocidas.
- **Dorado** marca la caja que contiene el plano propuesto al terminar el diseño, o la obra aplicada cuando no hay propuesta. Durante la generación puede verse la obra previa. No representa la silueta ni el progreso bloque por bloque.
- **Azul y rosa** distinguen los bloques A y B. Las dimensiones en SITIO están en orden X × Y × Z. Las líneas ocultas por terreno se dibujan con menos intensidad. El recuadro se oculta en la captura automática para el modelo.
- **Auto** elige la paleta por palabras del pedido, con Bosque como punto de partida. Las flechas permiten elegir Bosque, Gotico, Moderno, Desierto, Marino, Oriental o Industrial. **Libre** desactiva los acabados automáticos. El modelo puede seguir utilizando roles y órdenes explícitas. No es un filtro que prohíba usar otros materiales.
- En diseños nuevos y reconstrucciones completas se enriquecen paredes básicas amplias, ciertos pisos, pilares y torres. La revisión parcial conserva los materiales que no se editaron. El detalle Básico y expresiones como «solo piedra» desactivan el acabado automático. Para una obra ya colocada pedí una nueva fachada o elegí Completa y revisá el recuento antes de confirmar.
- Para comparar la misma casa en varios estilos, consultá las imágenes de ejemplos/ y el informe investigacion/Paletas07.md. Las vistas son aproximadas y tratan las formas parciales como cubos.

## Actualización

El canal obra6 requiere actualizar ambos JAR. Cerrá el cliente y usá stop en el servidor antes de reiniciar. No vuelvas a marcar A si querés conservar el historial actual. La instalación de CachyOS usa Python 3 con Pillow para las vistas (paquete python-pillow) y Codex CLI. La vista es opcional. Sin Pillow se conserva la construcción por instrucciones.

### Primer proyecto

1. En Minecraft marcá A y, para un tramo largo, B. En O → Ajustes elegí un presupuesto suficiente para toda la obra, incluidos los bloques que querés conservar. El valor inicial es 2048. Usá 131072 para la prueba de distrito. Con dos marcas puede haber hasta 511 de separación por eje horizontal, sin tope adicional de desnivel. La captura se recorta a la zona y se comprime al superar 160000 celdas. Si es demasiado amplia, acercá B. Una sola marca conserva el radio de 16.
2. En el panel escribí «Hacé una muralla entre A y B con dos torres iguales llamadas norte y sur. Reutilizá una plantilla, dejá un portón de tres bloques y un paseo de ronda transitable». Alternativamente usá /obra pedir seguido del texto. El modelo elige las órdenes y las etiquetas. El diseño puede variar.
3. Con la propuesta lista pulsá Plano para ver dos vistas oblicuas y una planta. Son proyecciones locales por cubos sin terreno ni texturas reales. Las escaleras, paneles, losas y algunos colores son aproximados. Esc vuelve al taller. La vista pertenece a la propuesta generada durante esta sesión. Volver a validar desde el servidor solo recupera el recuento. Confirmá cuando estés conforme.
4. El servidor prepara el registro, verifica, coloca por chunk y comprueba el resultado. El porcentaje refleja posiciones procesadas en esas tres fases. Cada paso procesa hasta 384 posiciones con objetivo de 4 ms. Capturas, generación de luz, verificación final y archivos pueden tardar más. El objetivo no garantiza 20 TPS. No modifiques la zona mientras trabaja.
5. Durante la aplicación, Pausar y Retomar detienen y reanudan la cola. Cancelar pide una segunda pulsación y restaura lo aplicado. Equivalentes de chat: /obra pausar, /obra retomar y /obra cancelar. La recuperación se puede pausar. Si desconectás o cambia el permiso, se detiene el trabajo. Si hay una operación parcial usá /obra recuperar en el mismo mundo y dimensión. Ante un conflicto no se fuerza el reemplazo.
6. Tras aplicar, O → Piezas → Editar prepara un pedido como «@sur subila dos bloques». El modelo recibe la pieza con cuatro bloques de margen y un índice de vecinos. El compilador impide cualquier modificación ajena o fuera del margen. Para mover más de cuatro bloques o cambiar varias piezas usá un pedido sin prefijo. El atajo de elevación exacta puede resolverse localmente. La lista muestra hasta 512 etiquetas.
7. En Piezas, Revertir recupera una etiqueta de la última revisión. También podés usar /obra pieza sur. Si eliminaste una pieza podés indicarla por chat. Restaurar todo o /obra restaurar prepara la retirada de la obra actual y restituye el terreno registrado. Revisá el recuento y confirmá. Deshacer vuelve una revisión atrás, incluso después de restaurar todo. Los comandos de recuperación y deshacer operan directamente.

### Generación y privacidad

La crítica visual de Ajustes viene desactivada. Si la habilitás, una consulta adicional a Codex recibe las vistas generadas, el pedido y el contexto. El modelo propone hasta 32 órdenes extra dentro del presupuesto restante. Si la corrección es inválida o se agota el tiempo, se conserva el plano anterior. Esta opción es independiente de la foto o vista del juego. Las imágenes no pasan por el servidor Minecraft. Los atajos locales no requieren crítica.

Las órdenes template y end definen una pieza local. place coloca copias con etiqueta propia y giro en múltiplos de 90°. Puede copiar piezas ya confirmadas mediante su etiqueta. zone restringe una pieza, link exige contacto por cara entre dos piezas y freeze protege una caja, incluidos los huecos, en etapas posteriores del mismo borrador. Las restricciones se usan cuando el modelo las especifica. Las revisiones nuevas parten de los bloques y etiquetas confirmados. Los planos largos usan un índice espacial y el tramo reciente de instrucciones. En terreno muy irregular la descripción para el modelo se reduce a alturas y alertas agrupadas por superficie. El compilador local y el servidor siguen comprobando los bloques individuales.

## Generación por etapas

- **Diseñar** inicia un proyecto nuevo en A. Cuando la cuenta queda verificada, sustituye el borrador anterior de esa marca. Los cambios locales como giros conservan su atajo.
- El modelo puede terminar en una sola respuesta o dividir la construcción en hasta 8 etapas de 64 órdenes cada una. El puente comprueba los planos acumulados y guarda cada etapa válida. Cada llamada al modelo consume uso de Codex. La interfaz muestra la etapa y las órdenes guardadas. El tiempo es acumulado desde que empezó el pedido actual.
- Cada llamada a Codex tiene hasta 20 minutos. Si una etapa agota su tiempo o genera operaciones inválidas, se permite un reintento por etapa con una entrega más corta. El cliente no cancela el proyecto completo a los 290 segundos. Las esperas de cuenta y de respuesta de Minecraft siguen teniendo límites independientes.
- **Pausar** o `/obra pausar` interrumpe la llamada activa. El trabajo dentro de esa llamada se pierde y puede haber consumido uso. Las etapas ya validadas permanecen en disco.
- **Retomar** o `/obra retomar` vuelve a leer la captura y continúa el último borrador válido de la marca A, incluso después de cerrar el juego. El botón comparte lugar con Revisar cuando no hay plano disponible. Recupera el pedido, modelo y ajustes originales. Se comprueba el mundo, dimensión, posición, orientación, modo, bloques y diseño actual. El token se renueva. Si cambió el terreno, revisá la captura y empezá otro proyecto. No hay forma de retomar pedidos interrumpidos antes de instalar 0.5.2.
- El borrador local privado en `~/.local/share/obra/proyectos/` contiene el pedido, parámetros, huella del sitio, órdenes y guía de continuación. No guarda la foto, credenciales ni el volumen de terreno. Se limpia al iniciar un pedido si han pasado más de 7 días desde el último guardado. Si se interrumpió la primera etapa con una imagen, adjuntala otra vez antes de retomar. Las demás etapas usan la guía visual de la primera.
- Solo el resultado completo se propone al servidor. Si se cortó el envío, Retomar permite validar el plano terminado con la nueva captura sin generar de nuevo. **Confirmar** sigue siendo obligatorio. El límite total es de 131.072 bloques y la geometría debe caber en el volumen de captura. Una serialización o generación de prueba de ese tamaño no mide el rendimiento de colocación masiva.

Para verificar el manejo de interrupciones sin consumir uso, ejecutá `python test_etapas.py` y `bash test-task.sh`. El primer ensayo sustituye al proveedor por un ejecutable simulado en una carpeta temporal. El segundo prueba el proceso de progreso y pausa de Java 8 sin abrir Prism.

## Ajustes

Reiniciá tanto el servidor como Minecraft tras reemplazar los JAR. Esta versión usa el canal obra6. Conservá la carpeta del mundo, la configuración y el historial. Si la marca actual corresponde a un proyecto que querés continuar, evitá volver a marcar A.

Pulsá O → Ajustes para configurar la generación. Las preferencias son locales y persistentes.

- **Calidad** cambia el esfuerzo solicitado a Codex entre bajo, medio y alto, sujeto al modelo que elijas. El valor inicial es Equilibrada.
- **Detalle** orienta al modelo sobre la cantidad de ornamentos. El valor inicial es Detallado.
- **Presupuesto** admite 512, 2048, 8192, 32768, 65536 o 131072 posiciones en la revisión terminada. Incluye las que se conservan. Un plano grande o una captura amplia pueden pausar el juego por verificación, guardado e iluminación. 
- **Terreno** se aplica al generar desde cero. Adaptar busca suelo firme debajo de la base hasta nueve bloques. Nivelar requiere Todo seguro y despeja hasta cuatro capas de tierra o piedra común en la huella de la base. Ignorar omite los apoyos automáticos. Ninguno anula la validación del servidor.
- **Revisión parcial** mantiene los componentes omitidos. **Completa** reemplaza todo lo diseñado y restaura los sobrantes. El terreno ajeno a la obra sigue protegido por la zona y el modo de reemplazo.
- **Vista del juego** empieza en No enviar. Si activás Automática, al pulsar Diseñar el cliente intenta capturar una vista del mundo antes del HUD y enviarla al modelo de Codex. Pueden aparecer jugadores, carteles u otras superposiciones. Una imagen pegada tiene prioridad. Si no querés enviar imágenes dejalo desactivado y no pegues fotos.

El generador usa coordenadas relativas a A y devuelve operaciones de arquitectura, sin ejecutar código generado. Hay paredes, pilares, líneas, techos a dos aguas, ventanas, torres, arcos, puentes, paletas, copias, simetrías, cortes, traslación y giro. El procedimiento automático de puente requiere dos extremos y funciona mejor entre orillas alineadas. La paleta incluye escaleras, losas, vallas, trampillas y paneles. Se excluyen puertas de dos bloques, inventarios y bloques no restaurables. El análisis de apoyo busca grupos de bloques contiguos por caras con suelo debajo. Puede advertir de diagonales o voladizos válidos y no comprueba física ni transitabilidad completa.

Para revisiones locales usá Parcial y dejá la vista automática apagada, sin foto. Escribí «giralo 90 grados», «giralo 180 grados» o «subí el techo dos bloques». El último ejemplo requiere un componente llamado techo. Las etiquetas se crean con el plano y se conservan al confirmar. Las obras previas se leen como un bloque lógico llamado obra. Si no se reconoce la orden local, se usa el modelo. Si el movimiento exacto choca o sale de la captura se rechaza. Los cambios locales se revisan y confirman igual que los generados. Un movimiento puede dejar huecos. Pedí ajustar también los soportes si hace falta.

## Primera prueba en la instalación de Lucas

1. Cerrá Minecraft completamente. Guardá y apagá el servidor con stop desde la consola. Volvé a arrancarlo con ~/projects/Obra/server/iniciar.sh y abrí en Prism la instancia «1.12.2 Forge». Entrá a localhost. La instalación local ya incluye el JAR en ambos lados y conserva la selección anterior.
2. Pulsá O (letra) o escribí /obra panel. La tecla se reasigna en Opciones → Controles → Obra. El panel lee la selección y consulta la cuenta local. Si Codex CLI ya está conectado con ChatGPT, vas a ver ChatGPT, el cupo informado y los modelos que se puedan consultar. Pulsá ChatGPT para actualizar. Si aparece Conectar, pulsalo para iniciar el acceso de Codex en el navegador de tu PC. No pegues claves ni códigos en Minecraft. Si no se abre, usá ~/.local/bin/codex login desde la terminal de CachyOS y volvé a abrir el panel.
3. Elegí Modelo automático o un modelo del catálogo de Codex. La lista se obtiene con model/list. No todos los modelos del sitio de ChatGPT están disponibles en Codex. Modelo automático usa la selección predeterminada de la CLI. El cupo corresponde a la cuenta de Codex. No mide avance del diseño. Pasá el cursor por las barras para ver los reinicios. Si no se puede obtener el uso, el panel lo indica. La sesión web de este chat no se sincroniza. Las solicitudes al modelo son efímeras y usan la captura actual y el diseño confirmado.
4. Para revisar tu construcción existente, conservá A. Para un proyecto nuevo, apuntá al suelo, pulsá O y luego A. B marca el extremo opcional. Se usa la mirada del servidor al hacer clic. A inicia otra cadena de revisiones y deja la construcción anterior sin deshacer desde la nueva selección. El panel pide una segunda pulsación si había bloques aplicados. Leer actualiza la captura. Sin selección, primero marcá A.
5. Elegí Solo aire o Todo seguro. El segundo permite sustituir terreno compatible. Se excluyen cofres, carteles, bloques con entidad, líquidos naturales, posiciones desconocidas y estados fuera de la paleta restaurable. Ambos modos admiten revisar los bloques propios. La elección queda en el servidor y cambia la versión de la captura.
6. Escribí, por ejemplo, «agregale una entrada de piedra con dos faroles de piedra luminosa». Pulsá Diseñar o Enter. Podés cerrar el panel con Esc. El HUD muestra el estado mientras jugás. La cuenta y el pedido quedan del lado cliente respecto del servidor de Minecraft. Codex recibe el texto, el terreno, las marcas y el diseño. Solo enviá información de mundos que estés autorizado a compartir con Codex.
7. Una propuesta válida devuelve el recuento de bloques a agregar, retirar y cambiar. Confirmar aplica esa revisión. Revisar vuelve a validar la última propuesta. Deshacer requiere dos pulsaciones en el panel. La confirmación compara la revisión vista con la que conserva el servidor. Si cambió el terreno, la operación puede abortarse. Evitá pararte dentro de la obra.
8. La pestaña HUD permite elegir entre fijo y automático. Las preferencias de modelo y HUD se guardan en config/obra-client.properties de la instancia. La cuenta y las credenciales las gestiona Codex CLI.

También podés usar /obra a, /obra b, /obra capturar, /obra aire, /obra todo, /obra pedir TEXTO, /obra ver, /obra confirmar, /obra deshacer, /obra estado, /obra recuperar, /obra hud y /obra cupo. Los comandos directos A y deshacer actúan inmediatamente. /obra recuperar revierte una aplicación parcial registrada si las posiciones siguen en uno de los estados previstos. Las propuestas pendientes se reemplazan al volver a pedir. No uses mensajes públicos para el pedido.

## Instalación en otro servidor Windows 10

1. Usá un servidor de prueba dedicado con Java 8 y Forge 1.12.2 build 14.23.5.2859. Hacé backup con el servidor apagado. En server.properties dejá online-mode=true y enable-rcon=false. Usá lista blanca. El jugador necesita creativo y autorización en la configuración de Obra. No necesita OP.
2. Copiá Obra.jar a C:\MC\mods y obra.properties.example a C:\MC\obra.properties. Quitá cualquier versión anterior de Obra del directorio mods. Iniciá Forge desde C:\MC o ajustá el directorio de trabajo.
3. Cambiá player por el UUID autenticado del jugador registrado en usercache.json. Cambiá world por la carpeta real del mundo y box por un directorio privado y exclusivo de ese servidor. Usá barras / en las rutas de propiedades. Configurá dim y zone con xmin,ymin,zmin,xmax,ymax,zmax inclusivos, sin espacios. El ejemplo es ilustrativo. No compartas box ni el mundo. El servidor solo admite un constructor y una selección activa. El historial e identidad se guardan en world/obra-<dim>. No copies esa identidad entre mundos.
4. Reiniciá Forge y conectate desde el cliente configurado a la dirección habitual del servidor. No necesitás editar el código, configurar SSH ni enviar datos de acceso al servidor. Una copia anterior de Obra sin el protocolo obra6 no sirve para el panel. Si el juego sigue abierto al cambiar el JAR, reinicialo.
5. Para otra instancia de Prism en CachyOS, instalá Python 3, Pillow y el CLI de Codex en ~/.local/bin/codex, configurá tu sesión y ejecutá ./instalar-cliente.sh "Nombre de instancia". Esto copia Obra.jar en los mods y pedir.py, arquitectura.py, etapas.py, vistas.py, proyecto.py, materiales.py y cupo.py en ~/.local/share/obra. El puente usa el ejecutable local, sin abrir una API de red. Usá un servidor de confianza.

## Alcance y pruebas

Panel de Minecraft con controles, estado, barras de uso y confirmación por recuento. La vista previa es una imagen fija y no hay holograma. Un pedido admite hasta 480 caracteres desde el panel. Por defecto 2048 posiciones por diseño. El máximo seleccionable es 131072. Separación máxima de 511 por eje horizontal. Con una marca se toman 16 bloques a cada lado y 10 debajo. Con dos se usa un margen de 3 a 6, ampliado en horizontal para giros cortos. La captura alcanza el techo autorizado en ambos casos. Todo queda recortado a la zona. El modelo recibe prismas comprimidos de ID y metadato 1.12.2, con indicación de desconocidos. El servidor valida el mundo, la dimensión, las posiciones y el estado anterior antes de escribir. Usa WorldServer en el hilo del servidor. El historial cubre los bloques editados directamente. No revierte física indirecta, entidades móviles, acciones de otros mods ni garantiza atomicidad ante un corte eléctrico. Conservá respaldos.

En CachyOS, desde este proyecto con las cachés de Prism locales, JDK con --release 8, Python 3, Java 8 de Prism, ASM 9.5, xz y unzip:

    bash test10.sh

La prueba grande usa un mundo aislado en build, cuatro sectores, 65536 bloques de piedra, retirada de 4096 y dos deshacer con comparación de capturas. BatchTest usa una grilla simulada para las pausas, cancelación, límites por paso, reinicio y conflictos. Las pruebas no miden la latencia de un servidor conectado ni la calidad de un modelo en vivo.

Lab usa WorldServer 1.12.2 con jugador simulado y terreno de agua y desnivel. Safety prueba errores de edición. WireTest comprueba serialización mediante Netty. test_profile y test_cupo usan respuestas simuladas. La prueba de conexión real entre las dos JVM y la visual del panel requieren abrir Prism y el servidor. Para diagnosticar la cuenta desde CachyOS usá python ~/.local/share/obra/cupo.py --profile. El resultado incluye el catálogo y cupo, sin correo ni credenciales. No distribuyas build/ ni server/.

## Texto y foto de referencia en Prism

Pulsá O, escribí un pedido o pegá texto con Ctrl+V. Para adjuntar una foto, copiá la imagen desde el navegador o una captura y usá Ctrl+V o + Foto. En CachyOS se usa wl-paste (paquete wl-clipboard) desde la sesión Wayland. Copiá los píxeles, no la ruta del archivo. Admite PNG y JPEG de hasta 24 MiB y 40 megapíxeles, con reducción a 1600 píxeles de lado mayor.

Hay una foto por pedido. Pasá el cursor sobre la miniatura para ampliarla. X la descarta. Podés acompañarla de texto o enviarla sola. Al cerrar el panel sin enviar se descarta el adjunto. Diseñar envía la imagen y el contexto a Codex mediante --image. Elegí un modelo con entrada de imágenes. La foto no viaja por el canal del servidor Minecraft. El archivo temporal se borra al finalizar la llamada. La aprobación de bloques sigue siendo manual.

bash photo-test.sh comprueba lectura del campo real de Minecraft 1.12.2, entrada simulada de portapapeles, miniatura, paso de la foto a una llamada simulada de Codex y limpieza.

## Corrección local para islas y diagnóstico

Con A en el aire y selección sin diseño, presupuesto de 8192 o superior, escribí en Minecraft `/obra pedir isla de prueba`. Esta frase exacta genera el ejemplo sin consultar a Codex ni usar imágenes. Requiere el espacio de una captura completa con una marca. La cascada usa agua dentro de vidrio, la vegetación usa hojas y flores y la aprobación sigue siendo manual. Una advertencia de falta de apoyo es normal para los islotes.

Los nuevos intentos de generación por etapas registran inicio, tiempos, fallos de compilación y cantidades validadas en `~/.local/share/obra/proyectos/*.log`. Para box se guardan número de argumentos, coordenadas relativas numéricas e ID:meta si es reconocible. No se vuelcan respuestas completas, fotos, tokens ni mensajes del proveedor. Se rota cada registro a .old.log al superar 128 KiB. Los borradores JSON son independientes. Probá con `python test_isla.py`.
