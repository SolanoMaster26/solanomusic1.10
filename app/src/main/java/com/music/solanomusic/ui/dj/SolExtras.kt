package com.music.solanomusic.ui.dj

/**
 * Extra lines for Sol. Placeholders: {artista} {cancion} {tiempo} {nombre}. Lines with {nombre} are only
 * used when the person has set a name.
 */

/** Lines for special days (see SolDj.specialLines), and for how long the session has lasted. */
internal val CHRISTMAS_ES = """
Feliz Navidad. Para brindar, {artista}.
Hoy hasta la música se pone navideña: {cancion}.
Noche de paz y buena música con {artista}.
Que la Navidad suene así: {cancion}.
Un regalo para tus oídos: {artista}.
Brindemos con {cancion}. ¡Feliz Navidad!
""".trim().lines()

internal val CHRISTMAS_EN = """
Merry Christmas. To celebrate, {artista}.
Even the music gets festive today: {cancion}.
A silent night and good music with {artista}.
May Christmas sound like this: {cancion}.
A gift for your ears: {artista}.
Let's toast with {cancion}. Merry Christmas!
""".trim().lines()

internal val NEWYEAR_ES = """
Cierre de año con {cancion}.
Año nuevo, música nueva. Va {artista}.
Que el nuevo año empiece sonando a {cancion}.
Un brindis por lo que viene: {artista}.
Despedimos el año con {cancion}.
¡Feliz año! Esta es de {artista}.
""".trim().lines()

internal val NEWYEAR_EN = """
Closing out the year with {cancion}.
New year, new music. Here's {artista}.
May the new year start sounding like {cancion}.
A toast to what's coming: {artista}.
Saying goodbye to the year with {cancion}.
Happy new year! This one's by {artista}.
""".trim().lines()

internal val VALENTINE_ES = """
Día del Cariño. Para dedicar: {cancion}.
Hoy el amor manda, y suena {artista}.
Una para quien quieres: {cancion}.
Feliz 14, con {artista}.
Amor y amistad en una canción: {cancion}.
Para compartir hoy: {artista}.
""".trim().lines()

internal val VALENTINE_EN = """
Valentine's Day. One to dedicate: {cancion}.
Love is in charge today, and it's {artista}.
One for someone you care about: {cancion}.
Happy Valentine's, with {artista}.
Love and friendship in one song: {cancion}.
To share today: {artista}.
""".trim().lines()

internal val MONDAY_ES = """
Lunes: se sobrevive con buena música. Va {cancion}.
Empezamos la semana con {artista}.
Ánimo, que los lunes también se pasan: {cancion}.
Lunes, pero con {artista}. Se lleva mejor.
Semana nueva, ritmo nuevo: {cancion}.
Arrancar el lunes con {artista}, buena idea.
""".trim().lines()

internal val MONDAY_EN = """
Monday: survived with good music. Here's {cancion}.
Starting the week with {artista}.
Hang in there, Mondays pass too: {cancion}.
Monday, but with {artista}. It goes down easier.
New week, new rhythm: {cancion}.
Starting Monday with {artista}, good call.
""".trim().lines()

internal val FRIDAY_ES = """
Viernes al fin. Va {cancion}.
Se acaba la semana con {artista}.
Viernes de buena música: {cancion}.
Ya casi es fin de semana. Suena {artista}.
Hoy es viernes y {artista} lo sabe.
Que empiece el fin de semana con {cancion}.
""".trim().lines()

internal val FRIDAY_EN = """
Friday at last. Here's {cancion}.
The week winds down with {artista}.
Friday means good music: {cancion}.
Almost the weekend. It's {artista}.
It's Friday and {artista} knows it.
Let the weekend begin with {cancion}.
""".trim().lines()

internal val WEEKEND_ES = """
Fin de semana, sin prisa: {cancion}.
Hoy se escucha con calma a {artista}.
Sábado o domingo, da igual: suena {cancion}.
Día libre, música buena: {artista}.
Sin alarma y con {cancion}.
El fin de semana se disfruta con {artista}.
""".trim().lines()

