# OBRA Estudio 3.2.0

## Velocidad

| Trabajo en el laboratorio de Forge, 512 × 512 | 3.1.2-dev | 3.2.0 |
|---|---|---|
| Vaciar | 17,1 s de trabajo | 0,5 a 0,6 s |
| Aplicar una muralla de 220.000 posiciones | 347 ticks | 50 a 68 ticks |
| Deshacer 262.144 posiciones de piso | 816 ticks | 63 a 78 ticks |

El mundo de Minecraft sólo admite cambios desde el hilo del servidor. `Cores.each` reparte chunks distintos entre los núcleos **dentro del tick, con ese hilo esperando**, y lo demás (cofres, entidades, luz, paquetes) sigue en serie. `Cores.budget` da a cada trabajo lo que queda libre del tick, entre 4 y 32 ms.

La luz del vaciado se calcula al final en `Glow`. `bash pruebas/forge-lab.sh -2` hace ocho cortes de dos maneras, bloque por bloque con el juego y por chunks, y exige bloques, alturas y luz idénticos. En un terreno que hay que leer del disco o generar, eso es lo que más tarda.

## Ajustes de la IA

Calidad elige el esfuerzo del modelo (bajo, medio o alto). Detalle, Desniveles, Al editar, Revisar y Estilo se agregan al pedido. En **Rápida**, y siempre para convertir cajas en casas, responde el puente de Python si está instalado. Los pedidos con materiales o construcciones que conservar van siempre por las herramientas.

**Pausar** guarda en memoria el edificio a medio dibujar. **Retomar** con el mismo pedido y la misma marca A sigue desde ahí. Si cambiaste el texto empieza un pedido nuevo. Se pierde al cerrar el juego y no cubre murallas ni interiores.

En **Vaciar**, hacé clic en Ancho o Largo y escribí entre 1 y 512. Enter acepta, Tab pasa al otro campo y Esc cancela. El vaciado normal incluye Y=6 y conserva Y=5 y la bedrock. En **Ajustes → Pantalla → Colores** elegí el tono y arrastrá en el recuadro para ajustar la saturación y el brillo del tema.

«Retirá los muros interiores» propone retirar las piezas llamadas muro_1, muro_2 y similares. Revisá el plano antes de confirmar.

## Construir en un perímetro ya excavado

Conservá A y B o el recorte de **Vaciar**. Abrí **O** y escribí en la barra del pedido. En una pantalla angosta también podés escribir en **Selección**. Cada propuesta se puede revisar antes de confirmar. **Tab** oculta o recupera los paneles. La cruz del inspector vuelve a la barra de herramientas y conserva el texto. **Ctrl+K** abre la búsqueda y mantener **V** abre la rueda. Mové el cursor hacia una herramienta y soltá para elegir. Para asignarle su propia tecla o botón de mouse, buscá **Obra - Rueda de herramientas** en los controles de Minecraft.

En **Ajustes → Pantalla** elegís el tema claro u oscuro y el acento azul, verde o violeta. Se guardan por instancia y se aplican también al HUD.

| Pedido de ejemplo | Qué cambia |
|---|---|
| «Nivelá el piso del perímetro» | Recorta puntas de terreno y completa huecos a la altura medida. Mantiene el revestimiento. |
| «Nivelá el terreno exterior» | Suaviza la ladera natural por fuera del pozo, dentro del margen autorizado. El ajuste exterior está deshabilitado en el Nether. |
| «Hacé un piso japonés» | Recorre todo el interior con una trama adaptada al borde. Las islas excluidas de una figura libre quedan intactas. |
| «Piso de obsidiana en Y=32» | Usa la cota explícita. La cota elegida pasa a ser el origen de los pedidos siguientes. |
| «Construí una estación con cuatro hangares y vías al norte» | El agente diseña piezas con nombre. Puede trabajar en el centro o en la posición que indiques. |
| «Diseñá el piso y las paredes» | El agente recibe las herramientas de ambos sectores en el mismo pedido. |
| «Subí el techo dos bloques» | Mueve la pieza llamada techo. Si solo hay una pieza, «giralo 90 grados» gira esa pieza alrededor de su centro. |
| «Retirá el obelisco» | Si la pieza se llama obelisco, la retira sin volver a generar el piso. |
| «Retirá la muralla» | Revierte la pared y su ladera conservando el resto del proyecto. |

