# temas-06: piezas del tema Vivarium

Va después de temas-05. Todo es dato en `manifest.json`; un tema sigue sin llevar código.
Ejemplo completo: `examples/themes/vivarium_zine/`.

## Placas de título y artista
```json
"player": { "plates": {
  "title":  { "image": "images/strip_title.png",  "textColor": "#0B1030", "center": true, "padTop": 4, "padBottom": 4 },
  "artist": { "image": "images/strip_artist.png", "textColor": "#06091A", "center": true }
} }
```
La imagen se estira detrás de la línea y sobresale `padStart/padEnd/padTop/padBottom` dp. `textColor` pinta el texto sobre la placa.

## Barra de progreso con imagen
```json
"progress": { "active": "#F1F3F8", "inactive": "#2A3C80", "style": "PILL",
              "inactiveImage": "images/prog_stripes.png", "height": 14 }
```
`inactiveImage` (parte por reproducir) y `activeImage` (parte reproducida) se estiran a todo el ancho de la barra y se recortan en el punto de reproducción. Sustituyen a los colores. `height` en dp (4..40).

## Caja de letra con forma propia
```json
"lyrics": { "stripImage": "images/lyr_fr.png", "stripHeight": 76, "stripPadStart": 30, "stripPadEnd": 24,
            "image": "images/panel.png" }
```
- `stripImage`: la línea de letra sobre la barra de progreso. La app alarga ese hueco a `stripHeight` dp, así que la barra de abajo baja un poco.
- `stripPadStart/End`: espacio para la pestaña roja y la muesca.
- `image`: opcional, fondo del panel de letra completo.

## Barra de controles
```json
"controls": { "image": "images/dock_zine.png", "height": 70 }
```
O sin imagen: `color`, `border`, `borderWidth`, `corners`, `shadow`, `shadowX`, `shadowY`, `inset`.
La barra se centra tras la fila anterior/play/siguiente; el botón de play (más alto) sobresale. `playColor` sigue pintando solo el play.

## Etiquetas fijas ("EN LECTURE", "STYLE")
Son stickers de imagen, pero ahora con `anchor` para no depender de la pantalla:
`top-start`, `top-end`, `bottom-start`, `bottom-end`, `top`, `bottom`, `start`, `end`, `center`.
Con ancla, `x` e `y` son márgenes en dp desde ese borde (derecha y abajo, positivos).
```json
{ "image": "images/header_fr.png", "anchor": "top-start", "x": 6, "y": 92, "width": 150, "animate": "none" }
```
"SUITE" va dibujada en la tira "siguiente" del tema original; la app no tiene esa tira, así que no se incluye.

## Estilos
Ajustes > Apariencia > Estilos: carrusel con el diseño normal y cada tema instalado. **Establecer** lo activa; **Editar** abre el centro de temas.
