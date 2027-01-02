package com.liquidglass.widgets.studio

import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.liquidglass.widgets.core.data.BatteryUpdates
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.liquidglass.widgets.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.UnitsConfig
import com.liquidglass.widgets.core.data.WeatherSnapshot
import com.liquidglass.widgets.core.util.UnitConverter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class StandByActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        val prefs = GlassPreferencesRepository(applicationContext)
        setContent {
            val uiPrefs by prefs.uiPrefsFlow.collectAsStateWithLifecycle(initialValue = StudioUiPrefs())
            val units by prefs.unitsConfigFlow.collectAsStateWithLifecycle(initialValue = UnitsConfig())
            var weather by remember { mutableStateOf(WeatherSnapshot()) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                weather = com.liquidglass.widgets.core.data.WeatherRepository(this@StandByActivity, prefs).getWeather()
            }

            val extraDim = uiPrefs.bedsideMode.equals("Extra Dim", ignoreCase = true)
            LaunchedEffect(extraDim) {
                val attrs = window.attributes
                attrs.screenBrightness = if (extraDim) 0.08f else 0.22f
                window.attributes = attrs
            }

            MaterialTheme(typography = PrismaticTypography.build()) {
                StandByScreen(
                    extraDim = extraDim,
                    use24Hour = units.use24HourClock,
                    weather = weather,
                    useFahrenheit = units.useFahrenheit,
                    onToggleDim = {
                        val nextMode = if (extraDim) "Standard Dim" else "Extra Dim"
                        scope.launch { prefs.saveUiPrefs(uiPrefs.copy(bedsideMode = nextMode)) }
                    },
                    onExit = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onPause() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onPause()
    }

    override fun onDestroy() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onDestroy()
    }
}

@Composable
private fun StandByScreen(
    extraDim: Boolean,
    use24Hour: Boolean,
    weather: WeatherSnapshot,
    useFahrenheit: Boolean,
    onToggleDim: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var showControls by remember { mutableStateOf(true) }
    var shiftTick by remember { mutableIntStateOf(0) }
    var battery by remember { mutableStateOf(BatteryUpdates.phoneBattery(null)) }
    val owner = LocalLifecycleOwner.current

    LifecycleStartEffect(context) {
        fun updateClock() {
            now = LocalTime.now()
            today = LocalDate.now()
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                    battery = BatteryUpdates.phoneBattery(intent)
                } else {
                    updateClock()
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        updateClock()
        val sticky = context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        battery = BatteryUpdates.phoneBattery(sticky)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }

    // Keep OLED protection independent of time and battery events.
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(45_000L)
                shiftTick = (shiftTick + 1) % 9
            }
        }
    }

    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(showControls, accessibility) {
        if (showControls) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(
                4500L, containsText = true, containsControls = true
            ) ?: 4500L)
            showControls = false
        }
    }

    val primaryColor = if (extraDim) Color(0xFFFF6E6E) else Color(0xFFF4F5FA)
    val secondaryColor = if (extraDim) Color(0xFFE17C7C) else Color(0xFFAFB7CB)
    val surfaceColor = if (extraDim) Color(0xFF140707) else Color(0xFF151926)
    val shiftX = (shiftTick % 3 - 1) * 10
    val shiftY = (shiftTick / 3 % 3 - 1) * 6

    val timeFmt = remember(use24Hour) {
        DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }

    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val label = stringResource(if (showControls) R.string.bedside_hide else R.string.bedside_show)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()
            .clickable(
                onClickLabel = label,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { showControls = !showControls },
        contentAlignment = Alignment.Center
    ) {
        val split = maxWidth >= 580.dp && maxWidth > maxHeight
        val narrow = maxWidth < 400.dp
        val clockWidth = if (split) maxWidth.value * 0.53f - 72f else maxWidth.value - 72f
        val digits = (clockWidth / (3.1f * scale)).coerceIn(28f, 76f)
        val panel = Modifier.heightIn(min = if (maxHeight < 400.dp) 158.dp else 192.dp)
        val clock: @Composable (Modifier) -> Unit = { layout ->
            Surface(modifier = layout, shape = RoundedCornerShape(32.dp), color = surfaceColor) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = now.format(timeFmt),
                        style = PrismaticTypography.widgetValue.copy(
                            fontSize = digits.sp,
                            lineHeight = (digits * 1.12f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                            letterSpacing = (-1).sp
                        ),
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(today.format(dateFmt), style = MaterialTheme.typography.titleMedium,
                        color = secondaryColor, textAlign = TextAlign.Center)
                }
            }
        }
        val conditions: @Composable (Modifier) -> Unit = { layout ->
            Surface(modifier = layout, shape = RoundedCornerShape(32.dp), color = surfaceColor) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val temperature = if (weather.hasData) UnitConverter.formatTemp(weather.currentTempC, useFahrenheit)
                        else stringResource(R.string.widget_ui_unavailable_mark)
                    Text(
                        text = temperature,
                        style = PrismaticTypography.widgetValue.copy(
                            fontSize = minOf(52f, digits * 0.78f).sp,
                            lineHeight = minOf(58f, digits * 0.9f).sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryColor
                        )
                    )
                    Text(if (weather.hasData) weather.cityName else stringResource(R.string.bedside_offline),
                        style = MaterialTheme.typography.bodyMedium, color = secondaryColor, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    val batText = battery.levelPct?.let { percent ->
                        context.getString(R.string.bedside_battery, context.getString(battery.power.label), percent)
                    } ?: stringResource(R.string.widget_ui_phone_pending)
                    Text(batText, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                        color = if (battery.isCharging && !extraDim) Color(0xFF9BE8C3) else secondaryColor)
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (split) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    clock(panel.weight(1.2f).offset { IntOffset(shiftX, shiftY) })
                    conditions(panel.weight(1f).offset { IntOffset(shiftX, shiftY) })
                }
            } else {
                clock(panel.fillMaxWidth().offset { IntOffset(shiftX, shiftY) })
                conditions(panel.fillMaxWidth().offset { IntOffset(shiftX, shiftY) })
            }
            AnimatedVisibility(visible = showControls, enter = fadeIn(), exit = fadeOut()) {
                val dimButton: @Composable () -> Unit = {
                    OutlinedButton(
                        onClick = onToggleDim,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
                    ) {
                        Text(stringResource(if (extraDim) R.string.bedside_standard else R.string.bedside_extra))
                    }
                }
                val exitButton: @Composable () -> Unit = {
                    Button(
                        onClick = onExit, modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (extraDim) Color(0xFF4A1515) else Color(0xFF244F49),
                            contentColor = primaryColor
                        )
                    ) { Text(stringResource(R.string.bedside_exit)) }
                }
                if (narrow || scale >= 1.5f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dimButton()
                        exitButton()
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        dimButton()
                        exitButton()
                    }
                }
            }
        }
    }
}
