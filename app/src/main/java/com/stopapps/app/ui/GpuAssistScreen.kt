package com.stopapps.app.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpuAssistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val glVersion = remember {
        val info = activityManager.deviceConfigurationInfo
        info?.glEsVersion ?: "No disponible"
    }
    val gpuRenderer by produceState(initialValue = "Consultando GPU…") {
        value = withContext(Dispatchers.Default) { detectGpuRenderer() }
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
                        Text("Renderizador gráfico: $gpuRenderer")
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
                Text("Perfiles por aplicación", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Elige una guía para cada juego o aplicación compatible. Android no permite que XBOOST fuerce ajustes gráficos internos en otras apps. Los cambios se guardan localmente.",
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

/** Reads the actual OpenGL renderer through a temporary, off-screen ES2 context. */
private fun detectGpuRenderer(): String {
    var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    var context = EGL14.EGL_NO_CONTEXT
    return try {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return "No disponible"
        val versions = IntArray(2)
        if (!EGL14.eglInitialize(display, versions, 0, versions, 1)) return "No disponible"
        val attributes = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, 4,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) || count[0] == 0)
            return "No disponible"
        val config = configs[0] ?: return "No disponible"
        val surfaceAttributes = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
        surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttributes, 0)
        val contextAttributes = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttributes, 0)
        if (surface == EGL14.EGL_NO_SURFACE || context == EGL14.EGL_NO_CONTEXT ||
            !EGL14.eglMakeCurrent(display, surface, surface, context)
        ) return "No disponible"
        GLES20.glGetString(GLES20.GL_RENDERER) ?: "No disponible"
    } catch (_: Exception) {
        "No disponible"
    } finally {
        if (display != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
    }
}
