<p align="center"><img src="banner.svg" width="100%" alt="Music Interface, reproductor de música en la pantalla de bloqueo de Android: un móvil en pixel art con un reproductor en la pantalla de bloqueo, notas flotando y un ecualizador animado"></p>

> 🇬🇧 **Read in English:** [../README.md](../README.md)

> 🚧 **En desarrollo.** Puede que algunas cosas cambien o fallen de una versión a otra.

# Music Interface

**Un reproductor de música grande y personalizable en la pantalla de bloqueo de tu Android, para que no tengas que desbloquear el móvil cada dos por tres.**

Activa el *modo música* y, cada vez que se encienda la pantalla con música puesta, tendrás un reproductor completo sobre la pantalla de bloqueo: carátula, barra de progreso, reproducir / pausa / siguiente, tu cola (*A continuación*), dispositivo de salida, volumen y temporizador para dormir. Desliza la carátula para cambiar de canción y toca dos veces en los lados para saltar ±10 s. Si lo cierras con la ✕, se queda desactivado hasta que vuelvas a encenderlo desde el botón de ajustes rápidos.

Funciona con **cualquier app de música**: YouTube Music (oficial y ReVanced), **Spotify**, Apple Music, Deezer, Tidal, Amazon Music, SoundCloud… Controla la que esté sonando; si hay varias abiertas, van primero YouTube Music y Spotify. La cola (*A continuación*) solo sale si la app la comparte (YouTube Music sí).

### Lo más destacado

- 10 diseños (tarjeta estilo One UI, disco girando, carátula grande, cristal, inmersivo, casete, anillo, minimalista, visualizador y un **diseño libre** en el que colocas cada pieza donde quieras).
- Puedes personalizar cada parte por separado: fondo (carátula difuminada, aurora, malla, estrellas, ondas…), colores, estilo de la barra de progreso, botones, tipos de letra, tamaños, esquinas, reloj, animaciones y gestos.
- Más de 30 estilos listos para usar, y puedes guardar los tuyos.
- Vista previa en directo mientras lo personalizas.
- En español o en inglés, según el idioma del móvil.
- Sin cuentas, sin anuncios y sin rastreo. Lo único que descarga son las carátulas pequeñas de las canciones de tu cola (de los servidores de imágenes de Google, por HTTPS).

## Descarga

Descarga el último `musicinterface-vX.Y.Z.apk` desde **[Releases](../../../releases/latest)** y ábrelo en el móvil. La primera vez, Android te pedirá permiso para instalar aplicaciones desde el navegador o el gestor de archivos.

Cada versión incluye también `SHA256SUMS.txt`, por si quieres comprobar el archivo.

**Requisitos:** Android 12 o posterior y cualquier app de música. En iPhone no funciona: iOS no deja que una app se ponga encima de la pantalla de bloqueo ni que controle la música de otras apps, tampoco la de Spotify.

## Guía de configuración

Los menús se llaman distinto en cada marca, así que haz primero los **pasos comunes** y luego busca **tu sistema** más abajo.

### 1. Instala el APK

1. En el móvil, abre **[Releases](../../../releases/latest)** y descarga `musicinterface-vX.Y.Z.apk`.
2. Abre el archivo descargado. La primera vez, Android te pedirá que permitas al navegador (o al gestor de archivos) **instalar aplicaciones desconocidas**: permítelo, vuelve atrás y toca **Instalar**.
3. Si Google Play Protect muestra un aviso de aplicación no reconocida, toca **Más detalles → Instalar de todas formas**. Sale porque la app no está en Play Store.

### 2. Permite los «ajustes restringidos» (Android 13 y posteriores)

Android bloquea el acceso a las notificaciones a las apps instaladas desde un APK hasta que lo permites una vez:

1. Prueba el paso 3.1 de más abajo. Si el interruptor sale en gris o ves el aviso **«Ajuste restringido»**, toca Aceptar.
2. Ve a **Ajustes → Aplicaciones → Music Interface**.
3. Toca el menú **⋮** (arriba a la derecha) → **Permitir ajustes restringidos** y confirma con tu PIN o tu huella.
4. Vuelve al paso 3.1: ahora el interruptor ya funciona.

(En algunos móviles, el menú ⋮ solo aparece después de haber intentado activar el permiso una vez.)

### 3. Concede los permisos (la app te guía)

Abre **Music Interface**. Cada permiso que falte aparece arriba como una tarjeta con un botón:

1. **Acceso a notificaciones** → busca *Music Interface* en la lista → actívalo → Permitir. Es lo que permite a la app ver y controlar tu app de música. No lee ni guarda tus notificaciones.
2. **Notificaciones** → Permitir. Se usa durante una fracción de segundo para abrir el reproductor al encenderse la pantalla; no verás nada.
3. **Notificaciones a pantalla completa** (Android 14 o posterior) → activa el permiso para Music Interface. Es lo que deja que el reproductor aparezca sobre la pantalla de bloqueo.

