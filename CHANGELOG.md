# Cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/); versiones según [SemVer](https://semver.org/lang/es/).

## [Sin publicar]

### Añadido
- Archivo: las notas archivadas salen de las listas, los recuentos, las etiquetas y el widget, pero se conservan y se sincronizan. Vista «Archivo» en el inicio y acción en el menú de la nota y en la selección múltiple. La importación de Google Keep conserva las notas archivadas.
- Bloqueo por nota con huella, cara o PIN: en las listas solo se ve el título, no se busca por su contenido y el widget y los recordatorios no muestran su texto.
- Búsquedas guardadas en el inicio (botón de marcador en la barra de búsqueda).
- Orden manual: nueva opción «Manual» para colocar las notas arrastrándolas, y «Subir»/«Bajar» en el menú de cada carpeta. Se guarda en el dispositivo.
- Tareas: asa para reordenarlas arrastrando (con sus subtareas), menú (subir, bajar, duplicar, convertir en texto, eliminar) y «Mover las marcadas al final».
- Botones de sangría en la barra de formato para anidar subtareas y sublistas.
- Autocompletado al escribir `[[` (notas) y `#` (etiquetas).
- Buscar y reemplazar dentro de la nota.
- Ver y editar el Markdown sin formato.
- Dictado por voz desde la barra de formato.
- «Añadir a Mis Notas» en el menú de selección de texto de cualquier app.
- Widget de una sola nota, con tareas que se marcan desde la pantalla de inicio.
- Recordatorios que se repiten cada día, semana, mes o año.
- Exportar una nota a Markdown (.md) o a PDF.
- Seleccionar y copiar texto en modo lectura (y en el historial de versiones) con una pulsación larga, sin pasar a editar.

### Cambiado
- Sincronización más rápida: las notas, carpetas y adjuntos se descargan y se suben varios a la vez, y comprobar que no hay cambios necesita menos peticiones. La fusión y la detección de conflictos no cambian; si el servidor se satura, se sigue de uno en uno.
- El menú de una tarea (subir, bajar, duplicar…) se abre tocando su asa; la pulsación larga sirve ahora para seleccionar texto.

### Corregido
- Cambiar de cuenta de Nextcloud fallaba con «No se encuentra el nombre del servidor»: al pegar la dirección nueva junto a la que ya había en el campo se formaba un servidor inexistente (ahora la sustituye), y tras iniciar sesión en el navegador se usaba el nombre que da el servidor, que puede ser interno. El error indica ahora qué servidor se ha buscado.
- Al cambiar la dirección del servidor o desconectar la cuenta ya no se conservan los datos del inicio de sesión anterior.
- La primera letra de un elemento nuevo de una lista de tareas o viñetas empieza en mayúscula.
- Al tocar el texto para editar, el teclado ya no tapa la línea tocada; el título de una nota nueva queda a la vista.

### Seguridad
- El inicio de sesión de Nextcloud en el navegador comprueba que las direcciones que da el servidor usen HTTPS. Con un proxy mal configurado, la contraseña de aplicación podía viajar sin cifrar.

## [1.0.2] - 2026-11-24

