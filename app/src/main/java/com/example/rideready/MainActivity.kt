package com.example.rideready

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.rideready.model.ForecastItem
import com.example.rideready.ui.theme.RideReadyTheme
import com.example.rideready.viewmodel.WeatherState
import com.example.rideready.viewmodel.WeatherViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RideReadyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WeatherScreen()
                }
            }
        }
    }
}

data class DayForecastDetails(
    val dateStr: String,
    val items: List<ForecastItem>
)

data class HistoryItem(
    val date: String,
    val temp: Int,
    val condition: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val primaryColor = MaterialTheme.colorScheme.primary
    
    var currentView by remember { mutableStateOf("Home") }
    
    val apiKey = "5119375fdf4bc07cc23e6b80d8cc81de" 
    val city = "Stuttgart"

    LaunchedEffect(Unit) {
        viewModel.fetchWeather(city, apiKey)
    }

    val historyData = remember {
        val sdf = SimpleDateFormat("EE, dd.MM", Locale.getDefault())
        val calendar = Calendar.getInstance()
        
        List(7) { index ->
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, -(index + 1))
            val conditionRes = when(index % 7) {
                0 -> R.string.condition_sunny
                1 -> R.string.condition_cloudy
                2 -> R.string.condition_hot
                3 -> R.string.condition_rain
                4 -> R.string.condition_windy
                5 -> R.string.condition_perfect
                else -> R.string.condition_light_rain
            }
            HistoryItem(
                date = sdf.format(calendar.time),
                temp = (15..25).random(),
                condition = "RES_$conditionRes"
            )
        }
    }

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
            MaterialTheme.colorScheme.surface
        )
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    stringResource(R.string.menu_title),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_home)) },
                    selected = currentView == "Home",
                    onClick = { 
                        currentView = "Home"
                        scope.launch { drawerState.close() } 
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_history)) },
                    selected = currentView == "Verlauf",
                    onClick = { 
                        currentView = "Verlauf"
                        scope.launch { drawerState.close() } 
                    },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_settings)) },
                    selected = false,
                    onClick = { /* TODO */ },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_support)) },
                    selected = false,
                    onClick = { /* TODO */ },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        },
                        title = { 
                            RideReadyWeatherLogo(
                                text = if (currentView == "Home") stringResource(R.string.app_name) else stringResource(R.string.nav_history)
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                    WaveDecoration(color = primaryColor.copy(alpha = 0.4f))
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundGradient)
                    .padding(innerPadding)
            ) {
                if (currentView == "Home") {
                    when (val state = uiState) {
                        is WeatherState.Loading -> {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                        is WeatherState.Success -> {
                            val grouped = state.data.list.groupBy { it.dtTxt.substring(0, 10) }
                            val processedForecasts = grouped.map { (date, items) ->
                                DayForecastDetails(date, items)
                            }
                            WeatherList(processedForecasts)
                        }
                        is WeatherState.Error -> {
                            ErrorMessage(state.message) { viewModel.fetchWeather(city, apiKey) }
                        }
                    }
                } else {
                    HistoryScreen(historyData)
                }
            }
        }
    }
}

@Composable
fun WaveDecoration(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(35.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val path = Path().apply {
                moveTo(0f, height)
                quadraticTo(width * 0.25f, height * 0.2f, width * 0.5f, height * 0.6f)
                quadraticTo(width * 0.75f, height * 1.0f, width, height * 0.4f)
                lineTo(width, height)
                close()
            }
            drawPath(path = path, color = color)
        }
        
        // Radfahrer links versetzt, ein bisschen höher und 2% größer
        Icon(
            Icons.Default.DirectionsBike,
            contentDescription = null,
            modifier = Modifier
                .size(28.6.dp) // 28dp + 2% ≈ 28.6dp
                .offset(x = (-68).dp, y = (-2).dp), // Höher geschoben
            tint = color.copy(alpha = 1.0f)
        )
    }
}

@Composable
fun RideReadyWeatherLogo(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .offset(y = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Cloud,
            contentDescription = null,
            modifier = Modifier.size(130.dp, 60.dp),
            tint = MaterialTheme.colorScheme.primaryContainer
        )
        
        Text(
            text = text,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            letterSpacing = 0.5.sp
        )

        Icon(
            Icons.Default.WbSunny,
            contentDescription = null,
            modifier = Modifier
                .size(28.dp)
                .offset(x = 68.dp, y = (-22).dp),
            tint = Color(0xFFFFB300)
        )
    }
}

@Composable
fun ErrorMessage(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.error_title), style = MaterialTheme.typography.titleLarge)
        Text(message, color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry_button))
        }
    }
}

