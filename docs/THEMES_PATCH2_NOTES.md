# Temas patch 2

## Orden
Va después de temas-01. Ya incluye las cadenas: NO apliques solanomusic-temas-02-fix-strings.patch.

## Archivos nuevos
- ThemeCatalog.kt: galería remota (index.json en GitHub), descarga e instala zips.
- BuiltInThemes.kt: instala los temas que vienen dentro de la app y exporta un manifest a zip.
- ThemeEditorModels.kt: estado del editor y su conversión a manifest.json.
- ThemeHubPage.kt: pantalla con pestañas Mis temas / Descargar / Personalizar.
- ThemePacksExt.kt: instalar un tema desde un File.
- assets/themes/builtin/*.json: Noche, Claro, AMOLED, Spot.
- res/values/theme_strings_patch2.xml (inglés) y res/values-es/theme_strings_patch2.xml (español).

## Cablear
1. Hecho en temas-03: Ajustes > Temas abre ThemeHubPage.
2. Hecho en temas-03: ThemePacks.load instala los temas incluidos la primera vez.
   Los temas incluidos no se activan solos; "Volver al diseño normal" se recuerda al reabrir la app.
3. Hecho en temas-04: ThemeCoverSpec lee rotate, glow, glowRadius y scale; ThemePlayerButtons lee playColor.
4. Hecho en temas-04: la carátula gira, brilla y cambia de tamaño; el botón de play toma playColor.
   El giro usa el mismo reloj que el vinilo: se frena en pausa y se queda quieto con animaciones reducidas.

## Catálogo
https://raw.githubusercontent.com/SolanoMaster26/solano-temas/main/index.json
