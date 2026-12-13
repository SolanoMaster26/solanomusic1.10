package com.music.solanomusic.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colours offered wherever a Look setting takes a free colour. */
internal val SwatchColors: List<Int> = listOf(
    0xFFFFFFFF, 0xFFFF4D8D, 0xFFFF453A, 0xFFFF9F0A, 0xFFFFE600, 0xFF30E65A,
    0xFF00D5E0, 0xFF0A84FF, 0xFF5E5CE6, 0xFFB44CFF, 0xFFFF6FD8, 0xFF000000,
).map { it.toInt() }

/**
 * A row-wrapped set of colour dots plus a hex field (#RRGGBB) for anything not in the list.
 * [selected] is an ARGB int; [allowDefault] adds a first dot that sends 0 ("use the default").
 */
@Composable
internal fun ColorChooser(
    selected: Int,
    onSelect: (Int) -> Unit,
    allowDefault: Boolean = false,
) {
    var hex by remember(selected) {
        mutableStateOf(if (selected == 0) "" else "#%06X".format(selected and 0xFFFFFF))
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val items: List<Int?> = (if (allowDefault) listOf<Int?>(null) else emptyList()) + SwatchColors.map { it }
        items.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { color ->
                    val value = color ?: 0
                    val isSelected = selected == value
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (color == null) Color.Transparent else Color(color))
                            .border(
                                if (isSelected) 2.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                CircleShape,
                            )
                            .clickable { onSelect(value) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (color == null) Text("A", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }
        OutlinedTextField(
            value = hex,
            onValueChange = { raw ->
                hex = raw.take(7)
                val clean = raw.trim().removePrefix("#")
                if (clean.length == 6) {
                    clean.toIntOrNull(16)?.let { onSelect(0xFF000000.toInt() or it) }
                }
            },
            label = { Text("#RRGGBB") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
