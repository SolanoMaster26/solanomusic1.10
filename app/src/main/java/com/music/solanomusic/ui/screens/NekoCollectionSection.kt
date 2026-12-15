// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.music.solanomusic.data.cats.NekoCollection

@Composable
internal fun NekoCollectionSection() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    var enabled by remember { mutableStateOf(NekoCollection.enabled(context)) }
    var collected by remember { mutableStateOf(NekoCollection.collection(context)) }

    fun refresh() {
        enabled = NekoCollection.enabled(context)
        collected = NekoCollection.collection(context)
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    fun startCollection() {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            return
        }
        NekoCollection.setEnabled(context, true)
        refresh()
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCollection()
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Colección de gatos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Un gato de Android Neko puede visitar a Sol cada pocos días. Toca “Coleccionar” en su notificación para guardarlo aquí.", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(if (enabled) "Visitas activadas" else "Recibir visitas", fontWeight = FontWeight.SemiBold)
                    Text("${collected.size} de ${NekoCollection.names.size} gatos · las visitas son aleatorias", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { turnOn ->
                        if (!turnOn) {
                            NekoCollection.setEnabled(context, false)
                            refresh()
                        } else if (Build.VERSION.SDK_INT >= 33) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else startCollection()
                    },
                )
            }
            if (!enabled && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                OutlinedButton(onClick = { startCollection() }) { Text("Abrir ajustes de notificaciones") }
            }
            Spacer(Modifier.height(2.dp))
            NekoCollection.names.chunked(4).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { colIndex, name ->
                        val index = rowIndex * 4 + colIndex
                        val entry = collected[index]
                        Column(
                            Modifier.weight(1f).alpha(if (entry == null) .38f else 1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            NekoCatSprite(name, Modifier.size(48.dp), variant = index)
                            Text(if (entry == null) "???" else name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            if (entry != null && entry.count > 1) Text("×${entry.count}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (collected.isEmpty()) Text("Todavía no tienes gatos. Activa las visitas para empezar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
