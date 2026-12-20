# Código de terceros en Mallas

Mallas adapta unas pocas piezas de proyectos con licencia Apache 2.0. Se conservan aquí su autoría y su licencia,
como pide la licencia. El texto completo de la licencia está en [licencias/APACHE-2.0.txt](licencias/APACHE-2.0.txt)
(también en https://www.apache.org/licenses/LICENSE-2.0). Ninguno de esos proyectos trae archivo NOTICE. Todas las
piezas se reescribieron y cambiaron para Mallas (nombres, estructura y uso), como pide el apartado 4 b) de la licencia.

| Qué se adaptó | Dónde está en Mallas | Origen | Autoría y licencia |
|---|---|---|---|
| Fórmula del rebote de UIKit (`(1 − 1/(x·0,55/d + 1))·d`), su coeficiente 0,55 y los resortes de vuelta (rebote 0,75/400, vuelta 1/200) | `Fluido.kt` (`banda`, `Rebote`) | [compose-cupertino](https://github.com/alexzhirkevich/compose-cupertino), `CupertinoOverscrollEffect.kt` | Copyright (c) 2023-2024 Compose Cupertino project and open source contributors. Apache License 2.0 |
| Relación 1,25 de la bolita del interruptor al presionarla | `Pantallas.kt` (`Interruptor`) | compose-cupertino, `CupertinoSwitch.kt` | Copyright (c) 2023-2024 Compose Cupertino project and open source contributors. Apache License 2.0 |
| Curva del gesto atrás (0,1; 0,1; 0; 1) | `Fluido.kt` (`CURVA_ATRAS`), hojas y Ajustes en `Nativo.kt` | [Mihon](https://github.com/mihonapp/mihon), `PredictiveBackNavEntryDecorator.kt` | Copyright (C) 2007-2023 The Android Open Source Project. Apache License 2.0 |
| Soltar el panel con la velocidad de un `VelocityTracker` | `Nativo.kt` (`Ajustes`, `HojaBase`) | [compose-samples / JetLagged](https://github.com/android/compose-samples), `JetLaggedDrawer.kt` | Copyright The Android Open Source Project. Apache License 2.0 |
| Doble fundido del esqueleto al contenido | `Info.kt` (`PantallaInfo`) | [Lawnchair](https://github.com/LawnchairLauncher/lawnchair), `Placeholder.kt` (de Accompanist) | Copyright The Android Open Source Project. Apache License 2.0 |

Varias ideas vienen de apps con licencia GPL-3.0 (Mochy Music, Convx, Metrolist, BitChord, PixelPlayer, LastWave,
OpenTune/NepTune). De ellas no se copió código: solo se tomó la idea y, a veces, un valor numérico, y se escribió
de cero. Las piezas que vienen de los proyectos propios del autor (Rutas, Plata, Shiori, Fyx, ArsNova, codice) son suyas.