Un pedido como «reemplazá el 77 con otra cosa» se interpreta como un letrero de la pared. Si OBRA reconoce dos sietes dibujados con cuatro trazos consecutivos, propone un rombo en sus repeticiones sin llamar a la cuenta. La edición conserva el volumen, el piso y los paños con diseños individuales. Para otros dibujos numéricos el agente puede reemplazar un rango de trazos de la composición actual. Para indicar un material usá el formato de bloque con metadatos, por ejemplo `77:0`.

**Todo** queda seleccionado al marcar un sitio nuevo. Permite sustituir bloques comunes, abrir espacios y retirar sobrantes. «Solo aire» limita ese pedido y sitúa un revestimiento sobre la superficie. El selector en **Selección** permite mantener esa preferencia. «Conservá el agua», «sin tocar la madera», «respetá las construcciones» y «excepto 35:7» son ejemplos de excepciones por pedido. Las reglas reconocen familias frecuentes y estados numéricos de 1.12.2. Revisá el holograma si la restricción es más específica. El servidor excluye bedrock, estados desconocidos, datos de entidad de bloque y mecanismos protegidos.

**Retirar obra** propone retirar paredes, piso, piezas y ajustes de ladera. Requiere revisión. **Deshacer** revierte la última revisión confirmada. **Vaciar** es una operación independiente de excavación y sigue siendo irreversible.

### Editar con Piezas

Las construcciones interiores tienen nombres. Abrí **Piezas** y elegí una para moverla, rotarla, copiarla, espejarla, cambiar su material o borrarla. En este panel **Todo** selecciona las piezas del interior y deja fuera el piso y la muralla. La edición manual usa el límite de 131 072 posiciones. Un movimiento que sale del contorno o choca con una pieza existente se cancela entero.

Los botones de edición directa aplican el cambio y habilitan Deshacer. Con **Rueda** o con una herramienta en la mano, esperá el holograma, confirmá con clic derecho y soltá con clic izquierdo. **Formas** permite agregar volúmenes y líneas. En **Archivos** podés colocar esquemas y guardar una pieza en la carpeta local de esquemas. Una vista de la misma selección puede reutilizar la lectura del terreno durante diez segundos. El servidor vuelve a comprobar las posiciones antes de escribir.

Los movimientos simples por texto reconocen el nombre de la pieza, las cuatro direcciones cardinales, arriba, abajo y giros de 90, 180 o 270 grados. Probá «Mové el arco 6 bloques al norte». Si hay varios nombres posibles, indicá el que aparece en **Piezas**. Estos pedidos muestran una revisión y se resuelven en Java.

### Cómo se mide y se dibuja el interior

Se usa la altura de la superficie sólida más frecuente en el recorte, descartando vegetación y evitando que una torre aislada desplace el piso. Si menos de un tercio de las columnas coincide en una altura se usa la base detectada del corte. La bedrock queda debajo del piso. En el Nether la captura de construcción llega a Y=122. El centro es el punto medio de los límites, sobre una columna de la máscara. En un dibujo cóncavo se elige la más cercana con espacio interior.

El mod resuelve localmente los pisos de material simple, tramas conocidas y nivelaciones habituales. Para diseños especiales, pedidos con foto y construcciones libres, el agente consulta la cota, los límites, muestras del terreno, la mira relativa y las cajas de piezas previas. La máscara completa queda entre el mod y la herramienta local. La IA opera con coordenadas relativas, con el centro del piso en **0, 0, 0** y la primera capa libre en **Y relativa 1**.

