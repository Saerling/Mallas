# Mallas (app Android)

Malla curricular interactiva de las carreras de la Facultad de Ingeniería de la Universidad Nacional, sede Bogotá, como app de Android.

**Proyecto no oficial, hecho por estudiantes para estudiantes, sin ánimo de lucro.** No representa a la Universidad ni a la Facultad: confirma siempre tu información en el SIA y con tu coordinación curricular. La versión web está en [mallaiq.vercel.app](https://mallaiq.vercel.app/).

## Qué hace

- **9 carreras:** Agrícola, Civil, Eléctrica, Electrónica, Industrial, Mecánica, Mecatrónica, Química y Sistemas. Cada una guarda su propio avance.
- **Ruta:** la malla como un camino de materias por semestre. Toca una para ver de dónde llegas y qué te abre; con «Marcar» activo, cada toque la marca como vista.
- **Plan:** arma el próximo semestre, con aviso si pasas de 21 créditos o te faltan requisitos.
- **Progreso:** créditos, PAPA con tus notas y tu curva frente al ritmo de la malla.
- **Personalización:** tema, fondo, color, animaciones y copia de seguridad.
- **Sin internet:** todo va dentro del APK. Solo usa internet para buscar actualizaciones en las Releases de este repositorio.

## Instalar

1. Descarga el último `Mallas-0.1.N.apk` de [Releases](../../releases/latest).
2. Ábrelo en el celular y permite instalar apps de esa fuente.
3. Las versiones nuevas se instalan encima y conservan tu avance. Al abrirla, la app busca versiones nuevas (como mucho una vez cada 12 horas); también puedes buscarlas en Ajustes › Buscar actualización.

El actualizador necesita que el repositorio sea público.

## Cómo está hecho

Una actividad con `WebView` que sirve la página desde los assets del APK con `WebViewAssetLoader` (`app/src/main/assets/www`). Los datos de las mallas (`data.json`) vienen del lab de Mallas. Cada push a `main` compila el APK en GitHub Actions y lo publica como Release.

Fuentes: Inter y Newsreader, licencia SIL OFL 1.1 (ver `docs/`).