### 4. Actívalo

- En la app, activa **Música en bloqueo**, o
- añade el botón **Música en bloqueo** a los ajustes rápidos y úsalo desde la pantalla de bloqueo (funciona sin desbloquear).

Pon algo en tu app de música, bloquea el móvil y enciende la pantalla. La ✕ del reproductor desactiva el modo hasta que lo vuelvas a encender.

### 5. Tu sistema

Casi todos los problemas vienen de los ahorradores de batería que cierran las apps en segundo plano. Sigue la sección de tu móvil.

<details>
<summary><b>Samsung — One UI</b></summary>

- **Batería:** Ajustes → Aplicaciones → Music Interface → Batería → **Sin restricciones**.
- **Aplicaciones en suspensión:** Ajustes → Batería (o *Mantenimiento del dispositivo → Batería*, según la versión) → **Límites de uso en segundo plano** → comprueba que Music Interface **no** está en *Aplicaciones en suspensión* ni en *Aplicaciones en suspensión profunda*. Si quieres, añádela a **Aplicaciones que nunca se suspenden**.
- **Notificaciones a pantalla completa:** Ajustes → Aplicaciones → Music Interface → *Notificaciones a pantalla completa* (en algunas versiones está en Aplicaciones → ⋮ → *Acceso especial* → *Notificaciones a pantalla completa*) → activado.
- **Ajustes restringidos:** Ajustes → Aplicaciones → Music Interface → ⋮ → *Permitir ajustes restringidos*.
- **Botón de ajustes rápidos:** desliza dos veces hacia abajo desde arriba → toca ✏️ (*Editar*) → arrastra **Música en bloqueo** a tus botones.
- **Pantalla de bloqueo:** Ajustes → Pantalla de bloqueo → comprueba que el tipo de bloqueo de pantalla no es *Ninguno* (el reproductor se muestra sobre la pantalla de bloqueo; con *Ninguno* no hay pantalla de bloqueo).
- Nota: la tarjeta multimedia propia de One UI (Now Bar) sigue funcionando; Music Interface solo muestra encima un reproductor más grande.

</details>

<details>
<summary><b>Google Pixel y Android puro (Android One, emuladores…)</b></summary>

- **Batería:** Ajustes → Aplicaciones → Music Interface → **Uso de batería de la aplicación** → **Sin restricciones**.
- **Notificaciones a pantalla completa:** Ajustes → Aplicaciones → **Acceso especial de aplicaciones** → **Notificaciones a pantalla completa** → Music Interface → activado.
- **Acceso a notificaciones:** Ajustes → Notificaciones → **Notificaciones de dispositivos y aplicaciones** → Music Interface → activado.
- **Ajustes restringidos:** Ajustes → Aplicaciones → Music Interface → ⋮ → *Permitir ajustes restringidos*.
- **Botón de ajustes rápidos:** desliza dos veces hacia abajo → ✏️ → arrastra **Música en bloqueo**.

</details>

<details>
<summary><b>Xiaomi, Redmi, POCO — HyperOS / MIUI</b></summary>

Xiaomi es la más estricta; haz todo esto:

- **Inicio automático:** Ajustes → Aplicaciones → Administrar aplicaciones → Music Interface → **Inicio automático** → activado.
- **Batería:** en la misma pantalla → **Ahorro de batería** → **Sin restricciones**.
- **Otros permisos:** en la misma pantalla → *Otros permisos* → permite **Mostrar en pantalla de bloqueo** y **Mostrar ventanas emergentes mientras se ejecuta en segundo plano** (sin ellos, el reproductor no puede aparecer sobre la pantalla de bloqueo).
- **Notificaciones:** en la misma pantalla → Notificaciones → permítelas, y permite también las notificaciones en la pantalla de bloqueo.
- **Bloquéala en recientes:** abre las aplicaciones recientes, mantén pulsada Music Interface → 🔒 **Bloquear**, para que al limpiar recientes no se cierre.
- **Ajustes restringidos (HyperOS 2 / Android 14 o posterior):** Administrar aplicaciones → Music Interface → ⋮ → *Permitir ajustes restringidos*.
- **Botón de ajustes rápidos:** desliza hacia abajo desde la esquina superior derecha → toca el botón de editar (✏️ o el de ordenar) → añade **Música en bloqueo**.

</details>

<details>
<summary><b>OnePlus, OPPO, realme — OxygenOS / ColorOS / realme UI</b></summary>

