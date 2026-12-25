# Estado de OBRA 2.10.0

Para 3.0.1-dev consultá [Estudio](ESTUDIO.md). Las instrucciones de Taller corresponden al flujo anterior.

Versión de prueba independiente de Obra 0.12.1. La guía actual es [README.md](../README.md). HISTORICO-0.12.1.md sólo documenta el comportamiento anterior.

El 24 de diciembre de 2026 pasaron todos los grupos de `verificar.sh` en la instalación local. Los escenarios en proceso cargaron Forge 14.23.5.2859, el JAR de producción, el controlador del Taller y el puente. La [galería](galeria.html#ensayos) reproduce las hojas que vio el controlador. Incluye el círculo de radio 150, el cuadrado de 512, la cota de agua y el Nether. Ver [casos, límites y método de prueba](PRUEBAS.md).

El cliente, el servidor local de prueba y el puente de CachyOS están actualizados. El arranque dedicado de Forge llega a la apertura de 127.0.0.1:25566 y el entorno de ejecución deniega la creación de sockets. No quedó un servidor escuchando. Después se agregó Claude como segundo proveedor. Se probó con respuestas simuladas y con consultas reales al CLI fuera del juego. El render OpenGL se probó con `pruebas/cliente.sh`: el cliente real, sin pantalla, en un mundo para un jugador. Falta probar dos procesos conectados, la cuenta real de Codex y el equipo Windows. Los ensayos de `verificar.sh` no hacen consultas reales al modelo ni escribieron en el mundo del usuario.

La distribución contiene el JAR del mod, el puente, las fuentes, las pruebas, las instrucciones y las vistas de los mundos sintéticos. Excluye los binarios de Minecraft y Forge, las capturas privadas, el servidor local y las credenciales.