- **floor** genera un revestimiento con hasta seis materiales y permite ajustar su altura y escala. Hay ocho tramas, incluida una lisa.
- **shape** dibuja cajas, cascarones, esferas, cúpulas, cilindros, aros, conos, pirámides, techos y líneas. Admite repeticiones y vaciados con un guion. **remove** retira piezas por nombre. **walls** se habilita al pedir también la pared.
- **preview** ofrece planta, frente y lateral de la geometría. **stage** entrega el borrador al servidor, que lo vuelve a compilar usando su propia captura y genera el holograma de cambios efectivos.
- El límite de la selección es 512 × 512. En el interior se admiten 512 operaciones, 128 por lote, hasta 12 millones de posiciones de cálculo y seis millones de posiciones de proyecto por revisión. En una selección común de edificios se conserva el límite de 131 072 posiciones.

Una nueva captura reconoce las celdas que cambiaron desde la revisión previa como terreno actual. Los cambios ajenos a la nueva propuesta quedan fuera del conjunto que se escribe. Si cambia un bloque que sí se va a editar tras la captura, el servidor comprueba el conflicto antes de escribir. La vegetación y la tierra admiten los cambios naturales descritos abajo.

## Recuperación ante un cierre del agente

Desde 3.1.1, el agente guarda un borrador temporal por pedido. Si termina sin entregar o falla después de dibujar, OBRA intenta validar ese borrador y mostrarlo en Revisar. **Respaldo · Borrador parcial** requiere confirmación manual incluso con Auto. Revisá que esté completo. Si el agente nunca produjo geometría válida, no hay nada que recuperar. El borrador temporal se elimina al terminar la llamada. Cerrar Minecraft no guarda este borrador para otra sesión.

La sesión permite 64 llamadas de trabajo y reserva hasta ocho vistas y la entrega final. En el registro del cliente, `event=agent` distingue la salida del proceso del resultado de OBRA. Los códigos 31–38 indican, en orden, tiempo agotado, error de proceso, falta de diseño, operación rechazada, lote excesivo, MCP sin iniciar, herramientas sin usar o plano demasiado grande. Se registra si se recuperó un borrador. El registro omite el pedido y el contenido del agente.

## Recorrido de un pedido

1. Studio administra el editor y todos sus paneles, la rueda y la búsqueda. Panel aporta los controles compartidos. Workshop vincula selección, propuesta y sesión. Forge obtiene el terreno en el servidor.
2. DesignTask resuelve las casas de prueba, giros y ciertos retoques sin llamar a la cuenta. Providers comprueba la sesión de la CLI elegida y elimina las variables de claves de API indicadas en el código. El inicio de sesión y la facturación dependen del proveedor.
3. StudioAgent inicia la CLI y configura un subproceso Java StudioMcp por entrada y salida estándar. El pedido, los datos de terreno que consulta el agente y la imagen si se adjunta pueden enviarse al proveedor elegido. Las credenciales permanecen en el cliente. El servidor remoto sólo trata con el mod de Forge.
4. Para murallas, inspect resume el contorno en 32 sectores. compose define estilo y composición. paint y extrude modifican el paño. Composition ofrece tres familias de partida con variación de semilla. Para edificios, ModelDraft genera volúmenes con nombre y admite transformar una pieza. El agente trabaja con operaciones geométricas y el mod calcula bloques y metadatos.
5. preview devuelve PNG de muestra de material y profundidad o vistas ortográficas. stage exige revisar la última versión y entrega una propuesta. Los límites son 24 llamadas y tres vistas por sesión, cuatro para interiores. La CLI dispone de 15 minutos y el servidor conserva la captura durante 20. Son renders del borrador. Falta comprobar la revisión visual del mundo ya colocado.
6. El servidor valida y prepara los cambios. En modo manual se revisa el holograma. Auto consume una autorización de cliente para enviar Confirmar una sola vez tras comparar sesión, dimensión, selección, opciones y límites. Los permisos efectivos del servidor siguen siendo los de obra.properties. La unidad de deshacer es la propuesta completa.

## Qué cambió en Confirmar

En Minecraft 1.12.2 quitar un tronco puede cambiar una hoja de `18:0` a `18:8` en medio del pegado. El bit 8 activa la comprobación de caída. La especie y el carácter permanente de la hoja siguen iguales. OBRA comprueba esas diferencias durante la revisión, al pegar, al verificar, al deshacer y al recuperar.

