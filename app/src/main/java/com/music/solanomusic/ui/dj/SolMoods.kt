package com.music.solanomusic.ui.dj

/** How Sol talks. NORMAL keeps the regular lines; the others mix lines of their own in. */
enum class SolMood(val key: String, val es: String, val en: String) {
    NORMAL("normal", "Normal", "Normal"),
    CHILL("chill", "Relajado", "Chill"),
    HYPE("hype", "Hype", "Hype"),
    ROMANTIC("romantic", "Romántico", "Romantic"),
    SARCASTIC("sarcastic", "Sarcástico", "Sarcastic"),
    ;

    companion object {
        fun fromKey(key: String?): SolMood = values().firstOrNull { it.key == key } ?: NORMAL
    }
}

/** How often Sol talks over the songs that come after the first of a block. */
enum class SolChatter(val key: String, val es: String, val en: String, val chance: Float) {
    OFF("off", "Solo al empezar", "Only at the start", 0f),
    QUIET("quiet", "Poco", "A little", 0.3f),
    NORMAL("normal", "Normal", "Normal", 0.75f),
    LOTS("lots", "Mucho", "A lot", 1f),
    ;

    companion object {
        fun fromKey(key: String?): SolChatter = values().firstOrNull { it.key == key } ?: NORMAL
    }
}

/** The lines for [mood], or null for NORMAL. Placeholders: {artista} {cancion}. */
internal fun moodLines(mood: SolMood, english: Boolean): List<String>? = when (mood) {
    SolMood.NORMAL -> null
    SolMood.CHILL -> if (english) CHILL_EN else CHILL_ES
    SolMood.HYPE -> if (english) HYPE_EN else HYPE_ES
    SolMood.ROMANTIC -> if (english) ROMANTIC_EN else ROMANTIC_ES
    SolMood.SARCASTIC -> if (english) SARCASTIC_EN else SARCASTIC_ES
}

internal val CHILL_ES = """
Sin prisa. Deja que suene {cancion}.
Respira, estírate y escucha a {artista}.
Todo tranquilo. Ahora, {cancion}.
Baja un cambio con {artista}.
Aquí no corre nadie. Va {cancion}.
Déjate flotar con {artista}.
Música suave para un momento suave: {cancion}.
Cierra los ojos un segundo. Suena {artista}.
Nada urgente. Solo {cancion}.
Calma total con {artista}.
""".trim().lines()

internal val CHILL_EN = """
No rush. Let {cancion} play.
Breathe, stretch and listen to {artista}.
All calm. Now, {cancion}.
Shift down with {artista}.
Nobody's running here. It's {cancion}.
Let yourself float with {artista}.
Soft music for a soft moment: {cancion}.
Close your eyes for a second. It's {artista}.
Nothing urgent. Just {cancion}.
Total calm with {artista}.
""".trim().lines()

internal val HYPE_ES = """
¡Sube el volumen que llega {artista}!
¡Esto se prende con {cancion}!
¡Arriba ese ánimo! Va {artista}.
¡A mover el cuerpo con {cancion}!
¡Sin frenos! Suena {artista}.
¡Que no pare la fiesta, aquí va {cancion}!
¡Energía al máximo con {artista}!
¡Prepárense, que viene {cancion}!
¡Todos arriba! Es {artista}.
¡Esta es la que estaba esperando: {cancion}!
""".trim().lines()

internal val HYPE_EN = """
Turn it up, {artista} is here!
This is about to light up with {cancion}!
Spirits up! Here's {artista}.
Get moving with {cancion}!
No brakes! It's {artista}.
Keep the party going, here's {cancion}!
Maximum energy with {artista}!
Get ready, {cancion} is coming!
Everybody up! It's {artista}.
This is the one I was waiting for: {cancion}!
""".trim().lines()

internal val ROMANTIC_ES = """
Para pensar en alguien especial: {cancion}.
Luces bajas y {artista}. El resto lo pones tú.
Esta suena a cena a media luz: {cancion}.
Hay canciones que abrazan. Esta es de {artista}.
Un suspiro con {cancion}.
Dedicada a quien tú ya sabes: {artista}.
Amor en cada nota de {cancion}.
Déjate querer por {artista}.
Esta va directo al corazón: {cancion}.
Un poco de romance, cortesía de {artista}.
""".trim().lines()

internal val ROMANTIC_EN = """
To think of someone special: {cancion}.
Low lights and {artista}. You supply the rest.
This sounds like a candlelit dinner: {cancion}.
Some songs hug you. This one's by {artista}.
A sigh with {cancion}.
Dedicated to you know who: {artista}.
Love in every note of {cancion}.
Let {artista} love you.
This goes straight to the heart: {cancion}.
A little romance, courtesy of {artista}.
""".trim().lines()

internal val SARCASTIC_ES = """
Otra vez esto. Bueno, tú mandas: {cancion}.
Claro, porque necesitábamos más {artista}.
Qué sorpresa, es {cancion}. Nadie lo vio venir.
Si {artista} te hace feliz, yo no soy quién para juzgar. Bueno, un poquito.
Sigo siendo un DJ, no un milagro. Va {cancion}.
Tu historial y yo tenemos una larga conversación. Hoy: {artista}.
Dicen que la repetición es la madre del aprendizaje. Va {cancion}.
No me pagan por opinar, pero {artista}, en serio.
Aquí tienes {cancion}. De nada.
Ah, sí, {artista}. Qué originalidad.
""".trim().lines()

internal val SARCASTIC_EN = """
This again. Fine, you're the boss: {cancion}.
Sure, because we needed more {artista}.
What a surprise, it's {cancion}. Nobody saw that coming.
If {artista} makes you happy, who am I to judge. Well, a little.
I'm still a DJ, not a miracle worker. Here's {cancion}.
Your history and I have a long conversation. Today: {artista}.
They say repetition is the mother of learning. Here's {cancion}.
I'm not paid to have opinions, but {artista}, really.
Here's {cancion}. You're welcome.
Ah yes, {artista}. How original.
""".trim().lines()
