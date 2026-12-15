package com.music.solanomusic.ui.dj

/**
 * Lines that use what Sol knows: how many times a song was played, how long ago, how many of one
 * artist so far, the hour, and a run of skips. Placeholders: {artista} {cancion} {n} {tiempo}.
 */
internal val REPEATED_ES = """
{cancion} ya va por {n} reproducciones. Yo no juzgo, yo pongo.
Otra vez {cancion}. Van {n} veces y sigo sin cansarme.
{n} veces con {cancion}. Esto ya es una relación seria.
Contador de {cancion}: {n}. Y subiendo.
Admitámoslo, {artista} vive en tu lista. Van {n} de {cancion}.
{n} veces {cancion}. Merece su propia estatua.
""".trim().lines()

internal val REPEATED_EN = """
{cancion} is at {n} plays. I don't judge, I just press play.
{cancion} again. {n} times and I'm still not tired of it.
{n} plays of {cancion}. This is a serious relationship now.
Play count for {cancion}: {n}. And climbing.
Let's be honest, {artista} lives in your library. {n} plays of {cancion}.
{n} times {cancion}. It deserves its own statue.
""".trim().lines()

internal val LONG_AGO_ES = """
{cancion} llevaba {tiempo} sin sonar. Bienvenida de vuelta.
Hace {tiempo} que no pasaba {cancion}. La extrañaba.
Mira lo que desenterré: {cancion}, de hace {tiempo}.
{artista} no sonaba hace {tiempo}. Hora de saludar.
Esta canción dormía desde hace {tiempo}: {cancion}.
Tiempo sin verte, {cancion}. Fueron {tiempo}.
""".trim().lines()

internal val LONG_AGO_EN = """
{cancion} hadn't played in {tiempo}. Welcome back.
It's been {tiempo} since {cancion}. I missed it.
Look what I dug up: {cancion}, from {tiempo} ago.
{artista} hadn't played in {tiempo}. Time to say hello.
This one was asleep for {tiempo}: {cancion}.
Long time no see, {cancion}. That was {tiempo}.
""".trim().lines()

internal val SAME_ARTIST_ES = """
Van {n} de {artista} en esta sesión. Hoy toca fan club.
{n} de {artista} y contando. Nada que explicar.
{n} de {artista} hoy. Me gusta tu fidelidad.
{artista} otra vez. Ya van {n}, y suma y sigue.
Hoy {artista} manda: {n} canciones y las que faltan.
{n} de {artista}. Que alguien le avise que ya vive aquí.
""".trim().lines()

internal val SAME_ARTIST_EN = """
That's {n} from {artista} this session. Fan club day.
{n} from {artista} and counting. No explanation needed.
{n} from {artista} today. I like your loyalty.
{artista} again. That makes {n}, and we're not done.
{artista} is in charge today: {n} songs and counting.
{n} from {artista}. Someone tell them they live here now.
""".trim().lines()

internal val NIGHT_ES = """
A esta hora, mejor bajito: {cancion}.
Madrugada, luces bajas y {artista}.
Noche cerrada. Esta va suave: {cancion}.
Para los que no duermen: {artista}.
Silencio afuera, {cancion} adentro.
La hora perfecta para {artista}.
""".trim().lines()

internal val NIGHT_EN = """
At this hour, keep it low: {cancion}.
Late night, dim lights and {artista}.
Dead of night. This one is gentle: {cancion}.
For those who can't sleep: {artista}.
Quiet outside, {cancion} inside.
The perfect hour for {artista}.
""".trim().lines()

internal val MORNING_ES = """
Buen día. Para arrancar, {artista}.
La mañana pide algo así: {cancion}.
Café en mano y {artista}. Perfecto.
Despertando con {cancion}. Buen plan.
Mañana nueva, canción nueva: {cancion}.
Que el día empiece con {artista}.
""".trim().lines()

internal val MORNING_EN = """
Good morning. To start, {artista}.
The morning calls for something like this: {cancion}.
Coffee in hand and {artista}. Perfect.
Waking up with {cancion}. Good plan.
New morning, new song: {cancion}.
Let the day start with {artista}.
""".trim().lines()

/** Said when three songs in a row were skipped, before a fresh block. */
internal val SKIPS_ES = """
Entendido, esto no era lo tuyo. Cambio de aire con {artista}.
Tres saltos seguidos. Mensaje recibido. Va {cancion}.
Okey, okey, otro rumbo: {artista}.
No te convencía nada, ¿eh? Probemos con {cancion}.
Ajusto el rumbo. Ahora, {artista}.
Sol anotó: nada de eso. Va {cancion}.
""".trim().lines()

internal val SKIPS_EN = """
Got it, that wasn't your thing. Changing the air with {artista}.
Three skips in a row. Message received. Here's {cancion}.
Okay, okay, new direction: {artista}.
Nothing was clicking, huh? Let's try {cancion}.
Adjusting course. Now, {artista}.
Sol took notes: none of that. Here's {cancion}.
""".trim().lines()

/** Said when the person asked for something and Sol starts it. */
internal val REQUEST_ES = """
Pedido recibido. Empieza {artista}.
Marchando. Primero, {cancion}.
Eso está hecho. Va {artista}.
Como mandes. Abre {cancion}.
Anotado. Suena {artista}.
A tus órdenes. Arrancamos con {cancion}.
Va, nos quedamos en ese estilo. Arranca {cancion}.
Elegí {cancion} porque va con lo que pediste.
Te sigo poniendo de ese tipo. Abre {artista}.
Primero tus fuentes; si se acaban, busco algo que combine.
Queda claro: {cancion}, y seguimos por ahí.
Listo, esta tiene el ambiente que pediste: {cancion}.
""".trim().lines()

internal val REQUEST_EN = """
Request received. Starting with {artista}.
Coming right up. First, {cancion}.
Consider it done. Here's {artista}.
You got it. Opening with {cancion}.
Noted. Playing {artista}.
At your service. We start with {cancion}.
Got it, we'll stay with that style. Starting with {cancion}.
I picked {cancion} because it fits what you asked for.
I'll keep playing this kind of music. Here's {artista}.
I'll start with your sources, then find something that fits.
Understood: {cancion}, and we'll keep that direction.
This one fits the mood you asked for: {cancion}.
""".trim().lines()
