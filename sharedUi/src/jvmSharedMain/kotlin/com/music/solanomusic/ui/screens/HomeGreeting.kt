package com.music.solanomusic.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.music.solanomusic.ui.components.PAGE_GUTTER
import java.time.LocalTime
import java.util.Locale
import kotlin.random.Random

/** Picked once per app launch, so the phrase does not change when you switch tabs and come back. */
private val launchSeed = Random.nextInt(0, Int.MAX_VALUE)

private val phrasesEs = listOf(
    "Que la música te acompañe hoy.",
    "Hoy suena bien. Tú pones la canción.",
    "Cada día tiene su canción. Encuentra la de hoy.",
    "Qué bueno verte por aquí.",
    "Una canción a la vez, así se arregla el día.",
    "La música dice lo que a veces no sabes cómo decir.",
    "Dale play a lo que te haga sonreír.",
    "Respira hondo y deja que suene algo bonito.",
    "Tu banda sonora te está esperando.",
    "Hay una canción para este momento.",
)

private val phrasesEn = listOf(
    "May music keep you company today.",
    "Today sounds good. You pick the song.",
    "Every day has its song. Find today's.",
    "So good to see you here.",
    "One song at a time, that's how a day gets better.",
    "Music says what words sometimes can't.",
    "Press play on whatever makes you smile.",
    "Take a deep breath and let something lovely play.",
    "Your soundtrack is waiting for you.",
    "There's a song for this moment.",
)

/**
 * A warm greeting with the listener's first name, and a kind phrase that stays the same until the
 * app is opened again. Without a signed-in name it greets without one.
 */
@Composable
internal fun HomeGreeting(name: String?, modifier: Modifier = Modifier) {
    val spanish = remember { Locale.getDefault().language == "es" }
    val hour = remember { LocalTime.now().hour }
    val first = name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
    val hello = if (spanish) {
        when (hour) { in 5..11 -> "Buenos días"; in 12..19 -> "Buenas tardes"; else -> "Buenas noches" }
    } else {
        when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    }
    val phrases = if (spanish) phrasesEs else phrasesEn
    val phrase = phrases[launchSeed % phrases.size]
    Column(modifier.padding(horizontal = PAGE_GUTTER, vertical = 4.dp)) {
        Text(
            text = if (first != null) "$hello, $first" else hello,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = phrase,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
    }
}
