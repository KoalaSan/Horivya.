package com.horivya.app.ui.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.horivya.app.HorivyaApp
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.ai.GeminiModel
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.AvailabilityPreferencesEntity
import com.horivya.app.data.prefs.Accent
import com.horivya.app.data.prefs.Settings
import com.horivya.app.data.prefs.ThemeMode
import com.horivya.app.domain.AvailabilityKinds
import kotlinx.coroutines.launch

private const val LAST_STEP = 7

@Composable
fun OnboardingScreen(initial: Settings, onFinished: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as HorivyaApp
    val scope = rememberCoroutineScope()
    var step by remember(initial.onboardingStep) { mutableIntStateOf(initial.onboardingStep.coerceIn(0, LAST_STEP)) }
    var name by remember { mutableStateOf(initial.userName) }
    var goals by remember { mutableStateOf(initial.personalGoals) }
    var language by remember { mutableStateOf(initial.preferredLanguage) }
    var theme by remember { mutableStateOf(initial.themeMode) }
    var accent by remember { mutableStateOf(initial.accent) }
    var energy by remember { mutableIntStateOf(3) }
    var rest by remember { mutableIntStateOf(15) }
    var apiKey by remember { mutableStateOf("") }
    var models by remember { mutableStateOf<List<GeminiModel>>(emptyList()) }
    var model by remember { mutableStateOf(initial.geminiModel) }
    var geminiMessage by remember { mutableStateOf<String?>(null) }
    var geminiBusy by remember { mutableStateOf(false) }
    val secure = remember { GeminiSecureStore(context) }
    val gateway = remember { GeminiGateway(secure) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun saveProgress(next: Int) {
        scope.launch {
            app.container.settings.setUserName(name)
            app.container.settings.setPersonalGoals(goals)
            app.container.settings.setPreferredLanguage(language)
            app.container.settings.setThemeMode(theme)
            app.container.settings.setAccent(accent)
            app.container.settings.setOnboardingStep(next)
        }
        step = next
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp).verticalScroll(rememberScrollState()).animateContentSize()) {
            Spacer(Modifier.height(24.dp))
            Text("Horivya", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Text("${step + 1} de ${LAST_STEP + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { (step + 1f) / (LAST_STEP + 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            AnimatedContent(targetState = step, label = "onboarding_step") { current ->
                Column(Modifier.fillMaxWidth()) {
                    when (current) {
                        0 -> WelcomeStep()
                        1 -> BasicsStep(name, { name = it }, language, { language = it }, theme, { theme = it }, accent, { accent = it })
                        2 -> GoalsStep(goals, { goals = it })
                        3 -> ScheduleStep(app, onCreated = { saveProgress(4) })
                        4 -> PreferencesStep(energy, { energy = it }, rest, { rest = it }, onSave = { scope.launch { app.container.availability.savePreferences(AvailabilityPreferencesEntity(setupCompleted = true, minimumBreakMinutes = rest)); saveProgress(5) } })
                        5 -> GeminiStep(apiKey, { apiKey = it }, model, { model = it }, models, geminiBusy, geminiMessage, onSaveKey = { secure.save(apiKey); geminiMessage = "Clave guardada de forma cifrada" }, onModels = { geminiBusy = true; scope.launch { when (val result = gateway.models()) { is GeminiResult.Ok -> { models = result.value; if (model.isBlank()) model = result.value.firstOrNull()?.name.orEmpty(); geminiMessage = "Modelos disponibles: ${result.value.size}" }; is GeminiResult.Error -> geminiMessage = result.message }; geminiBusy = false } }, onTest = { geminiBusy = true; scope.launch { when (val result = gateway.test(model)) { is GeminiResult.Ok -> geminiMessage = "Conexión correcta"; is GeminiResult.Error -> geminiMessage = if (result.quota) "Límite de cuota alcanzado" else result.message }; geminiBusy = false } }, onSkip = { scope.launch { app.container.settings.setGeminiEnabled(false); saveProgress(6) } })
                        6 -> PermissionsStep(onRequest = { if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, onContinue = { saveProgress(7) })
                        else -> SummaryStep(name, goals, model, onFinish = { scope.launch { app.container.settings.setGeminiModel(model); app.container.settings.setGeminiEnabled(model.isNotBlank()); app.container.settings.setOnboardingDone(true); app.container.settings.setOnboardingStep(7); onFinished() } })
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            if (step != 0 && step != 3 && step != 5 && step != 6 && step != LAST_STEP) OutlinedButton(onClick = { saveProgress(step - 1) }, modifier = Modifier.fillMaxWidth()) { Text("Atrás") }
            if (step == 0) Button(onClick = { saveProgress(1) }, modifier = Modifier.fillMaxWidth()) { Text("Comenzar") }
            if (step in listOf(1, 2)) Button(onClick = { saveProgress(step + 1) }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
            if (step == 3) TextButton(onClick = { saveProgress(4) }, modifier = Modifier.fillMaxWidth()) { Text("Configurar después") }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable private fun WelcomeStep() { Text("Bienvenido a tu espacio personal de tiempo, energía y enfoque.", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(12.dp)); Text("Configura solo lo que quieras. Puedes editarlo todo después desde Ajustes y reanudar este asistente cuando lo necesites.") }

@Composable private fun BasicsStep(name: String, onName: (String) -> Unit, language: String, onLanguage: (String) -> Unit, theme: ThemeMode, onTheme: (ThemeMode) -> Unit, accent: Accent, onAccent: (Accent) -> Unit) { Text("Tu Horivya", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(12.dp)); OutlinedTextField(name, onName, label = { Text("¿Cómo te llamamos?") }, modifier = Modifier.fillMaxWidth(), singleLine = true); Spacer(Modifier.height(16.dp)); Text("Idioma"); SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { listOf("es" to "Español", "en" to "English").forEachIndexed { i, pair -> SegmentedButton(language == pair.first, { onLanguage(pair.first) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(pair.second) } } }; Spacer(Modifier.height(16.dp)); Text("Tema"); SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { ThemeMode.entries.forEachIndexed { i, value -> SegmentedButton(theme == value, { onTheme(value) }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(if (value == ThemeMode.SYSTEM) "Sistema" else if (value == ThemeMode.LIGHT) "Claro" else "Oscuro") } } }; Spacer(Modifier.height(16.dp)); Text("Color"); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Accent.entries.forEach { FilterChip(accent == it, { onAccent(it) }, label = { Text(it.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }) } } }

@Composable private fun GoalsStep(goals: String, onGoals: (String) -> Unit) { Text("Tus objetivos", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("¿Qué quieres cuidar o conseguir? Es opcional y queda solo en tu teléfono."); Spacer(Modifier.height(12.dp)); OutlinedTextField(goals, onGoals, label = { Text("Objetivos personales") }, placeholder = { Text("Ej.: descansar mejor, estudiar, moverme más…") }, modifier = Modifier.fillMaxWidth().height(150.dp)) }

@Composable private fun ScheduleStep(app: HorivyaApp, onCreated: () -> Unit) { var created by remember { mutableStateOf(false) }; Text("Tu semana", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("Crea una base de disponibilidad. Después podrás editar los siete días, turnos y excepciones desde la ficha personal."); Spacer(Modifier.height(12.dp)); Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Horario recomendado", style = MaterialTheme.typography.titleMedium); Text("Lunes a viernes · 09:00–17:00 · trabajo"); Text("Sueño · 23:00–07:00 · protegido", color = MaterialTheme.colorScheme.onSurfaceVariant) } }; Spacer(Modifier.height(12.dp)); Button(onClick = { if (!created) { (1..5).forEach { day -> app.container.appScope.launch { app.container.availability.add(AvailabilityBlockEntity(weekday = day, startMinute = 540, endMinute = 1020, kind = AvailabilityKinds.FREE, category = "work", label = "Trabajo")) } }; created = true }; onCreated() }, modifier = Modifier.fillMaxWidth()) { Text(if (created) "Horario guardado" else "Usar esta base") }; OutlinedButton(onClick = onCreated, modifier = Modifier.fillMaxWidth()) { Text("Empezar sin horario") } }

@Composable private fun PreferencesStep(energy: Int, onEnergy: (Int) -> Unit, rest: Int, onRest: (Int) -> Unit, onSave: () -> Unit) { Text("Ritmo y energía", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("Estas preferencias ayudan al futuro motor de planificación; todavía no generan planes."); Text("Energía habitual: $energy/5"); Slider(energy.toFloat(), { onEnergy(it.toInt().coerceIn(1, 5)) }, valueRange = 1f..5f, steps = 3); Text("Descanso mínimo: $rest minutos"); Slider(rest.toFloat(), { onRest(it.toInt()) }, valueRange = 0f..60f, steps = 11); Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Guardar preferencias") } }

@Composable private fun GeminiStep(apiKey: String, onKey: (String) -> Unit, model: String, onModel: (String) -> Unit, models: List<GeminiModel>, busy: Boolean, message: String?, onSaveKey: () -> Unit, onModels: () -> Unit, onTest: () -> Unit, onSkip: () -> Unit) { val context = LocalContext.current; Text("Configuración de Gemini", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("Gemini es opcional. Horivya no planifica con IA todavía; aquí solo dejamos la conexión preparada."); TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) }) { Text("Obtener una API key en AI Studio") }; OutlinedTextField(apiKey, onKey, label = { Text("API key") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true); Button(onClick = onSaveKey, enabled = apiKey.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text("Guardar de forma segura") }; Button(onClick = onModels, enabled = apiKey.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text("Detectar modelos disponibles") }; if (models.isNotEmpty()) { Text("Modelo"); models.forEach { item -> FilterChip(model == item.name, { onModel(item.name) }, label = { Text(item.displayName) }) }; Button(onClick = onTest, enabled = model.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text("Probar conexión") } }; if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp)); if (message != null) Text(message, color = if (message == "Conexión correcta") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant); HorizontalDivider(Modifier.padding(vertical = 12.dp)); OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("Continuar sin IA") } }

@Composable private fun PermissionsStep(onRequest: () -> Unit, onContinue: () -> Unit) { Text("Notificaciones y permisos", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("Permite notificaciones si quieres recordatorios y avisos. Puedes cambiarlo después en Ajustes del sistema."); Spacer(Modifier.height(12.dp)); Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) { Text("Permitir notificaciones") }; OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continuar") } }

@Composable private fun SummaryStep(name: String, goals: String, model: String, onFinish: () -> Unit) { Text("Todo listo${if (name.isBlank()) "" else ", $name"}", style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text("Tu configuración se guarda automáticamente y podrás editarla desde Ajustes."); Spacer(Modifier.height(12.dp)); Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("Disponibilidad semanal", style = MaterialTheme.typography.titleMedium); Text("Preferencias de energía y descanso"); Text(if (goals.isBlank()) "Sin objetivos añadidos" else "Objetivos personales guardados"); Text(if (model.isBlank()) "Gemini: sin configurar" else "Gemini: $model") } }; Spacer(Modifier.height(16.dp)); Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text("Finalizar configuración") } }
