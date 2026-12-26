package com.liquidglass.widgets.studio

import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.BatteryManager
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        val prefs = GlassPreferencesRepository(applicationContext)
        setContent {
            val uiPrefs by prefs.uiPrefsFlow.collectAsState(initial = StudioUiPrefs())
            val units by prefs.unitsConfigFlow.collectAsState(initial = UnitsConfig())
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
    var batteryPct by remember { mutableIntStateOf(-1) }
    var charging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            today = LocalDate.now()
            val bmIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (bmIntent != null) {
                val lvl = bmIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = bmIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryPct = if (lvl >= 0) (lvl * 100 / scale) else -1
                val status = bmIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            }
            shiftTick++
            delay(1000L)
        }
    }

    LaunchedEffect(showControls) {
        if (showControls) {
            delay(4500L)
            showControls = false
        }
    }

    val primaryColor = if (extraDim) Color(0xFFFF6E6E) else Color(0xFFF4F5FA)
    val secondaryColor = if (extraDim) Color(0xFFB34B4B) else Color(0xFFAFB7CB)
    val surfaceColor = if (extraDim) Color(0xFF140707) else Color(0xFF151926)
    val shiftX = ((shiftTick / 45) % 3 - 1) * 10
    val shiftY = (((shiftTick / 45) / 3) % 3 - 1) * 6

    val timeFmt = remember(use24Hour) {
        DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { showControls = !showControls },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .offset { IntOffset(shiftX, shiftY) }
                .padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left clock panel
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = surfaceColor,
                modifier = Modifier
                    .weight(1.25f)
                    .height(220.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = now.format(timeFmt),
                        style = PrismaticTypography.widgetValue.copy(
                            fontSize = 76.sp,
                            lineHeight = 82.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                            letterSpacing = (-2).sp
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = today.format(dateFmt),
                        style = MaterialTheme.typography.titleMedium,
                        color = secondaryColor
                    )
                }
            }

            // Right live weather + battery panel (honest values only)
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = surfaceColor,
                modifier = Modifier
                    .weight(1f)
                    .height(220.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val tempStr = if (weather.hasData) UnitConverter.formatTemp(weather.currentTempC, useFahrenheit) else "—"
                    val cityStr = if (weather.hasData) weather.cityName else "Offline"
                    Text(
                        text = tempStr,
                        style = PrismaticTypography.widgetValue.copy(
                            fontSize = 52.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryColor
                        )
                    )
                    Text(
                        text = cityStr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryColor
                    )
                    Spacer(Modifier.height(18.dp))
                    val batText = when {
                        batteryPct < 0 -> "Battery —"
                        charging -> "Charging · $batteryPct%"
                        else -> "Battery $batteryPct%"
                    }
                    Text(
                        text = batText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (charging && !extraDim) Color(0xFF9BE8C3) else secondaryColor
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onToggleDim,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
                ) {
                    Text(if (extraDim) "Standard Dim" else "Extra Dim")
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (extraDim) Color(0xFF4A1515) else Color(0xFF244F49),
                        contentColor = primaryColor
                    )
                ) {
                    Text("Exit Bedside")
                }
            }
        }
    }
}
