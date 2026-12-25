# OBRA Estudio 3.0.1-dev

## Recorrido de un pedido

1. Studio administra el inspector, la rueda y la búsqueda. Panel conserva los diálogos de edición detallada. Workshop vincula selección, propuesta y sesión. Forge obtiene el terreno en el servidor.
2. DesignTask resuelve las casas de prueba, giros y ciertos retoques sin llamar a la cuenta. Providers comprueba la sesión de la CLI elegida y elimina las variables de claves de API indicadas en el código. El inicio de sesión y la facturación dependen del proveedor.
3. StudioAgent inicia la CLI y configura un subproceso Java StudioMcp por entrada y salida estándar. El pedido, los datos de terreno que consulta el agente y la imagen si se adjunta pueden enviarse al proveedor elegido. Las credenciales permanecen en el cliente. El servidor remoto sólo trata con el mod de Forge.
4. Para murallas, inspect resume el contorno en 32 sectores. compose define estilo y composición. paint y extrude modifican el paño. Composition ofrece tres familias de partida con variación de semilla. Para edificios, ModelDraft genera volúmenes con nombre y admite transformar una pieza. El agente trabaja con operaciones geométricas y el mod calcula bloques y metadatos.
5. preview devuelve PNG de muestra de material y profundidad o vistas ortográficas. stage exige revisar la última versión y entrega una propuesta. Los límites son 24 llamadas y tres vistas por sesión, con 15 minutos para la CLI. Son renders del borrador. Falta comprobar la revisión visual del mundo ya colocado.
6. El servidor valida y prepara los cambios. En modo manual se revisa el holograma. Auto consume una autorización de cliente para enviar Confirmar una sola vez tras comparar sesión, dimensión, selección, opciones y límites. Los permisos efectivos del servidor siguen siendo los de obra.properties. La unidad de deshacer es la propuesta completa.

## Qué cambió en Confirmar

En Minecraft 1.12.2 quitar un tronco puede cambiar una hoja de `18:0` a `18:8` en medio del pegado. El bit 8 activa la comprobación de caída. La especie y el carácter permanente de la hoja siguen iguales. OBRA comprueba esas diferencias durante la revisión, al pegar, al verificar, al deshacer y al recuperar.

- **Antes de pegar**, la corrección de terreno en `.terrain` guarda los cambios naturales compatibles que ocurrieron desde la captura. Si una planta de dos bloques desapareció, se comprueban ambas mitades. Se conservan los cambios de césped, tierra común y micelio al repintar la muralla.
- **Al pegar**, el estado guardado antes de empezar queda fijo. El servidor admite cambios de vegetación concretos, como la marca de las hojas, la caída de hojas naturales, la edad de la caña y los brotes, la orientación de las enredaderas o la desaparición de nieve fina. No se cambia la regla global de ticks. Una hoja permanente que desaparece, una especie distinta, una construcción, un inventario o una posición ilegible siguen siendo conflictos. El modo Solo aire mantiene su restricción.
- **Al deshacer o recuperar**, se verifica el resultado por tandas. Si el recorte afecta árboles, `.leaves` recuerda las hojas cercanas en la zona habilitada. En esas posiciones vecinas solo se puede revertir la marca de caída si la hoja original todavía está. Una hoja vecina ausente no se vuelve a crear. Los cambios manuales detectados en la sesión se respetan. Después de reiniciar, el origen de cambios naturales idénticos a los hechos por un jugador no siempre se puede distinguir.
- **Historial.** Los trazos se asocian a la revisión de la muralla. Si pintaste antes, construiste y después volviste a pintar, los tres pasos se deshacen en el orden inverso. Al finalizar una operación de pegado, el registro incluye los contadores refreshed, natural, settled y leaf_flags. Cuentan estados actualizados antes del pegado, diferencias toleradas, correcciones finales y marcas vecinas restauradas.

Si un conflicto real interrumpe la escritura, conservá la carpeta del mundo completa y usá **Recuperar** o `/obra recuperar` antes de continuar. El diario de recuperación limita las correcciones al tramo registrado. La vista previa se conserva ante un conflicto previo a la primera escritura.

### Volver a un plano guardado

Conservá la selección. Al abrir **O**, esperá a que aparezca «Propuesta disponible». Entrá en **Taller → Revisar** o escribí `/obra ver`. Aparece el holograma tras la comprobación del servidor. Revisar una propuesta guardada no realiza otra generación ni coloca bloques. Usá **Confirmar** para aplicar y **Deshacer** para restaurar.

## Verificación reproducible

Desde la raíz ejecutá `bash verificar.sh`. La batería incluye pruebas históricas en Python, Java 8 y un laboratorio de Forge en memoria. Para aislar fallos usá `bash pruebas/unidad.sh GrassTest`, y repetí con WallTickTest, WallTxTest, CompositionTest, ModelTest o McpTest. `bash pruebas/panel.sh` simula entradas y medidas tipográficas. `bash pruebas/cliente.sh pruebas/cliente/editor.txt` requiere un entorno gráfico operativo.

Probá sobre una copia del mismo pozo. Restaurá el punto inicial entre diseños. Pedí primero una estación de ciencia ficción con hangares asimétricos, después una fortaleza gótica con rosetones y finalmente un templo japonés con galerías y aleros escalonados. Compará silueta, distribución de accesos, ritmo y relieve con una misma paleta. Pedí un cambio de pilares limitado a un paño y comprobá que el resto permanezca idéntico. Verificá espacio libre, protecciones y restauración al deshacer.

## Pendientes de esta rama

- Validar gráficos, entrada y visor en Prism, la comunicación real con cada CLI y la conexión a Windows. Las simulaciones de CLI no miden calidad, tiempo ni consumo reales.
- Implementar etapas autónomas con inspección después de escribir, adaptación ante obstáculos y un historial agrupado. Hoy hay una sola entrega por pedido. Un conflicto real puede exigir intervención.
- Completar la migración de los generadores especializados de Taller, en particular interiores, cajas a edificios e islas. El generador geométrico de Estudio no garantiza los mismos resultados.
