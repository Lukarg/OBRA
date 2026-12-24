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