### Añadido
- Cifrado v3 opcional (Ajustes → Sincronización → Cifrado): Argon2id, cifrado en sobre, clave de recuperación, cambio de contraseña maestra, rotación de la clave de datos, relleno de los ficheros a 512 bytes y lápidas cifradas. Las cuentas siguen en v2 hasta que el usuario actualiza.
- Protección contra vueltas atrás en v3: contador `rev` por fichero y `manifest.json` cifrado; si el servidor devuelve una versión anterior, no se aplica y se avisa en Ajustes.
- Inicio de sesión de Nextcloud en el navegador (Login Flow v2): ya no hace falta crear ni copiar la contraseña de aplicación.
- Servidores WebDAV genéricos (Synology, Seafile, Koofr, oCIS, rclone, Apache…), además de Nextcloud y ownCloud.
- «Probar conexión»: diagnóstico paso a paso (DNS, certificado, credenciales, carpeta, escritura, `If-Match`, listado y contenido).
- Certificados de confianza propios: confiar en un certificado autofirmado tras ver su huella SHA-256, o importar el de tu CA.
- HTTP sin cifrar permitido solo en la red local, con aviso.
- Etiquetas con `#hashtags` dentro del texto (con subetiquetas `#a/b`): sección en el inicio, filtro, chips en las tarjetas y resaltado en el lector y el editor.
- Búsqueda con operadores: `"frase exacta"`, `-excluir` y `#etiqueta`.
- Historial de versiones de cada nota, guardado en el dispositivo, con vista previa y restauración.
- Modo sin cifrar compatible con Nextcloud Notes: notas como ficheros `.md` legibles en `Notes/`, carpetas como directorios, adjuntos en `.attachments/`; sincroniza ediciones, notas nuevas, renombrados (también los hechos en el servidor) y borrados, con fusión a tres bandas y papelera.
- Herramienta de línea de comandos `tools/misnotas-decrypt` (Python): descifra la carpeta del servidor (v1, v2 y v3, con contraseña o clave de recuperación) y la exporta a Markdown sin la app.
- Importar desde Google Keep (Takeout), Joplin (.jex), Evernote (.enex), Simplenote y Standard Notes (copia sin cifrar), con carpetas, tareas, adjuntos, fechas y etiquetas como #hashtags.
- Enlaces entre notas `[[Título]]` / `[[Título|texto]]`, botón «Enlazar nota» en la barra de formato y sección «Enlazada desde».
- Plantillas: carpeta de plantillas en Ajustes y «Usar plantilla» en el menú de la nota, con `{{fecha}}`, `{{hora}}` y `{{datetime}}`.
- Adjuntar cualquier archivo (PDF, audio, documentos…, hasta 25 MB): se cifra y sincroniza como las imágenes, se abre con la app que elijas y se conserva al exportar e importar.
- Widget de la pantalla de inicio (nota nueva y notas fijadas y recientes; las oculta si la app está bloqueada).
- Mosaico de ajustes rápidos «Nueva nota».
- Recordatorios por nota, con notificación; se reprograman al reiniciar y no muestran el contenido con el bloqueo activado.
- Fusión a tres bandas al sincronizar: los cambios simultáneos en líneas distintas se combinan sin crear copias «(conflicto)»; si solo difieren carpeta, color o fijado, gana lo más reciente.
- Copia de seguridad automática en ZIP al conectar una cuenta de Nextcloud, antes de la primera sincronización (en `Descargas/MisNotas`; en Android 8-9, en la carpeta de la app).
- Freno ante borrados masivos: si el servidor quiere borrar o mandar a la papelera de golpe muchas notas visibles, se conservan, se vuelven a subir y se avisa en Ajustes.

### Corregido
- Al reconectar una cuenta, las notas que ya estaban sincronizadas podían sobrescribirse con la versión del servidor o borrarse si allí había una lápida. Ahora se tratan como cambios locales: si difieren se conservan ambas versiones.
- Una sincronización en segundo plano ya no puede colarse mientras se conecta una cuenta.
- Cerrar una nota ya no deshace los cambios de carpeta, color o fijado hechos desde otro dispositivo o desde la lista (panel lateral en tablets y plegables) mientras estaba abierta.
- Las imágenes recibidas por sincronización o importadas conservan su tipo real (PNG, JPEG, GIF, WebP) y se exportan con la extensión correcta.
- Las fotos con orientación EXIF "transpuesta" o "transversa" ya no salen giradas.
- Al aplicar una lista o numeración a varias líneas, las líneas vacías se respetan.
- El texto compartido desde otras apps con saltos de línea de Windows se normaliza.
- La sincronización en segundo plano deja de reintentar sin fin ante errores de la bóveda.

## [1.0.0] - 2026-11-08

Primera versión pública.

