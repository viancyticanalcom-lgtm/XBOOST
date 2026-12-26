package com.stopapps.app.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class GpuGame(val packageName: String, val label: String)
private enum class GpuProfile(val title: String, val advice: String) {
    PERFORMANCE("Rendimiento", "Usa resolución baja o media, sombras y efectos reducidos, y limita FPS a un valor estable."),
    BALANCED("Equilibrado", "Empieza con calidad media. Reduce primero sombras, reflejos y efectos si aparecen tirones."),
    QUALITY("Calidad", "Prioriza texturas y efectos visuales. Si aumenta el calor o cae la fluidez, vuelve a Equilibrado.")
}

@Composable
fun GpuAssistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val glVersion = remember {
        val info = activityManager.deviceConfigurationInfo
        info?.glEsVersion ?: "No disponible"
    }
    val vulkan = remember {
        pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL) ||
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
    }
    val games = remember {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { resolve ->
                val ai = resolve.activityInfo.applicationInfo
                val pkg = ai.packageName
                if (pkg == context.packageName) null
                else GpuGame(pkg, resolve.loadLabel(pm).toString())
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
    val prefs = remember { context.getSharedPreferences("gpu_profiles", Context.MODE_PRIVATE) }
    var selected by remember {
        mutableStateOf(games.associate { it.packageName to
            (prefs.getString(it.packageName, GpuProfile.BALANCED.name) ?: GpuProfile.BALANCED.name) })
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GPU ASSIST") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Diagnóstico gráfico", style = MaterialTheme.typography.titleLarge)
                        Text("Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL}")
                        Text("GPU: ${Build.HARDWARE}")
                        Text("OpenGL ES: $glVersion")
                        Text("Compatibilidad Vulkan: ${if (vulkan) "detectada por Android" else "no declarada por Android"}")
                        Text(
                            "XBOOST no instala ni reemplaza controladores gráficos. Android no permite a una app normal cambiar el driver global de los juegos. Este módulo guarda perfiles y ofrece ajustes recomendados; no modifica por la fuerza la calidad interna de otros juegos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Text("Perfiles por juego", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Elige una guía para cada juego. Los cambios se guardan en el teléfono y no consumen datos móviles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (games.isEmpty()) {
                item { Text("No se encontraron aplicaciones con acceso directo.") }
            } else {
                items(games, key = { it.packageName }) { game ->
                    val current = GpuProfile.values().firstOrNull {
                        it.name == selected[game.packageName]
                    } ?: GpuProfile.BALANCED
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(game.label, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GpuProfile.values().forEach { profile ->
                                    FilterChip(
                                        selected = current == profile,
                                        onClick = {
                                            selected = selected + (game.packageName to profile.name)
                                            prefs.edit().putString(game.packageName, profile.name).apply()
                                        },
                                        label = { Text(profile.title) }
                                    )
                                }
                            }
                            Text(current.advice, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Text(
                    "Nota: los perfiles son recomendaciones guardadas, no un driver adicional ni un desbloqueo de FPS. El rendimiento real depende del juego, del controlador PowerVR y de la temperatura del teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        }
    }
}
