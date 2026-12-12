# Temas patch 1 — Mis temas

## Orden
Va después de solanomusic-temas.patch (que crea ThemePacks.kt, ThemePacksPage.kt y ThemeLayers.kt).

## Qué hace
- ThemePacks.kt: guarda varios temas a la vez, recuerda el activo (setActive), borra uno (remove(pack)) o todos (removeAll).
- ThemePacksPage.kt: galería de tarjetas con vista previa, check en el activo y botón de borrar.
- ThemeImageLoading.kt: rememberThemeImage decodifica en segundo plano; rememberThemeAnimated(file, play) permite pausar gifs.
- ThemeLayers.kt: se quita el rememberThemeImage síncrono viejo (ya lo hace este parche, no hay que tocar nada a mano).
- theme_pack_strings.xml: añade theme_pack_empty y theme_pack_delete (inglés en values/, español en values-es/).

## Pendiente opcional
En FloatingImage puedes usar rememberThemeAnimated(file, play = animate) para pausar gifs con animaciones reducidas.