### Añadido
- Sincronización v2 con Nextcloud: detección de cambios por ETag, subidas con `If-Match` y nueva ronda automática si el servidor cambió mientras tanto.
- `keyinfo.json` en el servidor: la misma contraseña maestra funciona en todos los dispositivos y una contraseña incorrecta se rechaza antes de subir nada.
- Conflictos sin pérdida de datos: se conservan ambas versiones como "(conflicto)".
- Los borrados se propagan entre dispositivos (lápidas) y la papelera se sincroniza.
- Imágenes como adjuntos cifrados independientes.
- Sincronización periódica en segundo plano (WorkManager) y al volver a la app.
- Markdown: bloques de código, listas numeradas, listas anidadas y enlaces.
- Estado de la última sincronización y sección "Acerca de" en Ajustes.
- Interfaz traducida a español, inglés, francés, alemán e italiano, con selector de idioma en Ajustes ("Idioma del sistema" por defecto). En Android 13+ usa el idioma por aplicación del sistema.
- Licencia GPL v3, README, guía de contribución, política de seguridad y CI.
- Editor: deshacer y rehacer, continuación automática de listas al pulsar Intro (y salir de la lista con un elemento vacío), formato que se aplica a la línea o selección (y se quita al repetirlo), botones de lista numerada y enlace, varias imágenes a la vez y tiempo de lectura.
- Menú de la nota: compartir con otras apps, copiar el texto, duplicar, cambiar color (ahora los 9 colores) y mover de carpeta.
- Selección múltiple con pulsación larga para fijar, colorear, mover, borrar o restaurar varias notas.
- "Deshacer" tras mover notas a la papelera.
- Ordenar notas por fecha de modificación o por título; la vista de cuadrícula/lista y el orden se recuerdan.
- Búsqueda sin distinguir acentos, con varias palabras y resaltado de coincidencias; buscador global en la pantalla principal.
- Botón "Nueva nota" en la pantalla principal y acceso directo en el icono de la app.
- Crear notas desde "Compartir" en otras apps (texto e imágenes).
- Exportar todas las notas a un ZIP de Markdown (con carpetas, imágenes y metadatos) e importar `.zip`, `.md` y `.txt`.
- Bloqueo de la app con huella, cara o PIN, que también oculta las notas en las apps recientes (Android 13+).
- Tema claro, oscuro o del sistema.
- Vaciado automático de la papelera a los 30 días (se puede desactivar).
- Tablas Markdown, enlaces en direcciones web sueltas y visor de imágenes con zoom.
- Progreso de las listas de tareas en las tarjetas, fechas relativas ("hace 5 min") y estados vacíos ilustrados.
- Pantalla de Ajustes completa (Apariencia, Privacidad, Notas, Copia de seguridad, Sincronización, Idioma).
- Diseño de la familia "Mis Apps", compartido con Mis Podcast: tipografías Outfit e Inter, cabecera con saludo según la hora y resumen, secciones con el color de la marca y pantalla de arranque con el verde del logo.
- Opción de negro puro (AMOLED) para el modo oscuro.
- Compatibilidad con móviles plegables y tablets: con 600 dp o más de ancho (plegable abierto, tablet o móvil en horizontal) la lista de notas y el editor se muestran en dos paneles; al plegar, la nota abierta pasa a pantalla completa sin perder cambios. El texto y los ajustes se limitan a un ancho cómodo de lectura.

### Cambiado
- Todo el contenido de cada nota (también carpeta, color y fechas) va cifrado en un único bloque vinculado a su id.
- PBKDF2 sube a 600.000 iteraciones en cuentas nuevas.
- Imágenes de hasta 1600 px (antes 800 px).
- Las notas ya no se incluyen en la copia de seguridad en la nube de Google.
- Las fechas se muestran con el formato del idioma activo.
- El icono de la app es ahora el logo de Mis Notas (antes se veía el icono genérico de Android), con versión monocroma para los iconos temáticos.
- Las notas que se quedan vacías al salir del editor ya no se guardan; si tenían contenido van a la papelera (con "Deshacer").
- Las carpetas sin color usan el color de acento de la app.
- El color principal pasa a ser el verde del logo (antes, azul) y el modo oscuro usa gris oscuro por defecto.

### Corregido
- Las ediciones se guardan también con el gesto "atrás" y al salir de la app.
- Una sincronización ya no sobrescribe lo que estás escribiendo.
- Las notas nuevas ya no se duplican al guardarse varias veces.
- La papelera ya no se vaciaba sola al sincronizar.
- Recibir una carpeta desde el servidor ya no sacaba sus notas de ella.
- Abrir y cerrar una nota ya no cambia su fecha de modificación.
- Derivar la clave ya no bloquea la interfaz.
- Una carpeta podía moverse dentro de una de sus subcarpetas, creando un ciclo que la hacía desaparecer de la lista.
- La paleta de colores se salía del diálogo de carpetas en pantallas estrechas.
- Los botones de título, lista, tarea y cita insertaban el marcador en mitad de la línea.
- `nombres_con_guiones_bajos` se mostraban en cursiva.
- La búsqueda seguía activa al volver atrás con el gesto del sistema.
- El título de una carpeta abierta no se actualizaba al renombrarla.
- La barra superior de la lista de notas quedaba bajo la barra de estado.
- Destello blanco al abrir la app en modo oscuro.
- Los avisos se quedaban en cola en lugar de sustituirse.

### Migración desde 1.0
- La base de datos local se migra sin pérdida de datos.
- Los ficheros antiguos del servidor se leen y se reescriben en el formato nuevo. Actualiza primero el dispositivo donde configuraste la cuenta.
