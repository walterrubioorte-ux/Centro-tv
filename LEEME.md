# Centro TV: app gratuita para el televisor

App para Android TV o Google TV que muestra tus sitios a pantalla completa, rotándolos cada 10 minutos.
Cada sitio se abre directo, como en un navegador normal, así que el inicio de sesión de AgriExplorer y DeepAgro funciona y queda guardado.

## 1. Compilar la app gratis con GitHub (una sola vez)

1. Creá una cuenta gratuita en https://github.com
2. Arriba a la derecha tocá **+ → New repository**. Ponele de nombre `centro-tv`, elegí **Public** y tocá **Create repository**.
3. Tocá **uploading an existing file** y arrastrá **todo el contenido** de esta carpeta, incluida la carpeta `.github`. Después tocá **Commit changes**.
   - Si la carpeta `.github` no se sube, hacé **Add file → Create new file**, escribí como nombre `.github/workflows/compilar.yml`, pegá el contenido de ese archivo y guardá.
4. Entrá a la pestaña **Actions**. Vas a ver "Compilar app Centro TV" en marcha; tarda unos 3 a 5 minutos. Cuando aparece el tilde verde, ya está.
5. La app queda publicada en:
   `https://github.com/TU-USUARIO/centro-tv/releases/download/ultima/centro-tv.apk`

## 2. Instalarla en el TV TCL

1. En el TV abrí Google Play e instalá **Downloader** (de AFTVnews), que es gratis.
2. En Downloader escribí la dirección del punto 5 y descargá el archivo.
3. El TV te va a pedir permiso para "instalar apps desconocidas" desde Downloader. Aceptá e instalá.
4. **Centro TV** aparece en el inicio del TV. Abrila.

## 3. Uso con el control remoto

| Botón | Qué hace |
|---|---|
| ATRÁS o MENÚ | Abre el menú: siguiente, anterior, pausa, recargar, configurar sitios, salir |
| CANAL + / CANAL − | Sitio siguiente / anterior |
| PLAY/PAUSA | Pausa o sigue la rotación |

- **Primera vez:** cuando aparezcan AgriExplorer y DeepAgro, iniciá sesión con un mouse o teclado USB enchufado al TV. La sesión queda guardada.
- Mientras usás una página, la rotación se frena 5 minutos.
- **Configurar sitios** (desde el menú): un sitio por renglón, con el formato `Nombre | dirección | minutos`.
- Si los sitios se ven muy chicos o muy grandes, cambiá el **Zoom** en la configuración. Probá 100, 125 o 150.
- Si no se abre sola al encender el TV, en Configurar sitios tocá **"Permitir que se abra sola al encender"** y habilitá el permiso.

## Para cambiar algo de la app

Pedile a Claude los cambios, subí los archivos nuevos al mismo repositorio y GitHub vuelve a compilar.
Instalá la versión nueva encima de la anterior: los sitios y las sesiones se conservan.
