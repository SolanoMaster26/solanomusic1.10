package com.music.solanomusic.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Calls [onLongPress] when a finger rests on a spot that nothing else took (no button, no drag),
 * without moving. It never consumes the touch, so the player underneath behaves as always.
 */
internal fun Modifier.layoutPickerLongPress(onLongPress: () -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
            val timedOut = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var held = true
                while (held) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    held = change != null && change.pressed && !change.isConsumed &&
                        (change.position - down.position).getDistance() <= viewConfiguration.touchSlop
                }
            } == null
            if (timedOut) onLongPress()
        }
    }

private fun PlayerLayout.label(es: Boolean): String = when (this) {
    PlayerLayout.DEFAULT -> if (es) "Predeterminado" else "Default"
    PlayerLayout.FLOW -> "Flow"
    PlayerLayout.TURNTABLE -> if (es) "Tocadiscos" else "Turntable"
    PlayerLayout.POSTER -> if (es) "P\u00F3ster" else "Poster"
    PlayerLayout.TIMELINE -> if (es) "L\u00EDnea de tiempo" else "Timeline"
    PlayerLayout.LYRICS_STAGE -> if (es) "Escenario de la letra" else "Lyrics stage"
    PlayerLayout.CLOCK -> if (es) "Reloj grande" else "Big clock"
    PlayerLayout.WHEEL -> if (es) "Rueda t\u00E1ctil" else "Click wheel"
}

/** Bottom panel with every player style. A tap outside closes it. */
@Composable
internal fun PlayerLayoutQuickPicker(
    current: PlayerLayout,
    onPick: (PlayerLayout) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val es = java.util.Locale.getDefault().language == "es"
    Box(
        modifier
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF1C1C1E))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (es) "Estilo del reproductor" else "Player style",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PlayerLayout.values().forEach { layout ->
                    val selected = layout == current
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .clip(shape)
                            .background(Color.White.copy(alpha = if (selected) 0.22f else 0.08f))
                            .border(if (selected) 2.dp else 0.dp, if (selected) Color.White else Color.Transparent, shape)
                            .clickable { onPick(layout) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            layout.label(es),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                if (es) "Mant\u00E9n presionado en un espacio vac\u00EDo para abrir esto de nuevo."
                else "Long-press an empty spot to open this again.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
        }
    }
}