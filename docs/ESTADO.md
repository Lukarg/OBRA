# Estado de OBRA Estudio 3.2.0

El 26 de diciembre de 2026 el Estudio de Lukarg se unió a `main`. Pasaron las seis tandas de `verificar.sh` y se vació un círculo de 90 en terreno normal con el cliente real sin pantalla. Falta que lo pruebe una persona, una cuenta real de Codex dentro del juego, Windows y dos jugadores.

El mismo campo de pedido sirve para nivelación, pisos, piezas y paredes de un perímetro. Los paneles de Estudio se abren sobre el editor y se ocultan con Tab. El servidor conserva la comprobación de mundo, dimensión, zona y revisión, más el diario de cambios. Ver [Estudio](ESTUDIO.md) y [pruebas reproducibles](PRUEBAS.md).

En 3.1.1 pasaron la tanda editor, la pausa de procesos y el laboratorio Forge de radio 150 con una interrupción simulada antes de entregar el diseño. El borrador apareció en revisión sin colocar bloques.

En 3.1.0, el 25 de diciembre de 2026 pasaron las 64 comprobaciones de `verificar.sh` repartidas en seis tandas con el mismo JAR. Se probaron el cliente simulado, las dos interfaces de proveedor con respuestas simuladas y Forge en memoria. El piso mantuvo la muralla en el círculo de radio 150 y en el cuadrado de 512 × 512. En una copia de un mundo existente se revirtieron tres revisiones sin diferencias en 9.437.184 posiciones. Quedan pendientes las pruebas con ventana real de Prism, una cuenta conectada y el servidor remoto de Windows en esta versión.

## Taller 2.10.0 · Referencia histórica

Versión de prueba independiente de Obra 0.12.1. La guía actual es [README.md](../README.md). HISTORICO-0.12.1.md sólo documenta el comportamiento anterior.

El 24 de diciembre de 2026 pasaron todos los grupos de `verificar.sh` en la instalación local. Los escenarios en proceso cargaron Forge 14.23.5.2859, el JAR de producción, el controlador del Taller y el puente. La [galería](galeria.html#ensayos) reproduce las hojas que vio el controlador. Incluye el círculo de radio 150, el cuadrado de 512, la cota de agua y el Nether. Ver [casos, límites y método de prueba](PRUEBAS.md).

El cliente, el servidor local de prueba y el puente de CachyOS están actualizados. El arranque dedicado de Forge llega a la apertura de 127.0.0.1:25566 y el entorno de ejecución deniega la creación de sockets. No quedó un servidor escuchando. Después se agregó Claude como segundo proveedor. Se probó con respuestas simuladas y con consultas reales al CLI fuera del juego. El render OpenGL se probó con `pruebas/cliente.sh`: el cliente real, sin pantalla, en un mundo para un jugador. Falta probar dos procesos conectados, la cuenta real de Codex y el equipo Windows. Los ensayos de `verificar.sh` no hacen consultas reales al modelo ni escribieron en el mundo del usuario.

La distribución contiene el JAR del mod, el puente, las fuentes, las pruebas, las instrucciones y las vistas de los mundos sintéticos. Excluye los binarios de Minecraft y Forge, las capturas privadas, el servidor local y las credenciales.
