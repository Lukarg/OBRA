# Evidencia de pruebas de OBRA 2.0

Ejecutá `bash verificar.sh` en la raíz. El script usa un HOME temporal, perfiles de prueba y el motor de la versión de Prism. No llama a un proveedor real. Los casos con una captura privada se omiten en el paquete público porque esa captura no se redistribuye.

| Caso | Qué se verificó |
|---|---|
| WorldServer real 1.12.2 en proceso | Lectura directa de un chunk, aire, piedra y cofre protegido. Captura, transporte Netty, puente Python, vista y confirmación de 14.721 cambios. Repintado de 3.443 posiciones, ajuste con la mira de 316 y tres deshacer |
| Contorno irregular del mundo anterior | 20.175 columnas interiores, piso Y=6, agua y corona Y=62, pico Y=76, 36 paños y 18 estados. La captura antigua no cubría todo el margen nuevo, por lo que se omitieron posiciones exteriores sin información |
| Migración en copia | 66.923 posiciones antiguas. La propuesta devuelve 27.202 posiciones al terreno y reconstruye el perfil. Sin escribir en el mundo del usuario |
| Círculo de radio 150 | 70.688 columnas interiores y 50 paños. También se probaron cuadrado, rombo, hexágono y triángulo |
| 512 × 512 en memoria | 266.055 cambios. Conflicto antes de escribir, corte durante aplicación, reinicio, recuperación, corte al confirmar y fallo en mitad de deshacer |
| 512 × 512 hasta Y=255 | 977.965 cambios compilados, centro libre, exclusiones y vista comprimida de 166.412 caracteres. Ensayo adicional de fragmentación y rechazo de paquetes desordenados |
| Nether sintético | Y=6–122, protección de techo, piso, cofre, redstone y bedrock. Rechazo de Y=123 y de paleta estricta sin tapa |
| Modelo simulado | Una solicitud y siete ajustes locales. Respuesta inválida, ejecutable ausente, foto, datos numéricos y verificación de que no se registran datos sensibles |
| Medición comparativa | Para la misma captura y el mismo pedido, el cuerpo de texto de la ruta anterior de murallas tenía 21.842 caracteres. El nuevo tiene 2.161. Reducción del 90,1 % en ese ejemplo. No mide tokens facturados, esquema, foto ni calidad real del modelo |
| Regresión del Taller | 50 edificios en 256 × 256 con 83.878 bloques y deshacer. Hacha, paleta, colocación de estados, HUD simulado, selección, campos de texto, fotos, geometrías y excavación |

La prueba de arranque dedicado cargó Forge 14.23.5.2859. El entorno de ejecución denegó la creación de sockets. No hubo conexión a localhost, inicio de sesión en ChatGPT ni prueba en Windows 10. La prueba en proceso no mide latencia de red ni FPS.

## Galería reproducible

Son vistas generadas por el renderer del cliente en modo sin pantalla con el mismo círculo sintético de 128 bloques. Compará el remate de cada pilar, el peso de la base y el ritmo de los motivos.

| Clásico | Gótico |
|---|---|
| ![Clásico](ejemplos/clasico.png) | ![Gótico](ejemplos/gotico.png) |
| Industrial | Futurista |
| ![Industrial](ejemplos/industrial.png) | ![Futurista](ejemplos/futuro.png) |
| Oriental | Fantasía |
| ![Oriental](ejemplos/oriental.png) | ![Fantasía](ejemplos/fantasia.png) |
| Caliza | Nether |
| ![Caliza](ejemplos/caliza.png) | ![Nether](ejemplos/nether.png) |