- **Batería:** Ajustes → Aplicaciones → Gestión de aplicaciones → Music Interface → **Uso de batería** → activa las opciones que permiten la actividad en segundo plano y el inicio automático (en algunas versiones está en *Batería → Más ajustes → Optimizar el uso de la batería*: elige no optimizar Music Interface).
- **Inicio automático:** Ajustes → Aplicaciones → **Inicio automático** → Music Interface → activado.
- **Ventanas flotantes / pantalla de bloqueo:** Gestión de aplicaciones → Music Interface → Permisos → permite *Mostrar sobre otras aplicaciones* si aparece.
- **Bloquéala en recientes:** aplicaciones recientes → ⋮ o mantén pulsada Music Interface → **Bloquear**.
- **Ajustes restringidos:** Gestión de aplicaciones → Music Interface → ⋮ → *Permitir ajustes restringidos*.

</details>

<details>
<summary><b>vivo, iQOO — Funtouch OS / OriginOS</b></summary>

- **Segundo plano:** Ajustes → Batería → busca la gestión del consumo de energía en segundo plano → Music Interface → **Permitir**.
- **Inicio automático:** i Manager (o Ajustes → Aplicaciones) → gestor de aplicaciones → gestor de inicio automático → Music Interface → activado.
- **Pantalla de bloqueo:** Ajustes → Aplicaciones → Music Interface → Permisos → permite mostrar en la pantalla de bloqueo y mostrar ventanas emergentes.
- **Bloquéala en recientes:** aplicaciones recientes → desliza hacia abajo sobre Music Interface (aparece un candado).

</details>

<details>
<summary><b>Huawei, Honor — EMUI / MagicOS</b></summary>

- **Inicio de aplicaciones:** Ajustes → Batería → **Inicio de aplicaciones** → Music Interface → desactiva *Gestionar automáticamente* y activa a mano **inicio automático, inicio secundario y ejecución en segundo plano**.
- **Optimización de batería:** Ajustes → Aplicaciones → Music Interface → Batería → no permitas que optimice la app.
- **Pantalla de bloqueo:** información de la app → Notificaciones → permite las notificaciones en la pantalla de bloqueo.
- Nota: los Huawei sin servicios de Google no pueden usar YouTube Music de forma oficial, pero la app funciona con cualquier otra app de música que tengas (Spotify, Huawei Música…).

</details>

<details>
<summary><b>Motorola (Hello UI / My UX), Nothing OS, Sony, ASUS, Fairphone y otros</b></summary>

Son muy parecidos a Android puro:

- **Batería:** Ajustes → Aplicaciones → Music Interface → Batería → **Sin restricciones** (o *No optimizar*).
- **Notificaciones a pantalla completa:** Ajustes → Aplicaciones → Acceso especial de aplicaciones → Notificaciones a pantalla completa → activado.
- **Ajustes restringidos:** información de la app → ⋮ → *Permitir ajustes restringidos*.
- **ASUS:** revisa también el gestor de inicio automático de *Mobile Manager*.
- **Sony:** comprueba también en Ajustes → Batería que el *modo STAMINA* no la está limitando.

</details>

### Si algo falla

| Problema | Solución |
|---|---|
| El interruptor de **Acceso a notificaciones** sale en gris | Permite los *ajustes restringidos* (paso 2). |
| El reproductor **no aparece nunca** | Comprueba que en la app ya no sale ninguna de las tres tarjetas de permisos, que *Música en bloqueo* está activado y que tu app de música tiene algo cargado (sonando o en pausa). |
| **Deja de aparecer al cabo de un rato** | El ahorro de batería la ha cerrado: sigue la sección de tu sistema y abre la app una vez. |
| Aparece, pero **me pide desbloquear** al tocarlo | Toca los controles del reproductor, no el fondo vacío; solo el botón *Desbloquear* desbloquea el móvil. |
| Lo cerré con la ✕ y no vuelve | Es lo esperado: la ✕ desactiva el modo. Vuelve a activarlo desde el botón de ajustes rápidos o desde la app. |
| No cargan las carátulas de la cola | Necesitan internet. Todo lo demás funciona sin conexión. |
| Quiero quitarlo del todo | Desactiva *Música en bloqueo* o desinstala la app. |

En [dontkillmyapp.com](https://dontkillmyapp.com) (en inglés) hay capturas de estos ajustes de batería para casi todas las marcas.

## Privacidad

- Permisos: acceso a notificaciones (para controlar tu app de música), notificaciones y notificaciones a pantalla completa (para abrir el reproductor sobre la pantalla de bloqueo) e internet (solo para las carátulas de la cola).
- Nada sale de tu móvil salvo las peticiones de esas carátulas a los servidores de imágenes de Google (solo por HTTPS, sin cookies y sin cuenta).
- Sin analíticas, sin anuncios y sin copias de seguridad de tus datos.

## Compílala tú

```bash
./gradlew :app:assembleDebug
```

Las versiones de release se firman en GitHub Actions al subir una etiqueta `v*`; la clave de firma nunca se guarda en este repositorio.
