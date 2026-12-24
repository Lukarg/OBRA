# Materiales y generación en Obra 0.7

## Qué se pudo comprobar

- [Sightbuild](https://github.com/Milopadma/sightbuild) documenta un compilador local de operaciones arquitectónicas, mezcla determinista, cubiertas de dos tonos, escaleras invertidas y una proyección sobre el terreno. Es un proyecto para otra versión. En Obra cada rol se traduce a un estado permitido de la 1.12.2 y la vista en el mundo muestra los límites de la caja.
- [T2BM, Hu et al.](https://arxiv.org/html/2406.08751v1) usa una representación intermedia con elementos estructurales y funcionales y una fase de corrección. En Obra combinamos un muro por tramos con una orden de pórtico que abre la entrada. Evitamos colocar puertas de dos bloques o entidades de bloque.
- [Dirtflow](https://arxiv.org/abs/2612.20237) estudia edición condicionada por el entorno y separa geometría y asignación de materiales. El trabajo también describe problemas con detalles y conexiones. En Obra se mantiene la geometría entera y se resuelven roles y variantes de color localmente. No entrenamos un modelo 3D.
- [Moxel](https://moxel.gg/) presenta un conjunto de herramientas de construcción para que el modelo trabaje con terreno, construcciones y caminos. Su página pública no permite inferir cómo implementa el código interno. En Obra el modelo selecciona herramientas acotadas sin ejecutar scripts generados.

## Qué cambia en la práctica

Una instrucción de fachada reparte los vanos entre postes, reserva bandas horizontales, intercala paneles y coloca zócalos. El pórtico incorpora profundidad con postes, ménsulas de escalera invertida, marquesina y luz. La cubierta temática cierra los hastiales. Las texturas se eligen de forma estable por coordenada. Al cambiar el estilo se sustituyen roles, sin volver a escribir el edificio bloque a bloque.

En test_paletas.py la misma casa se resuelve con tres órdenes. Se verifica la entrada, la repetibilidad y la variedad de estados. El número de variantes es una medida de uso del catálogo, no una evaluación estética. La prueba del mundo coloca siete casas y comprueba su retirada completa. Las órdenes están escritas a mano para poder comparar exactamente la misma geometría. No se midió la calidad relativa de los proveedores.

Para una pared de 96 × 96, por nivel se recorren 380 posiciones en lugar de las 9216 de su volumen horizontal. La compactación del contexto se realiza una vez por ejecución en lugar de repetirse en cada etapa. El modelo sigue recibiendo contexto en cada consulta. No hay una reducción garantizada de tokens ni del tiempo de red.

## Ejemplos

- «Posada de bosque en L, planta baja de mampostería, pared de madera clara, aleros de roble oscuro, pórtico hacia el camino y buhardilla descentrada. Usá fachada, portico y roof temático. Dejá tres bloques de paso.»
- «Estación industrial de dos naves, cerchas rítmicas, paños de ladrillo, vidrio gris, zócalos de andesita y una marquesina fina sobre la entrada. Evitá la simetría entre las dos naves.»
- «Pasarela marina entre las orillas, cubierta de abedul, borde de prismarina oscura, barandas de vidrio y luz cada cinco bloques.»