internal val WEEKEND_EN = """
Weekend, no rush: {cancion}.
Today we listen calmly to {artista}.
Saturday or Sunday, no difference: {cancion} plays.
Day off, good music: {artista}.
No alarm and {cancion}.
The weekend is best enjoyed with {artista}.
""".trim().lines()

internal val SESSION_ES = """
Ya llevamos {tiempo} juntos. Va {cancion}.
{tiempo} de música y seguimos. Suena {artista}.
Con {tiempo} encima, no me canso. Va {cancion}.
{tiempo} escuchando juntos. Esto ya es costumbre: {artista}.
Llevamos {tiempo} en la cabina. Va {cancion}.
El reloj marca {tiempo} y suena {artista}.
""".trim().lines()

internal val SESSION_EN = """
We've been at it for {tiempo}. Here's {cancion}.
{tiempo} of music and still going. It's {artista}.
That's {tiempo} so far, and I'm not tired. Here's {cancion}.
{tiempo} listening together. This is a habit now: {artista}.
{tiempo} in the booth. Here's {cancion}.
The clock says {tiempo} and {artista} is playing.
""".trim().lines()

internal val NAME_ES = """
Esta va para ti, {nombre}: {cancion}.
{nombre}, te va a gustar esta: {artista}.
Sin presión, {nombre}. Va {cancion}.
Para ti, {nombre}, con cariño: {artista}.
{nombre}, sube el volumen. Suena {cancion}.
Te conozco, {nombre}. Esto es de {artista}.
Aquí tienes, {nombre}: {cancion}.
{nombre}, hoy elijo esta: {artista}.
Dedicada a {nombre}: {cancion}.
Anda, {nombre}, canta conmigo: {artista}.
""".trim().lines()

internal val NAME_EN = """
This one's for you, {nombre}: {cancion}.
{nombre}, you're going to like this one: {artista}.
No pressure, {nombre}. Here's {cancion}.
For you, {nombre}, with love: {artista}.
{nombre}, turn it up. Here's {cancion}.
I know you, {nombre}. This one's by {artista}.
Here you go, {nombre}: {cancion}.
{nombre}, today I pick this one: {artista}.
Dedicated to {nombre}: {cancion}.
Come on, {nombre}, sing along: {artista}.
""".trim().lines()

internal val BYE_ES = """
Nos vemos pronto, {nombre}. Sol se despide.
Hasta la próxima. Fue un gusto.
Apago la cabina. Cuídate.
Gracias por escuchar conmigo. Hasta luego.
Sol fuera. Vuelve cuando quieras, {nombre}.
Descansa esos oídos. Nos vemos.
Fue buena tanda. Hasta pronto.
Cierro la cabina. Que la música te acompañe, {nombre}.
""".trim().lines()

internal val BYE_EN = """
See you soon, {nombre}. Sol signing off.
Until next time. It was a pleasure.
Turning off the booth. Take care.
Thanks for listening with me. See you later.
Sol out. Come back whenever you like, {nombre}.
Rest those ears. See you.
That was a good set. Talk soon.
Closing the booth. May the music stay with you, {nombre}.
""".trim().lines()

internal val RESUME_ES = """
¿Ya volviste? Te esperaba.
Aquí seguimos. Dale play a la vida.
De vuelta a la música. Qué bueno.
Te extrañé un ratito, {nombre}.
Seguimos donde lo dejamos.
Bienvenido de vuelta a la cabina.
Justo a tiempo, que lo bueno sigue.
Volvemos con todo, {nombre}.
""".trim().lines()

internal val RESUME_EN = """
You're back? I was waiting.
Still here. Hit play on life.
Back to the music. Good to have you.
I missed you for a minute, {nombre}.
Picking up where we left off.
Welcome back to the booth.
Right on time, the good stuff continues.
We're back, {nombre}.
""".trim().lines()
