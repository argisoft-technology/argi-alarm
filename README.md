# Argi Alarm

App de alarmas de Argi App Suite, para personas mayores, baja visión y personas ciegas que usan
lector de pantalla.

- Paquete: `com.argisofttechnology.argialarm`
- Versión: 1.0.0 (versionCode 1)
- Mínimo: Android 6.0, API 23
- Objetivo: Android 16, API 36
- Arquitecturas: armeabi-v7a y arm64-v8a, las mismas que el resto de la suite
- Desarrollador: Argi Soft Technology

Todos los derechos reservados. Este código no es de código abierto ni software libre: ver
[LICENSE](LICENSE).

## Qué hace

- Alarmas con hora y días de la semana: crear, editar, activar, desactivar y borrar. Sin días
  marcados, la alarma suena una sola vez y se apaga sola.
- Suenan con la app cerrada y el teléfono bloqueado. Es lo que más importa y lo que más se rompe
  en Android, así que está hecho con la API que el sistema trata como alarma de verdad.
- Al sonar: la hora dicha en voz alta, sonido de alarma en bucle por el canal de alarma (suena
  aunque el teléfono esté en silencio), vibración, y dos botones grandes: apagar y posponer cinco
  minutos.
- Temporizador y cronómetro.
- Todo manejable con el lector de pantalla, con el teclado y con el ratón. Nada funciona de una
  sola manera.
- La app no se conecta a nada: no pide permiso de internet y no tiene código de red.

## Cómo suena con el teléfono dormido

Cuatro piezas, y cada una tapa un agujero distinto:

1. **Alarma exacta del sistema.** Se programa con `AlarmManager.setAlarmClock()`, no con
   `setExact()`. `setAlarmClock` es la única que el sistema no retrasa en modo reposo (Doze), deja
   el icono de alarma en la barra de estado y permite arrancar el servicio que suena aunque la app
   esté cerrada. `setExact()` sí se retrasa en reposo, y es el fallo típico de las apps de alarma
   caseras.
2. **Servicio en primer plano.** El sonido, la vibración y la voz los lleva un servicio en primer
   plano con tipo `mediaPlayback`, con su bloqueo de pantalla (`PARTIAL_WAKE_LOCK`) para que el
   procesador no se duerma mientras suena. Se apaga solo a los cinco minutos.
3. **Reprogramación al reiniciar.** Android borra las alarmas exactas cuando el teléfono se apaga.
   Un receptor de `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED` y `MY_PACKAGE_REPLACED` vuelve a
   programarlo todo. Si el temporizador venció con el teléfono apagado, suena al encender.
4. **Pantalla completa encima del bloqueo.** El aviso de la alarma lleva `fullScreenIntent`, y la
   pantalla se abre con `setShowWhenLocked` y `setTurnScreenOn` (y con las banderas antiguas en
   Android 8 y anteriores). Si el teléfono está en uso, sale el aviso con los dos botones.

## Permisos, y qué se le dice al usuario

| Permiso | Desde | ¿Se le pide? | Para qué |
|---|---|---|---|
| `USE_EXACT_ALARM` | Android 13 | No, lo concede el sistema | Alarmas a su hora exacta. Es el permiso reservado a las apps de alarma, reloj y calendario |
| `SCHEDULE_EXACT_ALARM` | Android 12 y 12L | Sí, si lo quitó | Lo mismo en Android 12 y 12L, donde el usuario puede revocarlo |
| `POST_NOTIFICATIONS` | Android 13 | Sí, un diálogo | El aviso de la alarma con sus dos botones |
| `USE_FULL_SCREEN_INTENT` | Android 14 | Sí, si está apagado | Que la pantalla de la alarma salga con el teléfono bloqueado |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Android 6 | Sí, un diálogo | Que el ahorro de batería del teléfono no mate la app |

Los permisos normales que no preguntan nada: `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`,
`FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_MEDIA_PLAYBACK`.

En la app eso no se cuenta como lista de permisos: en Ajustes aparece solo lo que falta, cada cosa
con una frase que dice para qué es y un botón al ajuste del teléfono. Cuando está todo, esa parte
no aparece. En algunos teléfonos (Xiaomi, Huawei, Oppo) hay que abrir además los ajustes del
fabricante y permitir que la app arranque sola; la app lo dice en la misma pantalla.

## Accesibilidad

La regla es la del resto de la suite: se construye para el árbol de accesibilidad, no para un
lector concreto.

- Todo control es un control real: `Button`, `CheckBox`, `TextView`. Nada interactivo dibujado.
- La hora se cambia con botones («Una hora más», «Cinco minutos menos»), no con ruedas ni con un
  reloj de agujas: una rueda se maneja mal sin ver y el reloj de agujas no se puede usar sin
  arrastrar el dedo.
- Cada cambio se anuncia en voz alta y el texto grande de arriba se actualiza.
- La lista de alarmas se lee entera: hora, días y estado en la propia etiqueta del botón.
- La hora se dice en palabras («Son las 7 y media de la mañana»), no con dos puntos.
- Objetivos táctiles de 64 dp como mínimo; el texto crece con el ajuste de la app y con la escala
  de fuente del sistema; tres contrastes, el más bajo 15,5 a 1.
