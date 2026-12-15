// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.solanomusic.data.stats.SharedStreak
import com.music.solanomusic.data.stats.SharedStreakCredential
import com.music.solanomusic.data.stats.SharedStreaks
import kotlinx.coroutines.launch

private enum class StreakDialog { CREATE, JOIN }

@Composable
internal fun SharedStreaksSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var credentials by remember { mutableStateOf(SharedStreaks.saved(context)) }
    var streaks by remember { mutableStateOf<Map<String, SharedStreak>>(emptyMap()) }
    var dialog by remember { mutableStateOf<StreakDialog?>(null) }
    var nickname by remember { mutableStateOf("") }
    var petName by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refreshAll() {
        credentials = SharedStreaks.saved(context)
        scope.launch {
            busy = true
            error = null
            val loaded = linkedMapOf<String, SharedStreak>()
            credentials.forEach { credential ->
                runCatching { SharedStreaks.refresh(context, credential) }
                    .onSuccess { loaded[credential.code] = it }
                    .onFailure { if (error == null) error = it.message ?: "No se pudo conectar." }
            }
            streaks = loaded
            busy = false
        }
    }

    LaunchedEffect(Unit) { refreshAll() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rachas con amigos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Cuídense entre los dos: cada quien marca su día y el gatito crece cuando ambos cumplen.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        credentials.forEach { credential ->
            val streak = streaks[credential.code]
            SharedStreakCard(
                credential = credential,
                streak = streak,
                busy = busy,
                onCheckin = { source ->
                    scope.launch {
                        busy = true; error = null
                        runCatching { SharedStreaks.checkin(context, credential, source) }
                            .onSuccess { streaks = streaks + (credential.code to it) }
                            .onFailure { error = it.message ?: "No se pudo guardar el día." }
                        busy = false
                    }
                },
                onShare = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "Únete a mi racha de Sol y ayuda a cuidar a ${credential.petName}. Código: ${credential.code}")
                    context.startActivity(Intent.createChooser(send, "Invitar a mi racha"))
                },
            )
        }
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { nickname = ""; petName = ""; error = null; dialog = StreakDialog.CREATE }, enabled = credentials.size < 3 && !busy) { Text("Crear racha") }
            OutlinedButton(onClick = { nickname = ""; code = ""; error = null; dialog = StreakDialog.JOIN }, enabled = credentials.size < 3 && !busy) { Text("Unirme con código") }
        }
        if (credentials.size >= 3) Text("Ya tienes el máximo de 3 rachas en este teléfono.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    when (dialog) {
        StreakDialog.CREATE -> AlertDialog(
            onDismissRequest = { if (!busy) dialog = null },
            title = { Text("Crear una racha") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nickname, { nickname = it.take(24) }, label = { Text("Tu nombre") }, singleLine = true)
                    OutlinedTextField(petName, { petName = it.take(24) }, label = { Text("Nombre del gatito") }, singleLine = true)
                    Text("Al crearla recibirás un código para compartir. La otra persona puede usar BitChord o TikTok y marcarlo manualmente.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(enabled = nickname.isNotBlank() && petName.isNotBlank() && !busy, onClick = {
                scope.launch {
                    busy = true; error = null
                    runCatching { SharedStreaks.create(context, nickname, petName) }
                        .onSuccess { dialog = null; refreshAll() }
                        .onFailure { error = it.message ?: "No se pudo crear la racha." }
                    busy = false
                }
            }) { Text(if (busy) "Creando…" else "Crear") } },
            dismissButton = { TextButton(onClick = { dialog = null }, enabled = !busy) { Text("Cancelar") } },
        )
        StreakDialog.JOIN -> AlertDialog(
            onDismissRequest = { if (!busy) dialog = null },
            title = { Text("Unirme a una racha") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nickname, { nickname = it.take(24) }, label = { Text("Tu nombre") }, singleLine = true)
                    OutlinedTextField(code, { code = it.take(6).uppercase() }, label = { Text("Código de 6 letras") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(enabled = nickname.isNotBlank() && code.length == 6 && !busy, onClick = {
                scope.launch {
                    busy = true; error = null
                    runCatching { SharedStreaks.join(context, code, nickname) }
                        .onSuccess { dialog = null; refreshAll() }
                        .onFailure { error = it.message ?: "No se pudo unir a la racha." }
                    busy = false
                }
            }) { Text(if (busy) "Uniéndome…" else "Unirme") } },
            dismissButton = { TextButton(onClick = { dialog = null }, enabled = !busy) { Text("Cancelar") } },
        )
        null -> Unit
    }
}

@Composable
private fun SharedStreakCard(
    credential: SharedStreakCredential,
    streak: SharedStreak?,
    busy: Boolean,
    onCheckin: (String) -> Unit,
    onShare: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🐱", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = .6f), RoundedCornerShape(18.dp)).padding(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(credential.petName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (streak == null) "Cargando racha…" else "Nivel ${streak.petLevel} · ${streak.sharedDays} días juntos", style = MaterialTheme.typography.bodyMedium)
                    Text(if (streak == null) "Código ${credential.code}" else "Racha actual: ${streak.currentStreak} días", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (streak != null) {
                streak.members.forEach { member ->
                    Text("${if (member.checkedInToday) "✅" else "⬜"} ${member.nickname}" + if (member.source.isNotBlank()) " · ${if (member.source == "tiktok") "TikTok" else "BitChord"}" else "", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(if (streak?.checkedInToday == true) "Ya marcaste tu día. ¡El michi está contento!" else "¿Escuchaste música hoy? Marca tu día:" , style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onCheckin("app") }, enabled = !busy && streak?.checkedInToday != true) { Text("BitChord") }
                OutlinedButton(onClick = { onCheckin("tiktok") }, enabled = !busy && streak?.checkedInToday != true) { Text("TikTok") }
                TextButton(onClick = onShare) { Text("Invitar") }
            }
            Text("Código: ${credential.code} · No se pierde el gatito por faltar un día; la racha solo se pausa.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
