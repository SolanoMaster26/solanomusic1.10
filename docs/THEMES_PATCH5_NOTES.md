# temas-05: marco de carátula

Va después de temas-04. Añade `player.cover.frame` al manifiesto:

```json
"player": {
  "cover": {
    "frame": { "image": "marco-polaroid.png", "left": 0.07, "top": 0.05, "right": 0.93, "bottom": 0.74 }
  }
}
```

- `image`: PNG con la ventana transparente (por donde se ve la carátula). Cintas, corazón y etiqueta van dibujados en el propio PNG.
- `left/top/right/bottom`: dónde está esa ventana dentro del PNG, en fracciones (0 = borde izquierdo/superior, 1 = derecho/inferior). La ventana puede ser rectangular (la de un polaroid es más ancha que alta): el PNG se escala para que la ventana tenga el ancho de la carátula y el borde del propio marco tapa lo que sobra.
- La app escala el PNG para que la ventana coincida con la carátula, así que calza en cualquier pantalla.
- El marco sigue a la carátula (encogimiento en pausa, deslizar para cambiar) y se oculta al plegar el reproductor, abrir letra/cola o en modo vídeo.
- Para que Ado quede detrás de la carátula, ponla en `player.stickers` (se dibuja sobre el fondo y bajo la carátula).
- Nota: `front` solo funciona en `floating` (toda la app), no en `player.stickers`.
- El marco también sigue a `cover.scale`.
- `cover.offsetX` / `cover.offsetY` (dp, -200..200) mueven la carátula desde su sitio habitual; el título y los controles no se mueven. El marco va con ella.