- La pantalla de la alarma tiene un botón para volver a oír la hora, por si la voz llegó mientras
  la persona dormía.

## Licencias de uso

Argi Alarm es una app satélite de la suite: lleva el guardián `argi-guard`, el mismo del lanzador,
copiado tal cual del repositorio público sin cambiar una línea.

Los dos pasos de integración:

1. Los módulos `argi-guard` y `argi-native`, y `argi-config.gradle.kts` con `argi-license.properties`
   en la raíz. El guardián compila código nativo y necesita la pimienta y la llave pública para
   comprobar la respuesta del lanzador. Por eso este proyecto copia también `argi-native`: si se
   actualiza el guardián en el lanzador, hay que volver a copiar los dos módulos aquí.
2. Una línea en `App.onCreate()`: `ArgiSuiteGuard.attach(this)`.

Sin Argi Launcher instalado, o con la prueba vencida, la app se bloquea con la pantalla que ya
existe en el guardián. El guardián trae una excepción hecha para esta app: `RESPETAR_ALARMA`. Argi
Alarm avisa con `ArgiSuiteGuard.alarmaEnMarcha(true)` cuando empieza a sonar y con `false` cuando
se apaga, para que el bloqueo espere y no corte una alarma a mitad.

## Idiomas y derecha a izquierda

- Todas las cadenas visibles y anunciadas están en `res/values/strings.xml` (inglés, idioma base) y
  `res/values-es/strings.xml` (español). No hay texto incrustado en el código.
- Los plurales usan `plurals`, no cadenas sueltas.
- `supportsRtl`, márgenes con `start` y `end`, gravedades `START`.

## Cómo compilar

- JDK 17.
- SDK de Android 36, con las herramientas de compilación 36.0.0.
- NDK 27.0.12077973 y CMake 3.22.1 (el guardián lleva C++).
- Gradle no hay que instalarlo: el proyecto trae el wrapper y se baja Gradle 8.13 solo.

```
JAVA_HOME=/ruta/al/jdk17 ANDROID_HOME=/ruta/al/android-sdk ./gradlew assembleDebug
```

El APK de release sin firmar queda en `app/build/outputs/apk/release/app-release-unsigned.apk`.
Este proyecto no genera llaves ni firma nada: se firma con la llave de la suite, la misma de las
otras cuatro apps.

## Estructura

```
app/src/main/java/com/argisofttechnology/argialarm/
  App.kt                Arranque: preferencias y guardián de la suite
  Prefs.kt              Tamaño de letra, contraste, temporizador y cronómetro guardados
  Palette.kt            Los tres juegos de color, los mismos de la suite
  Ui.kt                 Botones, títulos y fondos con foco visible
  BaseActivity.kt       Fondo, márgenes del sistema y anuncios
  ClockText.kt          La hora y los días en pantalla y en voz alta
  Tiempo.kt             Las cuentas del temporizador y del cronómetro
  Alarm.kt              Una alarma y su próxima hora (sin Android, para poder probarla)
  AlarmStore.kt         Las alarmas guardadas
  AlarmScheduler.kt     Programar y desprogramar en el sistema
  AlarmReceiver.kt      Qué pasa cuando llega la hora
  BootReceiver.kt       Reprogramar al reiniciar o cambiar la hora
  RingService.kt        Lo que suena: sonido, vibración y voz
  RingActivity.kt       La pantalla de la alarma, con sus dos botones
  RingActionReceiver.kt Apagar y posponer desde el aviso
  Announcer.kt          La voz del teléfono
  Permisos.kt           Qué permiso falta y por qué
  MainActivity.kt       Lista de alarmas y accesos
  EditAlarmActivity.kt  Crear y editar una alarma
  TimerActivity.kt      Temporizador
  StopwatchActivity.kt  Cronómetro
  SettingsActivity.kt   Texto, contraste y permisos
app/src/test/java/...   Pruebas de humo, de accesibilidad y de las cuentas
argi-guard/             El guardián de la suite, copiado del lanzador
argi-native/            Su código nativo, copiado del lanzador
```

## Pruebas

```
./gradlew testDebugUnitTest
```

Cubren esto: la próxima hora de una alarma con días y sin días, el cambio de día de la semana, el
guardado y la relectura de una alarma, las cuentas del temporizador y del cronómetro, que cada
pantalla se abre sin fallar en Android 13 y otra vez en Android 6, que todo lo que se pulsa es un
botón con nombre, foco de teclado y 64 dp de alto, que los siete días son casillas con su nombre,
que la pantalla de la alarma tiene apagar y posponer, y que el texto crece con el ajuste.

Corren con Robolectric, no en un teléfono.

## Lo que falta por comprobar

- No se ha probado en un teléfono ni en un emulador: aquí no hay virtualización disponible, y el
  APK es solo ARM, así que en un emulador de PC con imagen x86 tampoco arrancaría. Queda por ver
  en un aparato real: que suene a la hora con el teléfono bloqueado y en modo reposo, que la
  pantalla salga encima del bloqueo, el volumen del canal de alarma, la voz, y el comportamiento
  con TalkBack.
- Los iconos son provisionales.
- La firma es de depuración; el APK de release va sin firmar, para firmarlo con la llave de Argi.
