# Estado de OBRA 2.0

Versión de prueba independiente de Obra 0.12.1. Los 19 grupos de pruebas de `verificar.sh` pasaron en la máquina de desarrollo. La guía actual es [README.md](README.md). El archivo HISTORICO-0.12.1.md sólo sirve para consultar el comportamiento anterior.

El arranque local de Forge llega a la apertura del puerto y el entorno restringido la rechaza. No hay un servidor escuchando desde esta sesión. Falta una prueba con dos procesos conectados en una sesión de escritorio, una cuenta real de Codex, el render OpenGL y el servidor en Windows. Ningún ensayo hizo consultas reales al modelo. Se preservó la instancia anterior y no se escribió en el mundo del usuario.

La distribución contiene el JAR del mod, el puente, fuentes, pruebas, material de instalación y vistas sintéticas. Los binarios de Minecraft y Forge y los datos de instalación local están excluidos.
