# Construcciones grandes en Obra para Java 1.12.2
Investigación técnica y ensayo local sobre Obra 0.5.2 · 19 de diciembre de 2026

## Resultado práctico

Una estructura de 10.568 bloques se puede representar con 24 órdenes en el formato que ya entiende Obra. Al volver a editarla, Obra transmite una representación espacial de 30.749 caracteres del sitio. La siguiente mejora con mayor respaldo experimental es conservar las piezas repetibles con sus transformaciones después de confirmar. Así se podría enviar un índice del edificio y los detalles de la pieza que se va a cambiar. El servidor debe seguir verificando los bloques reales.

## Qué hace cada proyecto

| Proyecto | Mecanismo documentado | Aplicación propuesta en Obra |
|---|---|---|
| [Sightbuild](https://github.com/Milopadma/sightbuild) | Contexto de terreno de 15×15, plano compacto, primitivas arquitectónicas, presupuesto configurable hasta 4.096 bloques y progreso por streaming. | Corregir orientación, techos y apoyos por reglas geométricas. Su límite público queda por debajo del de Obra. |
| [Evaluador de Sightbuild](https://raw.githubusercontent.com/Milopadma/sightbuild/main/src/test/java/com/sightbuild/eval/VoxelScorer.java) | Evalúa casos específicos. Entre otros, comprueba cruces transitables, apoyos, acceso a torres, altura de torretas y contraste de materiales. | Ejecutar comprobaciones locales antes de volver a consultar al modelo. Distinguir errores de seguridad, funcionalidad y estilo. |
| [APT](https://arxiv.org/html/2411.17255v1) | Separa la distribución espacial, las dimensiones y la secuencia de construcción de la generación de la geometría. | Fijar el plano de planta, las cotas y los puntos de unión antes de detallar. |
| [Minecraft CityGen](https://github.com/chengmarc/minecraft-citygen) | Admite edificios con planta baja, sección intermedia apilable y remate. | Reutilizar una planta o tramo de muralla con excepciones por instancia. |
| [GDMC Settlement Generator](https://github.com/WiktorBor/Minecraft-Procedural-Settlement-Generation-Project) | Traza distritos, caminos y parcelas sobre un mapa de ocupación y aplica reglas de construcción. | En un castillo, reservar patio, circulación y accesos antes de generar recintos. |
| [mcbuild](https://github.com/harrynull/mcbuild) | Permite congelar el exterior de una región y revisar renders de varias vistas, cortes y plantas. | Editar solo la torre oeste y revisar su unión con la muralla. Limitar la revisión visual a cambios de forma importantes. |
| [Dream-Cubed](https://arxiv.org/html/2604.22847v1) | Genera regiones mayores que la ventana de entrenamiento con celdas de 32³ superpuestas que fijan los bloques ya generados en el borde. | Adaptar la idea de bordes compartidos al generador de Obra. El trabajo original utiliza modelos de difusión especializados. |
| [FastAsyncWorldEdit](https://github.com/IntellectualSites/FastAsyncWorldEdit) | Agrupa escritura por secciones de chunks y separa trabajo asíncrono de ciertas tareas del hilo principal. | Preparar diferencias fuera del hilo del mundo y aplicar lotes acotados en Forge 1.12.2. La compatibilidad directa del plugin moderno con ese entorno no se presupone. |

El [autor de Sightbuild](https://www.reddit.com/r/ClaudeAI/comments/1y8arm9/im_pretty_mid_at_building_in_minecraft_and_hate/) explica que utilizó simulación y renderizado fuera del juego para ajustar la generación. Su [programa de evaluación](https://raw.githubusercontent.com/Milopadma/sightbuild/main/src/test/java/com/sightbuild/eval/EvalRunner.java) permite repetir experimentos y volver a puntuar resultados. Esas pruebas no demuestran que cada pedido en vivo pase por una revisión visual automática. El README publica una muestra por modelo de aproximadamente 3, 3,5 y 7 minutos para una casa con torreta. No es una comparación controlada con Codex.

## Ensayo reproducible

Se usó el compilador de Obra 0.5.2 con suelo plano simulado. El edificio de prueba mide 31×31×32, tiene ocho pisos y 160 vanos. Es una prueba de repetición de fachadas y forjados. No evalúa diseño habitable, circulación, estética ni generación de texto. Se comprobó igualdad exacta del plano, incluyendo etiquetas.

| Variante | Órdenes | Caracteres JSON de las órdenes | Mínimo de respuestas con 64 órdenes por etapa |
|---|---:|---:|---:|
| Describir ocho pisos | 184 | 7.507 | 3 |
| Describir uno y copiarlo siete veces | 24 | 926 | 1 |

La reducción del 87,7 % corresponde únicamente al listado de órdenes. Las instrucciones fijas de cada llamada ocupaban 4.765 caracteres. El contexto del sitio pasó de 148 caracteres vacío a 30.749 con el edificio. Los caracteres no equivalen a tokens facturados ni a segundos. El archivo resultado.txt contiene las medianas locales de cinco ejecuciones. Para repetir, descomprimí el paquete y ejecutá `python3 investigacion/prueba_modulos.py` desde su raíz. No usa red, cuenta ni servidor.

## Qué cambiar primero

1. **Persistir el plano modular.** Identificar cada instancia por separado. Mantener plantilla, giro, desplazamiento, paleta y cambios individuales. Conservar una instantánea de bloques como respaldo y fuente para deshacer. Si ya hay modificaciones manuales, verificar las diferencias antes de regenerar.
2. **Planificar por conexiones.** Cada pieza necesita volumen reservado, orientación, entradas y alturas. Las escaleras y puertas que enlazan módulos distintos son responsabilidad del plano general. La imagen de referencia guía el estilo. Las cotas mandan en el encaje.
3. **Enviar contexto selectivo.** Sustituir la lista acumulativa de etapas por un índice global compacto, la zona activa y sus vecinos. Congelar lo que no se pidió modificar. Guardar juntos el resultado y la versión exacta de cada dependencia.
4. **Validar en local.** Comprobar pasos de dos bloques de altura, acceso desde el suelo, choques, apoyos y continuidad. Si falla un enlace, devolver al modelo solo ese caso con coordenadas relativas. Usar renders opcionales antes de confirmar.
5. **Escalar el servidor.** Separar el tamaño total del proyecto de los límites de cada edición. Antes de escribir, comprobar identidad, permisos, carga y estado anterior. Mantener un diario de la operación completa, revalidar cada lote, detenerse ante conflicto y revertir solo cambios propios. Medir la duración por tick para adaptar el trabajo. Mantener el consentimiento explícito del jugador.

Actualmente, con una sola marca, Obra lee un ancho y fondo de 33 bloques y hasta 32 por encima de A. Aumentar solo el presupuesto no permite una fachada de 100. Para una obra de 96×64, un ejemplo sería dividirla en seis sectores útiles de 32×32 con márgenes adicionales de lectura y un único propietario por bloque. Esto requiere cambios en captura, historial y validación. No está implementado en la versión analizada.

## Cómo verificar la mejora

Repetir tres tipos de pruebas con el mismo modelo y ajustes. Una torre con plantas iguales mide reutilización. Un castillo en pendiente mide compatibilidad entre módulos. Una corrección de una sola ventana mide edición localizada. Registrar tiempo de la primera respuesta y del proyecto, peticiones, tokens si se informan, tamaño del contexto, bloques cambiados fuera del objetivo, tiempo de servidor por tick y restauración exacta al deshacer.