@Composable
fun HistoryScreen(historyItems: List<HistoryItem>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        items(historyItems) { item ->
            val conditionDisplay = if (item.condition.startsWith("RES_")) {
                stringResource(item.condition.removePrefix("RES_").toInt())
            } else item.condition

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.date, fontWeight = FontWeight.Bold)
                        Text(conditionDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "${item.temp}°C", 
                        style = MaterialTheme.typography.headlineSmall, 
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherList(items: List<DayForecastDetails>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                stringResource(R.string.forecast_stuttgart),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(items) { item ->
            ExpandableWeatherItem(item)
        }
    }
}

@Composable
fun ExpandableWeatherItem(dayDetails: DayForecastDetails) {
    var expanded by remember { mutableStateOf(false) }
    val mainItem = dayDetails.items.find { it.dtTxt.contains("12:00:00") } ?: dayDetails.items.first()
    
    val date = remember(mainItem.dt) {
        val sdf = SimpleDateFormat("EEEE, dd. MMMM", Locale.getDefault())
        sdf.format(Date(mainItem.dt * 1000))
    }
    
    val windKmH = mainItem.wind.speed * 3.6
    val rainProb = (mainItem.pop * 100).toInt()
    
    val (scoreText, scoreColor, scoreIcon) = when {
        windKmH < 15 && rainProb == 0 -> Triple(stringResource(R.string.score_perfect), Color(0xFF2E7D32), Icons.Default.CheckCircle)
        windKmH <= 30 && rainProb <= 40 -> Triple(stringResource(R.string.score_challenging), Color(0xFFF57C00), Icons.Default.Info)
        else -> Triple(stringResource(R.string.score_not_recommended), Color(0xFFC62828), Icons.Default.Warning)
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = date,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = translateWeatherDescription(mainItem.weather.firstOrNull()?.description ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = "https://openweathermap.org/img/wn/${mainItem.weather.firstOrNull()?.icon}@2x.png",
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val nightItem = dayDetails.items.find { it.dtTxt.contains("21:00:00") || it.dtTxt.contains("00:00:00") }
                DayNightTemp(dayTemp = mainItem.main.temp.toInt(), nightTemp = nightItem?.main?.temp?.toInt())
                WeatherDetail(label = stringResource(R.string.wind_label), value = "${windKmH.toInt()}", subValue = "km/h")
                WeatherDetail(label = stringResource(R.string.rain_label), value = "$rainProb", subValue = "%")
            }
            
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    scoreIcon, 
                    contentDescription = null, 
                    tint = scoreColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.ride_score_label)}$scoreText", 
                    color = scoreColor, 
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    val times = listOf("06:00:00", "12:00:00", "18:00:00", "21:00:00")
                    val labels = listOf(R.string.label_morning, R.string.label_day, R.string.label_evening, R.string.label_night)
                    
                    times.forEachIndexed { index, timeStr ->
                        val item = dayDetails.items.find { it.dtTxt.contains(timeStr) }
                        if (item != null) {
                            QuarterDayRow(stringResource(labels[index]), item)
                            if (index < times.size - 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun translateWeatherDescription(description: String): String {
    return when (description.lowercase()) {
        "clear sky" -> stringResource(R.string.weather_clear_sky)
        "few clouds" -> stringResource(R.string.weather_few_clouds)
        "scattered clouds" -> stringResource(R.string.weather_scattered_clouds)
        "broken clouds" -> stringResource(R.string.weather_broken_clouds)
        "overcast clouds" -> stringResource(R.string.weather_overcast_clouds)
        "shower rain" -> stringResource(R.string.weather_shower_rain)
        "rain" -> stringResource(R.string.weather_moderate_rain)
        "moderate rain" -> stringResource(R.string.weather_moderate_rain)
        "thunderstorm" -> stringResource(R.string.weather_thunderstorm)
        "snow" -> stringResource(R.string.weather_snow)
        "mist" -> stringResource(R.string.weather_mist)
        else -> description.replaceFirstChar { it.uppercase() }
    }
}

@Composable
fun QuarterDayRow(label: String, item: ForecastItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            modifier = Modifier.width(60.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        
        AsyncImage(
            model = "https://openweathermap.org/img/wn/${item.weather.firstOrNull()?.icon}.png",
            contentDescription = null,
            modifier = Modifier.size(32.dp)
        )
        
        Text(
            text = "${item.main.temp.toInt()}°C",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Air, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = " ${(item.wind.speed * 3.6).toInt()} km/h",
                style = MaterialTheme.typography.bodySmall
            )
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Umbrella, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = " ${(item.pop * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun DayNightTemp(dayTemp: Int, nightTemp: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.temp_day_night),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFFFB300))
            Text(
                text = " $dayTemp°", 
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = " / ", 
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline
            )
            Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF5C6BC0))
            Text(
                text = " ${nightTemp ?: "--"}°", 
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeatherDetail(label: String, value: String, subValue: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value, 
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subValue, 
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 3.dp, start = 1.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun getCardinalDirection(degrees: Int): String {
    return when (degrees % 360) {
        in 0..22, in 338..360 -> "N"
        in 23..67 -> "NO"
        in 68..112 -> "O"
        in 113..157 -> "SO"
        in 158..202 -> "S"
        in 203..247 -> "SW"
        in 248..292 -> "W"
        in 293..337 -> "NW"
        else -> "?"
    }
}
