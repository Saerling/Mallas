# Mallas (app Android)

Malla curricular interactiva de las carreras de la Facultad de Ingeniería de la Universidad Nacional, sede Bogotá, como app de Android.

**Proyecto no oficial, hecho por estudiantes para estudiantes, sin ánimo de lucro.** No representa a la Universidad ni a la Facultad: confirma siempre tu información en el SIA y con tu coordinación curricular. La versión web está en [mallaiq.vercel.app](https://mallaiq.vercel.app/).

## Qué hace

Es la misma malla interactiva del lab de Mallas, con las mismas pestañas en el mismo orden, ahora abajo como en una app:

1. **Malla:** la malla por semestre, con el estado de cada materia, planificar y buscar.
2. **Promedio:** la calculadora histórica de PAPA y PAPI.
3. **Programa:** el programa por agrupaciones, con grupos, cupos y horarios del SIA.
4. **Libre:** libre elección con los grupos del SIA.
5. **Horario:** el horario semanal con planes A, B y C y choques.
6. **Info:** información, calendario académico, trámites y contactos.

También trae la portada para elegir carrera (9 carreras y doble titulación), reseñas de profesores, comentarios, novedades, personalización, respaldo para exportar e importar tu avance e imprimir el horario. El estilo es la mezcla elegida: blanco y negro con fondo de puntos, títulos en serif y un color por componente (Fundamentación azul, Disciplinar naranja, Libre elección verde). Las líneas entre materias empiezan apagadas y se prenden con «Conexiones».

**Internet:** la malla, la calculadora, el horario y la información funcionan sin conexión. Los grupos y cupos del SIA, las reseñas y los comentarios usan internet (el servidor de Mallas), igual que en la web, y la app busca actualizaciones en las Releases de este repositorio. La app no manda analítica.

## Instalar

1. Descarga el último `Mallas-0.1.N.apk` de [Releases](../../releases/latest).
2. Ábrelo en el celular y permite instalar apps de esa fuente.
3. Las versiones nuevas se instalan encima y conservan tu avance. Al abrirla, la app busca versiones nuevas (como mucho una vez cada 12 horas); también puedes buscarlas en Ajustes (el engranaje de arriba) › Buscar actualizaciones.

Si vienes de la 0.1.2 (la primera app), tus materias marcadas pasan solas a la malla nueva; las notas y el plan de esa versión no se pasan.

El actualizador necesita que el repositorio sea público.

## Cómo está hecho

Una actividad con `WebView` que sirve la página desde los assets del APK con `WebViewAssetLoader` (`app/src/main/assets/www`). `index.html` es la página del lab (commit `a43203b`), armada con `node tools/build-www.js <index.html del lab>`: le quita la analítica y Google Fonts y le pone encima `mezcla.css` (el estilo) y `app.js` (pestañas abajo, Ajustes, el botón atrás y el puente con el teléfono). Para traer cambios del lab, vuelve a correr ese comando.

Cada push a `main` compila el APK en GitHub Actions y lo publica como Release, y toma capturas de cada pestaña en Chrome a tamaño de teléfono (artefacto «capturas»).

Fuentes: Inter y Newsreader, licencia SIL OFL 1.1 (ver `docs/`).
