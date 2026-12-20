package org.runicbase.openbreath

import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.runicbase.openbreath.exercise.BreathingExercise
import org.runicbase.openbreath.exercise.CustomRhythm
import org.runicbase.openbreath.exercise.ExerciseDuration
import org.runicbase.openbreath.exercise.rememberExerciseSession
import org.runicbase.openbreath.preferences.AppAppearance
import org.runicbase.openbreath.preferences.AppLanguage
import org.runicbase.openbreath.preferences.FullscreenPreference
import org.runicbase.openbreath.preferences.ProvideAppLanguage
import org.runicbase.openbreath.ui.home.HomeScreen
import org.runicbase.openbreath.ui.theme.OpenBreathTheme

class MainActivity : ComponentActivity() {
    private var language by mutableStateOf(AppLanguage.System)
    private var appearance by mutableStateOf(AppAppearance.System)
    private var selectedExercise by mutableStateOf(BreathingExercise.Relaxation)
    private var customRhythm by mutableStateOf(CustomRhythm.Default)
    private var durationSeconds by mutableStateOf(ExerciseDuration.DEFAULT_SECONDS)
    private var shortcutStartPending by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    private fun handleShortcut(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intent.getBooleanExtra(EXTRA_START_EXERCISE, false)) {
            intent.removeExtra(EXTRA_START_EXERCISE)
            shortcutStartPending = true
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        language = AppLanguage.current(this)
    }

    override fun onResume() {
        super.onResume()
        // A system selection can change without changing the effective locale.
        language = AppLanguage.current(this)
    }

    private fun selectLanguage(selected: AppLanguage) {
        AppLanguage.select(this, selected)
        language = selected
    }

    private fun selectAppearance(selected: AppAppearance) {
        if (appearance == selected) return
        appearance = selected
        selected.save(this)
    }

    private fun selectExercise(exercise: BreathingExercise) {
        if (selectedExercise == exercise) return
        selectedExercise = exercise
        exercise.save(this)
    }

    private fun applyCustomRhythm(rhythm: CustomRhythm) {
        if (customRhythm == rhythm) return
        rhythm.save(this)
        customRhythm = rhythm
    }

    private fun selectDuration(seconds: Int) {
        if (durationSeconds == seconds) return
        ExerciseDuration.save(this, seconds)
        durationSeconds = seconds
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_OpenBreath)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleShortcut(intent)
        AppLanguage.migratePreference(this)
        language = AppLanguage.current(this)
        appearance = AppAppearance.current(this)
        selectedExercise = BreathingExercise.current(this)
        customRhythm = CustomRhythm.current(this)
        durationSeconds = ExerciseDuration.current(this)
        appearance.applyToAndroid(this)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            val phases = remember(selectedExercise, customRhythm) { selectedExercise.phases(customRhythm) }
            val session = rememberExerciseSession(phases, durationSeconds)
            // Read when an exercise starts or is restored; settings cannot be opened during one.
            val fullscreen = remember(session.active) {
                session.active && FullscreenPreference.current(this@MainActivity)
            }
            if (fullscreen) HideSystemBars()
            val darkTheme = when (appearance) {
                AppAppearance.System -> isSystemInDarkTheme()
                AppAppearance.Light -> false
                AppAppearance.Dark -> true
            }
            ProvideAppLanguage(language) {
                OpenBreathTheme(darkTheme = darkTheme) {
                    val background = rememberWindowBackground(darkTheme)
                    val backgroundColor = MaterialTheme.colorScheme.background
                    Scaffold(
                        modifier = Modifier.fillMaxSize().background(background),
                        containerColor = Color.Transparent,
                        contentColor = contentColorFor(backgroundColor),
                        contentWindowInsets = stableBarInsets,
                        topBar = {
                            OpenBreathTopBar(hidden = fullscreen)
                        }
                    ) { innerPadding ->
                        HomeScreen(
                            session = session,
                            shortcutStartPending = shortcutStartPending,
                            onShortcutHandled = { shortcutStartPending = false },
                            language = language,
                            onLanguageChange = ::selectLanguage,
                            appearance = appearance,
                            onAppearanceChange = ::selectAppearance,
                            selectedExercise = selectedExercise,
                            onExerciseChange = ::selectExercise,
                            customRhythm = customRhythm,
                            onCustomRhythmChange = ::applyCustomRhythm,
                            durationSeconds = durationSeconds,
                            onDurationChange = ::selectDuration,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComponentActivity.rememberWindowBackground(darkTheme: Boolean): Brush {
    val topColor = remember(darkTheme) {
        val override = Configuration().apply {
            uiMode = if (darkTheme) Configuration.UI_MODE_NIGHT_YES
            else Configuration.UI_MODE_NIGHT_NO
        }
        Color(createConfigurationContext(override).getColor(R.color.openbreath_background_top))
    }
    val bottomColor = if (darkTheme) Color(0xFF121020) else Color(0xFFE5DFF3)
    val windowBackground = remember(topColor) { ColorDrawable(topColor.toArgb()) }
    SideEffect {
        window.setBackgroundDrawable(windowBackground)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
    return remember(topColor, bottomColor) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }
}

// Reserve hidden system bar insets to prevent layout shifts in fullscreen.
@OptIn(ExperimentalLayoutApi::class)
private val stableBarInsets: WindowInsets
    @Composable get() = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)

@Composable
private fun ComponentActivity.HideSystemBars() {
    DisposableEffect(Unit) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val bars = WindowInsetsCompat.Type.systemBars()
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(bars)
        // Android 10 can lose the hidden state while another app is in front.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) controller.hide(bars)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            controller.show(bars)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenBreathTopBar(hidden: Boolean = false) {
    // Read alpha during drawing to avoid recomposition on each frame.
    val progress = animateFloatAsState(
        targetValue = if (hidden) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "Top bar"
    )
    TopAppBar(
        modifier = Modifier.graphicsLayer { alpha = (1f - 2f * progress.value).coerceIn(0f, 1f) },
        windowInsets = stableBarInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        title = {
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.semantics { heading() },
                fontWeight = FontWeight.SemiBold,
                fontSize = 23.sp
            )
        },
                colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent
        )
    )
}
