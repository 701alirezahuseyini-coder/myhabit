package com.alirezahuseyini.myhabit

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class HabitItem(
    val id: String,
    val title: String,
    val done: Boolean,
    val points: Int = 10
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = Color(0xFF0E7C66),
                        secondary = Color(0xFFF59E0B),
                        background = Color(0xFFF4F7F6),
                        surface = Color.White
                    )
                ) {
                    MyHabitApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyHabitApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("myhabit_prefs", Context.MODE_PRIVATE) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var newHabitTitle by remember { mutableStateOf("") }
    var pullUpsCount by remember { mutableIntStateOf(prefs.getInt("pullups", 0)) }
    var waterGlasses by remember { mutableIntStateOf(prefs.getInt("water", 0)) }
    var extraPoints by remember { mutableIntStateOf(prefs.getInt("extra_points", 0)) }
    var userGoal by remember { mutableStateOf(prefs.getString("goal", "رسیدن به استمرار ۴۰ روزه و ۲۰ بارفیکس") ?: "") }

    val defaultPrayers = remember {
        listOf(
            HabitItem("p1", "نماز صبح", prefs.getBoolean("p1", false), 15),
            HabitItem("p2", "نماز ظهر", prefs.getBoolean("p2", false), 15),
            HabitItem("p3", "نماز عصر", prefs.getBoolean("p3", false), 15),
            HabitItem("p4", "نماز مغرب", prefs.getBoolean("p4", false), 15),
            HabitItem("p5", "نماز عشا", prefs.getBoolean("p5", false), 15)
        )
    }
    val prayers = remember { mutableStateListOf<HabitItem>().apply { addAll(defaultPrayers) } }

    val habits = remember {
        mutableStateListOf<HabitItem>().apply {
            val savedJson = prefs.getString("habits_json", null)
            if (savedJson != null) {
                val arr = JSONArray(savedJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HabitItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            done = obj.getBoolean("done"),
                            points = obj.optInt("points", 10)
                        )
                    )
                }
            } else {
                addAll(
                    listOf(
                        HabitItem("h1", "مطالعه کتاب ۳۰ دقیقه", false, 15),
                        HabitItem("h2", "مرور برنامه روزانه", false, 10),
                        HabitItem("h3", "خواب منظم قبل از ۲۳:۳۰", false, 15)
                    )
                )
            }
        }
    }

    fun saveAllData() {
        val arr = JSONArray()
        habits.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("done", item.done)
                put("points", item.points)
            })
        }
        prefs.edit().apply {
            putString("habits_json", arr.toString())
            putInt("pullups", pullUpsCount)
            putInt("water", waterGlasses)
            putInt("extra_points", extraPoints)
            putString("goal", userGoal)
            prayers.forEach { putBoolean(it.id, it.done) }
            apply()
        }
    }

    val totalPoints = extraPoints +
        prayers.filter { it.done }.sumOf { it.points } +
        habits.filter { it.done }.sumOf { it.points } +
        (waterGlasses * 5) +
        (pullUpsCount * 3)

    val completedTasks = prayers.count { it.done } + habits.count { it.done }
    val totalTasks = prayers.size + habits.size
    val progressRatio = if (totalTasks > 0) completedTasks.toFloat() / totalTasks.toFloat() else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MyHabit | مدیریت عادت‌ها", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("امتیاز کل شما: $totalPoints امتیاز", fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("داشبورد", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                    label = { Text("عادت و نماز", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                    label = { Text("آب و ورزش", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("آمار و هدف", fontSize = 11.sp) }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (selectedTab) {
            0 -> DashboardScreen(
                modifier = Modifier.padding(padding),
                totalPoints = totalPoints,
                completedTasks = completedTasks,
                totalTasks = totalTasks,
                progressRatio = progressRatio,
                waterGlasses = waterGlasses,
                pullUpsCount = pullUpsCount,
                userGoal = userGoal,
                onQuickAddWater = {
                    waterGlasses += 1
                    saveAllData()
                },
                onQuickAddPullUp = {
                    pullUpsCount += 1
                    saveAllData()
                }
            )
            1 -> HabitsAndPrayersScreen(
                modifier = Modifier.padding(padding),
                prayers = prayers,
                habits = habits,
                newHabitTitle = newHabitTitle,
                onNewHabitChange = { newHabitTitle = it },
                onAddHabit = {
                    if (newHabitTitle.isNotBlank()) {
                        habits.add(0, HabitItem("h_${System.currentTimeMillis()}", newHabitTitle.trim(), false, 10))
                        newHabitTitle = ""
                        saveAllData()
                    }
                },
                onTogglePrayer = { index ->
                    val item = prayers[index]
                    prayers[index] = item.copy(done = !item.done)
                    saveAllData()
                },
                onToggleHabit = { index ->
                    val item = habits[index]
                    habits[index] = item.copy(done = !item.done)
                    saveAllData()
                }
            )
            2 -> WaterAndWorkoutScreen(
                modifier = Modifier.padding(padding),
                waterGlasses = waterGlasses,
                pullUpsCount = pullUpsCount,
                onChangeWater = { delta ->
                    waterGlasses = (waterGlasses + delta).coerceAtLeast(0)
                    saveAllData()
                },
                onChangePullUps = { delta ->
                    pullUpsCount = (pullUpsCount + delta).coerceAtLeast(0)
                    saveAllData()
                }
            )
            else -> StatsAndGoalsScreen(
                modifier = Modifier.padding(padding),
                totalPoints = totalPoints,
                progressRatio = progressRatio,
                userGoal = userGoal,
                onGoalChange = {
                    userGoal = it
                    saveAllData()
                },
                onResetDay = {
                    for (i in prayers.indices) prayers[i] = prayers[i].copy(done = false)
                    for (i in habits.indices) habits[i] = habits[i].copy(done = false)
                    waterGlasses = 0
                    pullUpsCount = 0
                    extraPoints += (totalPoints / 10)
                    saveAllData()
                }
            )
        }
    }
}

