# OBRA Estudio 3.0.0-dev

## Recorrido de un pedido

1. Studio administra el inspector, la rueda y la búsqueda. Panel conserva los diálogos de edición detallada. Workshop vincula selección, propuesta y sesión. Forge obtiene el terreno en el servidor.
2. DesignTask resuelve las casas de prueba, giros y ciertos retoques sin llamar a la cuenta. Providers comprueba la sesión de la CLI elegida y elimina las variables de claves de API indicadas en el código. El inicio de sesión y la facturación dependen del proveedor.
3. StudioAgent inicia la CLI y configura un subproceso Java StudioMcp por entrada y salida estándar. El pedido, los datos de terreno que consulta el agente y la imagen si se adjunta pueden enviarse al proveedor elegido. Las credenciales permanecen en el cliente. El servidor remoto sólo trata con el mod de Forge.
4. Para murallas, inspect resume el contorno en 32 sectores. compose define estilo y composición. paint y extrude modifican el paño. Composition ofrece tres familias de partida con variación de semilla. Para edificios, ModelDraft genera volúmenes con nombre y admite transformar una pieza. El agente trabaja con operaciones geométricas y el mod calcula bloques y metadatos.
5. preview devuelve PNG de muestra de material y profundidad o vistas ortográficas. stage exige revisar la última versión y entrega una propuesta. Los límites son 24 llamadas y tres vistas por sesión, con 15 minutos para la CLI. Son renders del borrador. Falta comprobar la revisión visual del mundo ya colocado.
6. El servidor valida y prepara los cambios. En modo manual se revisa el holograma. Auto consume una autorización de cliente para enviar Confirmar una sola vez tras comparar sesión, dimensión, selección, opciones y límites. Los permisos efectivos del servidor siguen siendo los de obra.properties. La unidad de deshacer es la propuesta completa.

## Qué cambió en Confirmar

En la preparación del recorte exterior, WallBatch distingue cambios naturales muy acotados de un conflicto. Se admiten césped y tierra ordinaria, el indicador de deterioro de hojas y el metadato superior de plantas dobles si también se retira la base. Se actualiza el estado anterior en un archivo .terrain antes de escribir. La fase de escritura vuelve a exigir coincidencia. Los eventos de colocación manual ayudan a proteger cambios en la sesión, pero no permiten determinar el origen de todo el terreno antiguo. Si hay dudas, usá Sólo aire. Ante un conflicto se conserva la vista previa cuando todavía no hubo escrituras.

## Verificación reproducible

Desde la raíz ejecutá `bash verificar.sh`. La batería incluye pruebas históricas en Python, Java 8 y un laboratorio de Forge en memoria. Para aislar fallos usá `bash pruebas/unidad.sh GrassTest`, y repetí con CompositionTest, ModelTest o McpTest. `bash pruebas/panel.sh` simula entradas y medidas tipográficas. `bash pruebas/cliente.sh pruebas/cliente/editor.txt` requiere un entorno gráfico operativo.

Probá sobre una copia del mismo pozo. Restaurá el punto inicial entre diseños. Pedí primero una estación de ciencia ficción con hangares asimétricos, después una fortaleza gótica con rosetones y finalmente un templo japonés con galerías y aleros escalonados. Compará silueta, distribución de accesos, ritmo y relieve con una misma paleta. Pedí un cambio de pilares limitado a un paño y comprobá que el resto permanezca idéntico. Verificá espacio libre, protecciones y restauración al deshacer.

## Pendientes de esta rama

- Validar gráficos, entrada y visor en Prism, la comunicación real con cada CLI y la conexión a Windows. Las simulaciones de CLI no miden calidad, tiempo ni consumo reales.
- Implementar etapas autónomas con inspección después de escribir, adaptación ante obstáculos y un historial agrupado. Hoy hay una sola entrega por pedido. Un conflicto real puede exigir intervención.
- Completar la migración de los generadores especializados de Taller, en particular interiores, cajas a edificios e islas. El generador geométrico de Estudio no garantiza los mismos resultados.
