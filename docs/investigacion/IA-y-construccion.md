# IA, velocidad y calidad de las construcciones

Medido el 24/12/2026 con Claude Sonnet y pedidos reales, fuera del juego. Son pocas corridas: sirven para orientar, no como promedio.

## ¿Hace falta otra infraestructura?

No. Preparar el pedido, compilar, validar y dibujar la vista suma menos de 1 segundo. Todo lo demás es el modelo escribiendo. Un servidor propio, una base de datos o una cola no cambian ese tiempo. Lo que lo baja es que el modelo escriba menos y que no haya que repetir.

| | Antes | Ahora |
|---|---|---|
| Torre chica, sin errores | 37 a 40 s, 4.900 a 5.700 tokens | sin corrida comparable |
| Torre chica, con una orden mal escrita | 71 a 95 s, 9.800 a 20.500 tokens | 38 s, 4.900 a 5.100 tokens |
| Casa de dos pisos | sin medir | 26 s, 3.500 tokens |
| Instrucciones fijas | se pagaban enteras cada vez | unos 6.400 tokens salen de caché en las consultas siguientes |

En una partida real los diseños tardaban mucho más: 177, 271 y 366 s, con 21.000 tokens de entrada por consulta. Causas: el terreno iba como 841 baldosas casi iguales, y se jugaba con Máxima, Avanzado y Crítica. El mismo castillo sobre esa captura, ya con los cambios:

| Modelo y ajustes | Tiempo | Tokens de salida |
|---|---|---|
| Modelo por defecto de la cuenta, Máxima con Crítica | 261 s | 26.746 |
| Modelo por defecto de la cuenta, Equilibrada | 147 s | 14.770 |
| Sonnet, Equilibrada | 59 s | 7.821 |

**Recomendado: Sonnet y Equilibrada.** Dejá Máxima y Crítica para una obra puntual.

Qué se cambió:

- El terreno igual se junta en rectángulos, sin perder información. En un sitio plano pasó de 16.243 a 133 caracteres, y la consulta de 21.000 a 7.500 tokens de entrada.
- Con Máxima sólo la primera etapa razona al máximo.
- Automático usa Sonnet cuando va por Claude.
- Una orden rota ya no obliga a rehacer el diseño. Se pide sólo el reemplazo de esa línea: 3 a 4 s y unos 290 tokens.
- El error más común, escribir la caja completa en `roof`, `cuatroaguas` o `jardin`, se entiende igual y no gasta nada.
- Las instrucciones y el catálogo van en un bloque fijo que el proveedor reutiliza.
- El relieve de las fachadas lo calcula `relieve.py`. Antes eran decenas de órdenes o una pared plana.

Haiku no conviene como opción rápida: en la torre tardó 95 s y escribió 20.500 tokens. Limitar el razonamiento por variable de entorno no cambió nada.

## ¿Uno o varios agentes?

Mismo pedido: una aldea con torre, casa y mercado unidos por senderos.

| | Tiempo | Tokens de salida | Resultado |
|---|---|---|---|
| Un agente | 53,6 s | 6.821 | Senderos unidos, conjunto coherente |
| Planificador y tres constructores en paralelo | 42,8 s | 14.983 | Senderos cortados, torre baja, estilos que no combinan |