@Composable
fun DashboardScreen(
    modifier: Modifier,
    totalPoints: Int,
    completedTasks: Int,
    totalTasks: Int,
    progressRatio: Float,
    waterGlasses: Int,
    pullUpsCount: Int,
    userGoal: String,
    onQuickAddWater: () -> Unit,
    onQuickAddPullUp: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("داشبورد روزانه", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("انجام‌شده امروز: $completedTasks از $totalTasks مورد (${(progressRatio * 100).toInt()}٪)")
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.weight(1f).clickable { onQuickAddWater() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2FE))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("آب مصرفی", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("$waterGlasses لیوان", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("لمس کنید: +۱ لیوان", fontSize = 11.sp)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f).clickable { onQuickAddPullUp() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("بارفیکس و ورزش", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("$pullUpsCount حرکت", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("لمس کنید: +۱ حرکت", fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("هدف اصلی شما", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(if (userGoal.isBlank()) "هنوز هدفی ثبت نشده است." else userGoal)
                    Spacer(Modifier.height(8.dp))
                    Text("امتیاز فعلی: $totalPoints", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HabitsAndPrayersScreen(
    modifier: Modifier,
    prayers: List<HabitItem>,
    habits: List<HabitItem>,
    newHabitTitle: String,
    onNewHabitChange: (String) -> Unit,
    onAddHabit: () -> Unit,
    onTogglePrayer: (Int) -> Unit,
    onToggleHabit: (Int) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("پیگیری نمازهای روزانه", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        items(prayers.size) { index ->
            val item = prayers[index]
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onTogglePrayer(index) },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.title, fontWeight = FontWeight.Medium)
                    Checkbox(checked = item.done, onCheckedChange = { onTogglePrayer(index) })
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("عادت‌های شخصی", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newHabitTitle,
                    onValueChange = onNewHabitChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("عادت جدید بنویسید...") },
                    singleLine = true
                )
                Button(onClick = onAddHabit, modifier = Modifier.height(56.dp)) {
                    Text("ثبت")
                }
            }
        }
        items(habits.size) { index ->
            val item = habits[index]
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onToggleHabit(index) },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.title} (+${item.points})", fontWeight = FontWeight.Medium)
                    Checkbox(checked = item.done, onCheckedChange = { onToggleHabit(index) })
                }
            }
        }
    }
}

@Composable
fun WaterAndWorkoutScreen(
    modifier: Modifier,
    waterGlasses: Int,
    pullUpsCount: Int,
    onChangeWater: (Int) -> Unit,
    onChangePullUps: (Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ثبت میزان آب مصرفی", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("$waterGlasses لیوان", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0284C7))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { onChangeWater(1) }) { Text("+ ۱ لیوان") }
                    OutlinedButton(onClick = { onChangeWater(-1) }) { Text("- ۱ لیوان") }
                }
            }
        }
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("پیگیری ورزش و بارفیکس", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("$pullUpsCount بارفیکس", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFD97706))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { onChangePullUps(1) }) { Text("+ ۱ حرکت") }
                    Button(onClick = { onChangePullUps(5) }) { Text("+ ۵ حرکت") }
                    OutlinedButton(onClick = { onChangePullUps(-1) }) { Text("- ۱") }
                }
            }
        }
    }
}

@Composable
fun StatsAndGoalsScreen(
    modifier: Modifier,
    totalPoints: Int,
    progressRatio: Float,
    userGoal: String,
    onGoalChange: (String) -> Unit,
    onResetDay: () -> Unit
) {
    val weekDays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
    val sampleBars = listOf(0.45f, 0.65f, 0.55f, 0.8f, 0.7f, 0.9f, progressRatio.coerceIn(0.2f, 1f))

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("نمودار پیشرفت و تقویم عادت‌ها", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(12.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                        val stepX = size.width / sampleBars.size
                        sampleBars.forEachIndexed { idx, value ->
                            val barHeight = size.height * value * 0.8f
                            val x = idx * stepX + stepX / 2f
                            drawLine(
                                color = Color(0x