- **Antes de pegar**, la corrección de terreno en `.terrain` guarda los cambios naturales compatibles que ocurrieron desde la captura. Si una planta de dos bloques desapareció, se comprueban ambas mitades. Se conservan los cambios de césped, tierra común y micelio al repintar la muralla.
- **Al pegar**, el estado guardado antes de empezar queda fijo. El servidor admite cambios de vegetación concretos, como la marca de las hojas, la caída de hojas naturales, la edad de la caña y los brotes, la orientación de las enredaderas o la desaparición de nieve fina. No se cambia la regla global de ticks. Una hoja permanente que desaparece, una especie distinta, una construcción, un inventario o una posición ilegible siguen siendo conflictos. El modo Solo aire mantiene su restricción.
- **Al deshacer o recuperar**, se verifica el resultado por tandas. Si el recorte afecta árboles, `.leaves` recuerda las hojas cercanas en la zona habilitada. En esas posiciones vecinas solo se puede revertir la marca de caída si la hoja original todavía está. Una hoja vecina ausente no se vuelve a crear. Los cambios manuales detectados en la sesión se respetan. Después de reiniciar, el origen de cambios naturales idénticos a los hechos por un jugador no siempre se puede distinguir.
- **Historial.** Los trazos se asocian a la revisión de la muralla. Si pintaste antes, construiste y después volviste a pintar, los tres pasos se deshacen en el orden inverso. Al finalizar una operación de pegado, el registro incluye los contadores refreshed, natural, settled y leaf_flags. Cuentan estados actualizados antes del pegado, diferencias toleradas, correcciones finales y marcas vecinas restauradas.

Si un conflicto real interrumpe la escritura, conservá la carpeta del mundo completa y usá **Recuperar** o `/obra recuperar` antes de continuar. El diario de recuperación limita las correcciones al tramo registrado. La vista previa se conserva ante un conflicto previo a la primera escritura.

### Volver a un plano guardado

Conservá la selección. Al abrir **O**, esperá a que aparezca «Propuesta disponible». Entrá en **Selección → Revisar** o escribí `/obra ver`. Aparece el holograma tras la comprobación del servidor. Revisar una propuesta guardada no realiza otra generación ni coloca bloques. Usá **Confirmar** para aplicar y **Deshacer** para restaurar.

## Verificación reproducible

Desde la raíz ejecutá `bash verificar.sh`. La batería incluye pruebas históricas en Python, Java 8 y un laboratorio de Forge en memoria. Para aislar fallos usá `bash pruebas/unidad.sh GrassTest`, y repetí con WallTickTest, WallTxTest, CompositionTest, ModelTest o McpTest. `bash pruebas/panel.sh` simula entradas y medidas tipográficas. `bash pruebas/cliente.sh pruebas/cliente/editor.txt` requiere un entorno gráfico operativo.

Probá sobre una copia del mismo pozo. Restaurá el punto inicial entre diseños. Pedí primero una estación de ciencia ficción con hangares asimétricos, después una fortaleza gótica con rosetones y finalmente un templo japonés con galerías y aleros escalonados. Compará silueta, distribución de accesos, ritmo y relieve con una misma paleta. Pedí un cambio de pilares limitado a un paño y comprobá que el resto permanezca idéntico. Verificá espacio libre, protecciones y restauración al deshacer.

## Pendientes de esta rama

- Validar gráficos, entrada y visor en Prism, la comunicación real con cada CLI y la conexión a Windows. Las simulaciones de CLI no miden calidad, tiempo ni consumo reales.
- Implementar etapas autónomas con inspección después de escribir, adaptación ante obstáculos y un historial agrupado. Hoy hay una sola entrega por pedido. Un conflicto real puede exigir intervención.
- Completar la migración de los generadores especializados de Taller, en particular interiores e islas. Cajas a edificios usa el puente. El generador geométrico de Estudio no garantiza los mismos resultados.