Una corrida de cada uno. Se gana un 20 % de tiempo y se gasta 2,2 veces más. Coincide con lo publicado: [repartir una tarea muy acoplada gastó 45 a 50 % más](https://techstrong.ai/features/the-multi-agent-token-tax-why-splitting-work-across-models-can-cost-more/) y [duplicó el costo en otro estudio](https://arxiv.org/pdf/2610.01451). Varios agentes rinden cuando las partes son independientes. En una obra, las partes se miran entre sí. Queda un agente. Se podría revisar para barrios de decenas de edificios separados.

## Cómo lo hacen otros

| Proyecto | Cómo | Qué tomamos |
|---|---|---|
| [BuilderGPT](https://github.com/CubeGPT/BuilderGPT) y [MC-Bench](https://github.com/mc-bench/mc-bench-backend) | El modelo escribe JavaScript con `safeFill` y `safeSetBlock` | Planificar antes de escribir. No tomamos ejecutar código ajeno |
| [minecraft-ai-builder](https://github.com/xhmzlzg/minecraft-ai-builder) | Operaciones en JSON. Borró sus plantillas de edificios | Dibujar media obra y usar `mirror` |
| [T2BM](https://arxiv.org/abs/2406.08751) | Refina el pedido, formato intermedio y reparación | Reparar los errores típicos sin volver a preguntar |

## Construir con profundidad

Lo que repiten las guías y ya está en las instrucciones:

- **Profundidad**: aleros, base con escalones, puerta hundida y pocas superficies planas ([Minecraft.net](https://www.minecraft.net/en-us/article/make-your-houses-better)). Ventanas metidas en la pared con marco ([Sportskeeda](https://sportskeeda.com/minecraft/4-best-ways-add-depth-minecraft-build)).
- **Cubiertas**: ancho impar si hay algo centrado. Con más de 15 × 15, varios techos ([Minecraft Wiki](https://minecraft.wiki/w/Tutorial%3ARoof_construction_guidelines)).
- **Degradados**: ordenar por claridad, no saltear tonos, evitar franjas horizontales y ruido al azar ([WesterosCraft](https://westeroscraft.com/docs/building/fundamentals/gradients), [Conquest Reforged](https://conquestreforged.com/guides/gradients)).

`relieve` agrega por fuera de cada pared zócalo, pilastras, alféizares, dinteles y cornisa. No tapa puertas ni pisa bloques ajenos. En `fachada` es automático salvo con detalle Básico o estilo Libre.

## Que las construcciones sean coherentes

Dibujamos y medimos seis diseños hechos jugando. Nada flotaba. Lo que fallaba era otra cosa:

| Problema | Causa | Arreglo |
|---|---|---|
| El castillo oscuro no se leía | Pared, estructura y techo con claridad 23 a 43 sobre 255 | `relieve.contrast` y `roofing` eligen el rol que se distingue de la pared. La guía de la IA trae una tabla de claridad |
| Manchas sueltas de otro color | El desgaste mezclaba vecinos muy distintos, por ejemplo roble oscuro con abeto | `texturas.RAMPS` sólo mezcla tonos a 20 puntos o menos |
| Casa, catedral y templo salían iguales | Un "estudio" al azar imponía techo y materiales por encima del pedido | `taller.BRIEFS` ahora sugiere sólo cómo repartir las masas |
| Ladrillo del Nether en casi todo | El estilo gótico y el oriental lo traían en techo, bordes y losas | Estilo `infernal` aparte. Los demás no lo usan |
| Un adorno mal ubicado tiraba abajo el diseño | El error no decía qué orden era | Se vuelve a pedir sólo esa orden. Si tampoco entra se omite y el plano lo avisa |
| Pisos y ventanas que no coincidían entre alas | La IA calculaba cada pared por separado | Orden `volumen`: la IA dice qué masas hay y `volumen.py` resuelve el resto |
| Árboles gigantes cuadrados | La IA los armaba con más de 100 cajas | `arbol` llega a 60 de alto, con raíces, ramas y copas irregulares |
| El plano no mostraba el detalle | Escaleras, losas y vidrios se dibujaban como cubos | `vistas.py` dibuja la forma real, con sombra |

En qué nos basamos:

- **Las reglas van en el compilador, la IA decide la idea.** [Müller y otros, 2006](https://www.doi.org/10.1145/1141911.1141931) resuelven la coherencia de un edificio con dos reglas: líneas compartidas, para que pisos y ventanas coincidan entre volúmenes, y oclusión, para no poner una ventana donde se cruzan dos. `volumen.py` hace las dos. [ProxyBuild, 2026](https://arxiv.org/abs/2609.23386) llega a lo mismo: el modelo define estilo y atributos, y un programa con reglas fijas coloca las piezas.
- **Explicar mejor rinde más que revisar más veces.** En [LMBuild, 2026](https://arxiv.org/html/2610.04292v1) tres rondas de revisión mejoraron cerca de 2 %, y describir bien lo que se pide entre 10 y 12 puntos en las partes funcionales. Por eso la crítica sigue apagada por defecto.
- **Un conjunto tiene que parecer uno solo.** Es una de las preguntas del jurado de [GDMC](https://arxiv.org/abs/2103.14950): si todo parece del mismo lugar, con variación justa y sin nada que desentone. También pregunta si se puede caminar a todos lados.
- **La profundidad tiene que servir a la estructura.** [WesterosCraft](https://westeroscraft.com/docs/building/fundamentals/exteriors) advierte contra sumar capas porque sí, y pide alero en casi todos los techos.

`test_volumen.py` arma 400 edificios al azar y comprueba que nada flote y que se pueda caminar desde la calle hasta cada piso.

Cuatro pedidos reales con Sonnet y Equilibrada, sin crítica, sobre un terreno ya capturado: castillo medieval 35 s, castillo del infierno 40 s, templo japonés 52 s, catedral 52 s, de 4.390 a 6.870 tokens de salida y de una a tres consultas. Una corrida de cada uno.

## Croquis: de 35-52 segundos a 3

Medimos en qué se iba el tiempo de un pedido con Sonnet:

| Parte | Segundos |
|---|---|
| Arrancar el programa y primer dato | 1,5 |
| **Razonar, casi todo sobre coordenadas** | **28** |
| Escribir las órdenes | 4,5 |
| Compilar y dibujar | menos de 1 |

El CLI no deja apagar el razonamiento: probamos `MAX_THINKING_TOKENS=0` y `alwaysThinkingEnabled=false` y siguió igual. Entonces sacamos el motivo para razonar. En el croquis la IA sólo dice qué partes hay y cómo se relacionan ("torre al noreste de la nave"). `croquis.py` calcula posiciones, achica hasta que entre, esquiva obstáculos y orienta la entrada hacia el jugador.

| Pedido (Sonnet, Equilibrada, una corrida) | Antes | Croquis |
|---|---|---|
| Castillo medieval | 35 s · 4.390 tokens | 3 s · 205 |
| Catedral gótica | 52 s · 6.870 tokens | 3 s · 185 |
| Casa de campo con biblioteca | sin medir | 3 s · 187 |
| Barco pirata (no es un edificio) | sin medir | 67 s · 8.589, camino completo |

Con el croquis, Haiku 5.5 tardó 9 s y razonó de más. Conviene Sonnet.

Cuándo no se usa: con foto, al modificar algo existente, con calidad Máxima, con estilo Libre o si lo pedido no es un edificio. Si algo falla sigue el camino completo, sin avisos raros. Si el pedido suma algo que el croquis no cubre, se hace una segunda consulta sólo por eso.

Es la misma idea de [SpatialGrammar](https://arxiv.org/abs/2604.27555) (los modelos razonan mal sobre coordenadas, conviene un lenguaje que se compila) y [HDSL](https://arxiv.org/abs/2606.09738) (posiciones relativas al padre).

### Otros métodos que miramos

| Método | Licencia | Por qué no |
|---|---|---|
| [MCVoxelAI](https://github.com/ChthollySeniorious1105/MCVoxelAI), difusión de vóxeles | MIT | Sus autores abandonaron la difusión para la estructura y pasaron a un compilador, como acá |
| [Dream Cubed](https://arxiv.org/html/2604.22847), difusión entrenada con mapas | Artículo | El propio artículo señala la velocidad como barrera. No es editable por partes |
| [TRELLIS](https://github.com/microsoft/TRELLIS), texto a 3D | MIT | Hace una malla, no pisos, puertas ni escaleras. Pide placa de video. Serviría para estatuas |
| [difforge](https://github.com/Gannon44/difforge) | Sin licencia | Cubos de 32, y sin licencia no se puede reutilizar |
| [BuilderGPT](https://github.com/CyniaAI/BuilderGPT) | Apache 2.0 | Pide al modelo cada bloque, que es lo lento |
| [GDPC](https://github.com/avdstaaij/gdpc) | MIT | Buena biblioteca, pero para versiones nuevas del juego |

## Interiores y escaleras

**Por qué había que saltar.** Tres causas, las tres nuestras: la IA dibujaba escalones con bloques enteros, la escalera caracol elegía mal por dónde salir en algunos pisos, y en terreno con lomas la puerta quedaba alta sin escalones. La prueba lo tapaba porque permitía saltar.

- `interior.steps` convierte en escaleras toda subida hecha con bloques enteros. Respeta escalones sueltos y pendientes anchas.
- Orden `escalera`: tramo recto que abre solo el hueco del piso de arriba.
- `volumen.core` sólo acepta una salida que dé a la parte grande del ambiente.
- La puerta baja escalones hasta el suelo.

**Muebles.** `interior.furnish` los pone sin gastar tokens, con las reglas de [Merrell y otros, 2011](https://graphics.stanford.edu/projects/furniture/): contra la pared, espacio libre delante y circulación conectada. Nada alto tapa una ventana. El uso sale del nombre del volumen y del piso, o de la orden `interior`. Quedan en una pieza aparte (`casa_int`) para poder sacarlos. Con detalle Básico no hay muebles.

**Camas.** Son reales y rojas. Guardan datos propios, así que el mod acepta sólo la roja, que se puede restaurar igual. En el Nether y el End no se ponen porque explotan.
