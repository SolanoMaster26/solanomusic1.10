# Sistema de temas de SolanoMusic: estado y pendientes

Fecha: 2026-12-07
Repositorio: github.com/SolanoMaster26/solanomusic1.10
Rama: `claude/temas-etapa1` (contiene las etapas 1 y 2; `main` no se ha tocado)

## Hecho

- **Etapa 1:** instalar un tema desde zip (Ajustes → Temas), colores, fuente, esquinas y volver al diseño normal.
  Probada por César: funciona, pero casi solo se notó un cambio de color (reportó morado).
- **Etapa 2:** imagen de fondo, imágenes flotantes (float, drift, pulse, spin), estilo del mini
  reproductor con rebote y estilo de la barra inferior. **Sin compilar ni probar.**
- Tema de ejemplo: `examples/themes/solano_noche/`.

## Por revisar primero

- [ ] Compilar la etapa 2 y corregir errores.
- [ ] Instalar el nuevo `solano_noche.zip` y revisar en el teléfono.
- [ ] Averiguar de dónde salió el color morado (el tema usa verde #1ED760). Falta una captura.
- [ ] Revisar que las imágenes del frente no estorben y que la batería no sufra.

## Falta por hacer

- [ ] **Etapa 3, reproductor grande:** diseño por bloques (carátula, título, artista, progreso,
      controles, letra), disco y aguja, botones propios, fondo por capas.
- [ ] **Etapa 4, Inicio:** que el tema pueda reemplazar la pantalla, y también hojas y menús.
- [ ] **Colores y esquinas fijos:** hay cientos de líneas en `app` y `sharedUi` que no leen el tema.
- [ ] **Animaciones:** entrada al cambiar de canción, rebote al tocar, estado en pausa, ritmo, letra animada.
- [ ] **Barras Liquid Glass:** hoy un tema con `mini` o `bar` usa las barras normales.
- [ ] **Etapa 5, tienda:** `catalog.json` en GitHub, vistas previas, descarga e instalación.
      Más adelante, Discord (bot y servidor).
- [ ] **Etapa 6, editor** dentro de la app (mover, girar y cambiar tamaño).
- [ ] Ajustes por tema (elegir color, activar o quitar elementos).
- [ ] Shaders (requieren Android 13 o más).
- [ ] TV y Wear OS.
- [ ] Pruebas del lector de temas y del zip.
- [ ] Revisar los looks actuales: opciones que se aceptan pero no se aplican
      (esquinas, densidad, tinte, mini reproductor) y el look "BitChord" que no restaura valores.

## Formato del tema (manifest.json)

Obligatorio: `format` (1), `id`, `name`, `colors` (accent, background, surface, card, text,
textSecondary, outline).
Opcional: `author`, `dark`, `corners`, `font`, `background`, `floating` (máximo 8), `mini`, `bar`.

## Código principal

- `app/src/main/java/com/music/solanomusic/data/themes/`
- `app/src/main/java/com/music/solanomusic/ui/theme/Theme.kt` y `ThemeLayers.kt`
- `app/src/main/java/com/music/solanomusic/ui/screens/settings/ThemePacksPage.kt`
- Cambios en `MainActivity.kt`, `MiniPlayer.kt` y `FloatingBottomBar.kt`
