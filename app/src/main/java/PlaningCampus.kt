package com.example.planify

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

// ================= Couleurs =================
val Navy = Color(0xFF283C9F)
val NavyLight = Color(0xFFDDE2FF)
val Bg = Color(0xFFF6F7FC)
val FieldBg = Color(0xFFEEF0F8)
val Ink = Color(0xFF1B1B2F)
val Gray = Color(0xFF6B7280)
val GrayLight = Color(0xFFE9EBF2)
val Orange = Color(0xFFE08A1E)
val OrangeLight = Color(0xFFFFE9D6)
val Red = Color(0xFFD32F2F)
val RedLight = Color(0xFFFDE2E2)
val Green = Color(0xFF2E9E6B)
val GreenLight = Color(0xFFDDF5E8)
val Blue = Color(0xFF2F6FDE)
val BlueLight = Color(0xFFE3EDFF)
val Teal = Color(0xFF5EEAD4)
val TealLight = Color(0xFFD5F6F1)

// ================= Modèle =================
enum class TaskType(val label: String, val fg: Color, val bg: Color, val icon: ImageVector) {
    COURS("Cours", Blue, BlueLight, Icons.AutoMirrored.Filled.MenuBook),
    DEVOIR("Devoir", Orange, OrangeLight, Icons.AutoMirrored.Filled.Assignment),
    EXAMEN("Examen", Red, RedLight, Icons.Default.Quiz),
    AUTRE("Autre", Gray, GrayLight, Icons.AutoMirrored.Filled.Label)
}

data class SubTask(val label: String, val done: Boolean)

data class Task(
    val id: Int,
    val title: String,
    val type: TaskType,
    val subject: String,
    val date: String,          // format jj/MM/aaaa
    val start: String,         // format HH:mm
    val end: String = "",
    val place: String = "",
    val badge: String = "",
    val badgeFg: Color = Navy,
    val badgeBg: Color = NavyLight,
    val description: String = "",
    val done: Boolean = false,
    val steps: List<SubTask> = emptyList(),
    val reminder: String = "30 min avant",
    val coef: Int = 0
)

data class User(
    val first: String,
    val last: String,
    val email: String,
    val school: String = "Université de Douala",
    val track: String = "Licence 2 — Informatique & Télécoms",
    val year: String = "2025 - 2026"
) {
    val fullName: String get() = "$first $last".trim()
    val initials: String
        get() = (first.firstOrNull()?.uppercase() ?: "") + (last.firstOrNull()?.uppercase() ?: "")
}

fun Task.timeText(): String = if (end.isBlank()) start else "$start - $end"

// ================= Dates et heures =================
val fr: Locale = Locale.FRANCE

fun fmtDate(d: Date): String = SimpleDateFormat("dd/MM/yyyy", fr).format(d)

fun parseDate(s: String): Date? = try {
    SimpleDateFormat("dd/MM/yyyy", fr).parse(s)
} catch (e: Exception) {
    null
}

fun shiftedDate(days: Int): String {
    val c = Calendar.getInstance()
    c.add(Calendar.DAY_OF_YEAR, days)
    return fmtDate(c.time)
}

fun daysFromToday(s: String): Int? {
    val d = parseDate(s) ?: return null
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return ((d.time - c.timeInMillis) / 86400000.0).roundToInt()
}

fun prettyDate(s: String): String {
    val d = parseDate(s) ?: return s
    return SimpleDateFormat("EEE dd/MM", fr).format(d).replaceFirstChar { it.uppercase() }
}

fun longDate(s: String): String {
    val d = parseDate(s) ?: return s
    return SimpleDateFormat("EEEE d MMMM yyyy", fr).format(d).replaceFirstChar { it.uppercase() }
}

fun todayLong(): String =
    SimpleDateFormat("EEEE d MMMM yyyy", fr).format(Date()).replaceFirstChar { it.uppercase() }

fun monthLabel(s: String): String {
    val d = parseDate(s) ?: return "AUTRES"
    return SimpleDateFormat("MMMM yyyy", fr).format(d).uppercase()
}

fun relativeText(s: String): String {
    val n = daysFromToday(s) ?: return ""
    return when {
        n == 0 -> "Aujourd'hui"
        n == 1 -> "Demain"
        n < 0 -> "En retard de ${-n} j"
        else -> "Dans $n j"
    }
}

fun toMin(s: String): Int? {
    val p = s.split(":")
    if (p.size != 2) return null
    val h = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    return h * 60 + m
}

fun hourText(t: String): String = t.replace(":", "h")

fun utcMillis(date: String): Long? = try {
    val f = SimpleDateFormat("dd/MM/yyyy", fr)
    f.timeZone = TimeZone.getTimeZone("UTC")
    f.parse(date)?.time
} catch (e: Exception) {
    null
}

fun courseState(t: Task): Triple<String, Color, Color> {
    val c = Calendar.getInstance()
    val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    val s = toMin(t.start) ?: 0
    val e = toMin(t.end) ?: (s + 60)
    return when {
        now in s until e -> Triple("En cours", Green, GreenLight)
        now < s -> Triple("À venir", Blue, BlueLight)
        else -> Triple("Terminé", Gray, GrayLight)
    }
}

// ================= Données de départ =================
fun seedTasks(): List<Task> = listOf(
    Task(
        id = 1, title = "Programmation Web", type = TaskType.COURS, subject = "Dr. Kamga",
        date = shiftedDate(0), start = "08:00", end = "10:00", place = "Salle Amphi B"
    ),
    Task(
        id = 2, title = "Base de données", type = TaskType.COURS, subject = "Mme Tchuente",
        date = shiftedDate(0), start = "10:15", end = "12:15", place = "Salle TD 104"
    ),
    Task(
        id = 3, title = "Probabilités", type = TaskType.COURS, subject = "M. Nguemo",
        date = shiftedDate(0), start = "14:00", end = "16:00", place = "Amphi A"
    ),
    Task(
        id = 4, title = "Devoir de Web (TP Laravel)", type = TaskType.DEVOIR,
        subject = "Programmation Web", date = shiftedDate(1), start = "23:59",
        place = "Dépôt GitHub / Salle TD 104", badge = "Urgent", badgeFg = Orange, badgeBg = OrangeLight,
        description = "Finaliser le projet de gestion de blog sous Laravel 10. Implémenter l'authentification Breeze, les migrations et au moins 2 relations Eloquent. Compresser en ZIP ou lien Git.",
        steps = listOf(
            SubTask("Configuration environnement & migrations", true),
            SubTask("Authentification Breeze & Policies", false),
            SubTask("Relations Post-Commentaires Eloquent", false)
        ),
        reminder = "2 heures avant", coef = 3
    ),
    Task(
        id = 5, title = "Examen de Statistiques", type = TaskType.EXAMEN,
        subject = "Mathématiques & Info", date = shiftedDate(1), start = "09:00", end = "12:00",
        place = "Grand Amphi", badge = "Important", badgeFg = Red, badgeBg = RedLight, coef = 4
    ),
    Task(
        id = 6, title = "Cours : Base de données", type = TaskType.COURS,
        subject = "Informatique", date = shiftedDate(2), start = "10:15", end = "12:15",
        place = "Salle TD 104", badge = "Présentiel", badgeFg = Blue, badgeBg = BlueLight
    ),
    Task(
        id = 7, title = "Révision Algorithmique", type = TaskType.AUTRE,
        subject = "Autonomie", date = shiftedDate(3), start = "15:00",
        badge = "Personnel", badgeFg = Gray, badgeBg = GrayLight
    ),
    Task(
        id = 8, title = "Marketing digital (Rattrapage)", type = TaskType.EXAMEN,
        subject = "Gestion & Stratégie", date = shiftedDate(8), start = "14:00", end = "16:00",
        badge = "Session 2", badgeFg = Red, badgeBg = RedLight
    ),
    Task(
        id = 9, title = "TP Réseaux & Protocoles", type = TaskType.DEVOIR,
        subject = "Informatique", date = shiftedDate(-2), start = "18:00",
        badge = "Devoir", badgeFg = Orange, badgeBg = OrangeLight, done = true
    ),
    Task(
        id = 10, title = "Cours : Algorithmique Avancée", type = TaskType.COURS,
        subject = "Présent", date = shiftedDate(-4), start = "08:00", end = "10:00",
        badge = "Cours", badgeFg = Blue, badgeBg = BlueLight, done = true
    )
)

// ================= Sauvegarde sur le téléphone =================
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("planify_prefs", Context.MODE_PRIVATE)

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    var loggedIn: Boolean
        get() = prefs.getBoolean("logged", false)
        set(value) {
            prefs.edit().putBoolean("logged", value).apply()
        }

    var remind: Boolean
        get() = prefs.getBoolean("pref_remind", true)
        set(value) {
            prefs.edit().putBoolean("pref_remind", value).apply()
        }

    var silent: Boolean
        get() = prefs.getBoolean("pref_silent", true)
        set(value) {
            prefs.edit().putBoolean("pref_silent", value).apply()
        }

    fun hasAccount(): Boolean = prefs.contains("acc_email")

    fun register(u: User, password: String) {
        prefs.edit()
            .putString("acc_email", u.email.trim().lowercase())
            .putString("acc_hash", hash(password))
            .apply()
        saveUser(u)
    }

    fun checkLogin(email: String, password: String): Boolean =
        hasAccount() &&
                prefs.getString("acc_email", "") == email.trim().lowercase() &&
                prefs.getString("acc_hash", "") == hash(password)

    fun saveUser(u: User) {
        prefs.edit()
            .putString("acc_first", u.first)
            .putString("acc_last", u.last)
            .putString("acc_school", u.school)
            .putString("acc_track", u.track)
            .putString("acc_year", u.year)
            .apply()
    }

    fun loadUser(): User? {
        if (!hasAccount()) return null
        return User(
            first = prefs.getString("acc_first", "") ?: "",
            last = prefs.getString("acc_last", "") ?: "",
            email = prefs.getString("acc_email", "") ?: "",
            school = prefs.getString("acc_school", "") ?: "",
            track = prefs.getString("acc_track", "") ?: "",
            year = prefs.getString("acc_year", "") ?: ""
        )
    }

    fun saveTasks(list: List<Task>) {
        val arr = JSONArray()
        for (t in list) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("title", t.title)
            o.put("type", t.type.name)
            o.put("subject", t.subject)
            o.put("date", t.date)
            o.put("start", t.start)
            o.put("end", t.end)
            o.put("place", t.place)
            o.put("badge", t.badge)
            o.put("fg", t.badgeFg.toArgb())
            o.put("bg", t.badgeBg.toArgb())
            o.put("desc", t.description)
            o.put("done", t.done)
            o.put("reminder", t.reminder)
            o.put("coef", t.coef)
            val steps = JSONArray()
            for (s in t.steps) {
                val so = JSONObject()
                so.put("l", s.label)
                so.put("d", s.done)
                steps.put(so)
            }
            o.put("steps", steps)
            arr.put(o)
        }
        prefs.edit().putString("tasks", arr.toString()).apply()
    }

    fun loadTasks(): List<Task>? {
        val raw = prefs.getString("tasks", null) ?: return null
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<Task>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val steps = mutableListOf<SubTask>()
                val sa = o.optJSONArray("steps")
                if (sa != null) {
                    for (k in 0 until sa.length()) {
                        val so = sa.getJSONObject(k)
                        steps.add(SubTask(so.optString("l"), so.optBoolean("d")))
                    }
                }
                val type = try {
                    TaskType.valueOf(o.getString("type"))
                } catch (e: Exception) {
                    TaskType.AUTRE
                }
                result.add(
                    Task(
                        id = o.getInt("id"),
                        title = o.getString("title"),
                        type = type,
                        subject = o.optString("subject"),
                        date = o.optString("date"),
                        start = o.optString("start"),
                        end = o.optString("end"),
                        place = o.optString("place"),
                        badge = o.optString("badge"),
                        badgeFg = Color(o.optInt("fg", Navy.toArgb())),
                        badgeBg = Color(o.optInt("bg", NavyLight.toArgb())),
                        description = o.optString("desc"),
                        done = o.optBoolean("done"),
                        steps = steps,
                        reminder = o.optString("reminder", "30 min avant"),
                        coef = o.optInt("coef", 0)
                    )
                )
            }
            result
        } catch (e: Exception) {
            null
        }
    }
}

// ================= Navigation =================
@Composable
fun PlanifyApp() {
    val context = LocalContext.current
    val store = remember { Store(context.applicationContext) }
    val nav = rememberNavController()
    val tasks = remember {
        mutableStateListOf<Task>().apply { addAll(store.loadTasks() ?: seedTasks()) }
    }
    var user by remember { mutableStateOf(store.loadUser()) }
    val start = remember { if (store.loggedIn && store.hasAccount()) "main" else "login" }

    // Sauvegarde automatique à chaque modification de la liste
    LaunchedEffect(Unit) {
        snapshotFlow { tasks.toList() }.collect { store.saveTasks(it) }
    }

    NavHost(nav, startDestination = start) {
        composable("login") {
            LoginScreen(
                onSubmit = { email, pass ->
                    if (store.checkLogin(email, pass)) {
                        store.loggedIn = true
                        user = store.loadUser()
                        true
                    } else {
                        false
                    }
                },
                onSuccess = { nav.navigate("main") { popUpTo("login") { inclusive = true } } },
                onRegister = { nav.navigate("register") }
            )
        }
        composable("register") {
            RegisterScreen(
                onSubmit = { first, last, email, pass ->
                    store.register(User(first = first, last = last, email = email.trim().lowercase()), pass)
                    store.loggedIn = true
                    user = store.loadUser()
                },
                onCreated = { nav.navigate("main") { popUpTo("login") { inclusive = true } } },
                onLogin = { nav.popBackStack() }
            )
        }
        composable("main") {
            val current = user
            if (current != null) {
                MainScreen(
                    tasks = tasks,
                    user = current,
                    store = store,
                    onUserChange = { updated ->
                        store.saveUser(updated)
                        user = updated
                    },
                    onOpenTask = { nav.navigate("task/$it") },
                    onNewTask = { nav.navigate("form") },
                    onToggle = { id ->
                        val i = tasks.indexOfFirst { it.id == id }
                        if (i >= 0) tasks[i] = tasks[i].copy(done = !tasks[i].done)
                    },
                    onLogout = {
                        store.loggedIn = false
                        nav.navigate("login") { popUpTo("main") { inclusive = true } }
                    }
                )
            }
        }
        composable("task/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = entry.arguments?.getInt("id")
            val task = tasks.firstOrNull { it.id == id }
            if (task != null) {
                TaskDetailScreen(
                    task = task,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("form?id=${task.id}") },
                    onToggleStep = { index ->
                        val i = tasks.indexOfFirst { it.id == task.id }
                        if (i >= 0) {
                            val t = tasks[i]
                            tasks[i] = t.copy(
                                steps = t.steps.mapIndexed { k, s -> if (k == index) s.copy(done = !s.done) else s }
                            )
                        }
                    },
                    onDelete = {
                        tasks.removeAll { it.id == task.id }
                        nav.popBackStack()
                    }
                )
            }
        }
        composable(
            "form?id={id}",
            arguments = listOf(navArgument("id") {
                type = NavType.IntType
                defaultValue = -1
            })
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: -1
            val existing = tasks.firstOrNull { it.id == id }
            TaskFormScreen(
                existing = existing,
                onBack = { nav.popBackStack() },
                onSave = { draft ->
                    if (draft.id == 0) {
                        val newId = (tasks.maxOfOrNull { it.id } ?: 0) + 1
                        tasks.add(0, draft.copy(id = newId))
                    } else {
                        val i = tasks.indexOfFirst { it.id == draft.id }
                        if (i >= 0) tasks[i] = draft
                    }
                    nav.popBackStack()
                }
            )
        }
    }
}

// ================= Composants communs =================
@Composable
fun Chip(text: String, fg: Color, bg: Color, icon: ImageVector? = null) {
    Row(
        Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TopBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, bell: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", Modifier.clickable { onBack() }, tint = Ink)
        } else {
            Box(
                Modifier.size(36.dp).background(NavyLight, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.CalendarMonth, null, tint = Navy, modifier = Modifier.size(20.dp)) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = Gray)
        }
        if (bell) {
            Icon(Icons.Default.Notifications, "Notifications", tint = Ink)
            Spacer(Modifier.width(14.dp))
        }
        Box(Modifier.size(34.dp).background(Navy, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun NavyButton(text: String, icon: ImageVector? = null, arrowAfter: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Color.White)
    ) {
        if (icon != null && !arrowAfter) {
            Icon(icon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (icon != null && arrowAfter) {
            Spacer(Modifier.width(8.dp))
            Icon(icon, null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = FieldBg, unfocusedContainerColor = FieldBg,
    disabledContainerColor = FieldBg,
    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
    cursorColor = Navy
)

@Composable
fun PField(
    label: String, value: String, onChange: (String) -> Unit,
    placeholder: String = "", leading: ImageVector? = null,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier, singleLine: Boolean = true,
    minHeight: Dp = 0.dp, hint: String? = null
) {
    var visible by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
        Spacer(Modifier.height(6.dp))
        TextField(
            value = value, onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
            placeholder = { Text(placeholder, color = Gray.copy(alpha = 0.6f), fontSize = 14.sp) },
            leadingIcon = leading?.let { icon -> @Composable { Icon(icon, null, tint = Gray) } },
            trailingIcon = if (password) {
                @Composable {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            null, tint = Gray
                        )
                    }
                }
            } else null,
            singleLine = singleLine,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
            visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            colors = fieldColors()
        )
        if (hint != null) Text(hint, fontSize = 11.sp, color = Gray, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun PickerBox(label: String, text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(FieldBg)
                .clickable(onClick = onClick).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = Navy, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 14.sp, color = Ink)
        }
        Spacer(Modifier.height(14.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    PickerBox(label, value.ifBlank { "JJ/MM/AAAA" }, Icons.Default.CalendarMonth, modifier) { open = true }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMillis(value))
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis
                    if (ms != null) {
                        val f = SimpleDateFormat("dd/MM/yyyy", fr)
                        f.timeZone = TimeZone.getTimeZone("UTC")
                        onChange(f.format(Date(ms)))
                    }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Annuler") } }
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    label: String, value: String, icon: ImageVector, onChange: (String) -> Unit,
    modifier: Modifier = Modifier, allowClear: Boolean = false
) {
    var open by remember { mutableStateOf(false) }
    PickerBox(label, value.ifBlank { "--:--" }, icon, modifier) { open = true }
    if (open) {
        val minutes = toMin(value) ?: 0
        val state = rememberTimePickerState(
            initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange("%02d:%02d".format(state.hour, state.minute))
                    open = false
                }) { Text("OK") }
            },
            dismissButton = {
                Row {
                    if (allowClear) {
                        TextButton(onClick = { onChange(""); open = false }) { Text("Effacer") }
                    }
                    TextButton(onClick = { open = false }) { Text("Annuler") }
                }
            },
            text = { TimePicker(state = state) }
        )
    }
}

@Composable
fun SectionTitle(text: String, trailing: String? = null, onTrailing: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing, fontSize = 13.sp, color = Navy, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onTrailing() }
            )
        }
    }
}

@Composable
fun InfoRow(
    icon: ImageVector, iconBg: Color, iconTint: Color,
    label: String, value: String, badge: String? = null, badgeFg: Color = Navy, badgeBg: Color = NavyLight
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(iconBg, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = Gray)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
        if (badge != null) Chip(badge, badgeFg, badgeBg)
    }
}

@Composable
fun WhiteCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(16.dp),
        content = content
    )
}

@Composable
fun TaskCard(task: Task, showCheck: Boolean, onClick: () -> Unit, onCheck: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
            .clickable(onClick = onClick).height(IntrinsicSize.Min)
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(task.type.fg))
        Column(Modifier.weight(1f).padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    task.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                    modifier = Modifier.weight(1f),
                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                )
                if (task.badge.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Chip(task.badge, task.badgeFg, task.badgeBg)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(task.type.label, task.type.fg, task.type.bg, task.type.icon)
                Spacer(Modifier.width(8.dp))
                Text("• ${task.subject}", fontSize = 13.sp, color = Gray)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, null, tint = Gray, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(prettyDate(task.date), fontSize = 12.sp, color = Ink)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.Schedule, null, tint = Gray, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(task.timeText(), fontSize = 12.sp, color = Ink)
            }
            if (task.place.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.background(FieldBg, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MeetingRoom, null, tint = Gray, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(task.place, fontSize = 11.sp, color = Gray)
                }
            }
        }
        if (showCheck) {
            Box(Modifier.align(Alignment.CenterVertically).padding(end = 12.dp)) {
                Icon(
                    if (task.done) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                    "Terminer", tint = if (task.done) Green else Gray,
                    modifier = Modifier.size(26.dp).clickable { onCheck() }
                )
            }
        }
    }
}

// ================= Écran 1 : Connexion =================
@Composable
fun LoginScreen(onSubmit: (String, String) -> Boolean, onSuccess: () -> Unit, onRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }

    if (forgot) {
        AlertDialog(
            onDismissRequest = { forgot = false },
            title = { Text("Mot de passe oublié") },
            text = {
                Text("La réinitialisation par e-mail nécessite un serveur. Pour l'instant, tes données sont enregistrées uniquement sur ce téléphone : crée un nouveau compte pour repartir.")
            },
            confirmButton = { TextButton(onClick = { forgot = false }) { Text("Compris") } }
        )
    }

    Column(
        Modifier.fillMaxSize().background(Bg).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(68.dp)) {
            Box(
                Modifier.size(64.dp).align(Alignment.BottomStart).background(Navy, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            Box(Modifier.size(14.dp).align(Alignment.TopEnd).background(Teal, CircleShape))
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Planify", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(" •", fontSize = 24.sp, color = Navy)
        }
        Text("ESPACE ÉTUDIANT", fontSize = 11.sp, color = Gray, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(24.dp))
        Text("Bon retour !", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Connecte-toi pour retrouver ton emploi du temps et tes tâches.",
            fontSize = 14.sp, color = Gray, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        if (error) {
            Row(
                Modifier.fillMaxWidth().background(RedLight, RoundedCornerShape(14.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Error, null, tint = Red)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Identifiants incorrects. Vérifie ton e-mail ou mot de passe.",
                    color = Red, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.Close, "Fermer", tint = Red, modifier = Modifier.clickable { error = false })
            }
            Spacer(Modifier.height(16.dp))
        }

        PField("Adresse e-mail universitaire", email, { email = it }, "prenom.nom@univ.cm",
            leading = Icons.Default.Email, keyboard = KeyboardType.Email)
        PField("Mot de passe", password, { password = it }, "••••••••",
            leading = Icons.Default.Lock, password = true)
        Text(
            "Mot de passe oublié ?", color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.End).clickable { forgot = true }
        )
        Spacer(Modifier.height(20.dp))
        NavyButton("Se connecter", Icons.AutoMirrored.Filled.ArrowForward, arrowAfter = true) {
            if (onSubmit(email, password)) onSuccess() else error = true
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = GrayLight)
            Text("  OU  ", fontSize = 12.sp, color = Gray)
            HorizontalDivider(modifier = Modifier.weight(1f), color = GrayLight)
        }
        Spacer(Modifier.height(20.dp))
        Row {
            Text("Pas encore de compte ? ", color = Gray, fontSize = 14.sp)
            Text("S'inscrire", color = Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clickable { onRegister() })
        }
    }
}

// ================= Écran 2 : Créer mon compte =================
@Composable
fun RegisterScreen(
    onSubmit: (String, String, String, String) -> Unit,
    onCreated: () -> Unit,
    onLogin: () -> Unit
) {
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    val valid = first.isNotBlank() && last.isNotBlank() && email.contains("@") &&
            pass.length >= 8 && pass == confirm && accepted

    Column(
        Modifier.fillMaxSize().background(Bg).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(56.dp).background(NavyLight, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.CalendarMonth, null, tint = Navy, modifier = Modifier.size(28.dp)) }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Planify", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.width(8.dp))
            Chip("Campus", Blue, BlueLight)
        }
        Spacer(Modifier.height(8.dp))
        Text("Créer mon compte", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(
            "Rejoins Planify et organise tes études sereinement.",
            fontSize = 14.sp, color = Gray, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PField("Prénom", first, { first = it }, "Prénom", modifier = Modifier.weight(1f))
            PField("Nom", last, { last = it }, "Nom", modifier = Modifier.weight(1f))
        }
        PField("Adresse e-mail universitaire ou personnelle", email, { email = it }, "prenom.nom@univ.cm",
            leading = Icons.Default.Email, keyboard = KeyboardType.Email)
        PField("Mot de passe", pass, { pass = it }, "••••••••", leading = Icons.Default.Lock,
            password = true, hint = "Minimum 8 caractères requis")
        PField("Confirmation du mot de passe", confirm, { confirm = it }, "••••••••",
            leading = Icons.Default.LockReset, password = true,
            hint = if (confirm.isNotEmpty() && confirm != pass) "Les mots de passe ne correspondent pas" else null)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(accepted, { accepted = it }, colors = CheckboxDefaults.colors(checkedColor = Navy))
            Text("J'accepte les ", fontSize = 13.sp, color = Gray)
            Text("conditions d'utilisation", fontSize = 13.sp, color = Navy,
                textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)
            Text(" de Planify", fontSize = 13.sp, color = Gray)
        }
        Spacer(Modifier.height(16.dp))
        NavyButton("Créer mon compte", enabled = valid) {
            onSubmit(first.trim(), last.trim(), email, pass)
            onCreated()
        }
        Spacer(Modifier.height(18.dp))
        Row {
            Text("Déjà un compte ? ", color = Gray, fontSize = 14.sp)
            Text("Se connecter", color = Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clickable { onLogin() })
        }
    }
}

// ================= Structure principale (barre du bas) =================
@Composable
fun MainScreen(
    tasks: SnapshotStateList<Task>,
    user: User,
    store: Store,
    onUserChange: (User) -> Unit,
    onOpenTask: (Int) -> Unit,
    onNewTask: () -> Unit,
    onToggle: (Int) -> Unit,
    onLogout: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val items = listOf(
        "Accueil" to Icons.Default.Home,
        "Tâches" to Icons.Default.Checklist,
        "Historique" to Icons.Default.History,
        "Profil" to Icons.Default.Person
    )
    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                items.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, label) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Navy, selectedTextColor = Navy, indicatorColor = NavyLight,
                            unselectedIconColor = Gray, unselectedTextColor = Gray
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> HomeScreen(user, tasks, onOpenTask) { tab = 1 }
                1 -> TasksScreen(tasks, onOpenTask, onToggle, onNewTask)
                2 -> HistoryScreen(tasks, onOpenTask)
                else -> ProfileScreen(user, tasks, store, onUserChange, onLogout)
            }
        }
    }
}

// ================= Écran 3 : Accueil =================
@Composable
fun HomeScreen(user: User, tasks: List<Task>, onOpenTask: (Int) -> Unit, onGoTasks: () -> Unit) {
    val todayCourses = tasks
        .filter { it.type == TaskType.COURS && daysFromToday(it.date) == 0 }
        .sortedBy { toMin(it.start) ?: 0 }
    val alerts = tasks
        .filter { !it.done && it.type != TaskType.COURS && (daysFromToday(it.date) ?: 99) <= 2 }
        .sortedBy { daysFromToday(it.date) ?: 99 }
        .take(2)
    val upcoming = tasks
        .filter { !it.done && it.type != TaskType.COURS && (daysFromToday(it.date) ?: -1) >= 0 }
        .sortedWith(compareBy({ daysFromToday(it.date) ?: 99 }, { toMin(it.start) ?: 0 }))
        .take(3)
    val todo = tasks.count { !it.done }
    val today = tasks.count { !it.done && daysFromToday(it.date) == 0 }
    val late = tasks.count { !it.done && (daysFromToday(it.date) ?: 0) < 0 }
    val finished = tasks.count { it.done }

    Column(Modifier.fillMaxSize()) {
        TopBar("Planify", subtitle = "Accueil")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (user.first.isBlank()) "Bonjour" else "Bonjour, ${user.first}",
                        fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink
                    )
                    Text(todayLong(), fontSize = 13.sp, color = Gray)
                }
                Box(Modifier.size(46.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Notifications, null, tint = Ink)
                    if (alerts.isNotEmpty()) {
                        Box(
                            Modifier.size(9.dp).align(Alignment.TopEnd).offset(x = (-10).dp, y = 10.dp)
                                .background(Navy, CircleShape)
                        )
                    }
                }
            }

            Row(Modifier.padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Cours d'aujourd'hui", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.width(8.dp))
                Chip("${todayCourses.size} cours", Blue, BlueLight)
                Spacer(Modifier.weight(1f))
                Text("Emploi du temps", fontSize = 12.sp, color = Gray)
            }
            if (todayCourses.isEmpty()) {
                WhiteCard { Text("Aucun cours aujourd'hui.", fontSize = 14.sp, color = Gray) }
            }
            todayCourses.forEach { c ->
                val (state, stateFg, stateBg) = courseState(c)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
                        .background(Color.White).clickable { onOpenTask(c.id) }.height(IntrinsicSize.Min)
                ) {
                    Box(Modifier.width(4.dp).fillMaxHeight().background(Blue))
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${hourText(c.start)} – ${hourText(c.end.ifBlank { c.start })}",
                                fontSize = 12.sp, color = Blue, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Chip(state, stateFg, stateBg)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(c.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MeetingRoom, null, tint = Gray, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                listOf(c.place, c.subject).filter { it.isNotBlank() }.joinToString(" • "),
                                fontSize = 13.sp, color = Gray
                            )
                        }
                    }
                }
            }

            SectionTitle("Alertes & Rappels")
            if (alerts.isEmpty()) {
                WhiteCard { Text("Aucune alerte pour le moment.", fontSize = 14.sp, color = Gray) }
            }
            alerts.forEach { t ->
                val n = daysFromToday(t.date) ?: 0
                val color = if (n <= 0) Red else Orange
                Box(Modifier.padding(bottom = 10.dp)) {
                    WhiteCard(Modifier.clickable { onOpenTask(t.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(42.dp).background(t.type.bg, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) { Icon(t.type.icon, null, tint = t.type.fg) }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(t.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Ink)
                                Text(
                                    "${relativeText(t.date)} à ${hourText(t.start)}",
                                    fontSize = 12.sp, color = color, fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            SectionTitle("Résumé des tâches")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("À FAIRE", todo.toString(), Navy, NavyLight, Icons.Default.Checklist, Modifier.weight(1f))
                StatTile("AUJOURD'HUI", today.toString(), Color(0xFF0F766E), TealLight, Icons.Default.CalendarMonth, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("EN RETARD", late.toString(), Red, RedLight, Icons.Default.Warning, Modifier.weight(1f))
                StatTile("TERMINÉES", finished.toString(), Green, GreenLight, Icons.Default.CheckCircle, Modifier.weight(1f))
            }

            SectionTitle("À venir", "Voir tout", onGoTasks)
            if (upcoming.isEmpty()) {
                WhiteCard { Text("Rien de prévu. Ajoute une tâche depuis l'onglet Tâches.", fontSize = 14.sp, color = Gray) }
            }
            upcoming.forEach {
                Box(Modifier.padding(bottom = 10.dp)) {
                    TaskCard(it, showCheck = false, onClick = { onOpenTask(it.id) })
                }
            }
        }
    }
}

@Composable
fun StatTile(label: String, value: String, fg: Color, bg: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.weight(1f))
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(value, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

// ================= Écran 8 : Mes tâches =================
@Composable
fun TasksScreen(
    tasks: List<Task>, onOpenTask: (Int) -> Unit, onToggle: (Int) -> Unit, onNewTask: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<TaskType?>(null) }
    val filters = listOf<Pair<String, TaskType?>>(
        "Toutes" to null, "Cours" to TaskType.COURS, "Devoirs" to TaskType.DEVOIR,
        "Examens" to TaskType.EXAMEN, "Autres" to TaskType.AUTRE
    )
    val shown = tasks.filter {
        (selected == null || it.type == selected) &&
                (query.isBlank() || it.title.contains(query, true) || it.subject.contains(query, true))
    }
    val done = tasks.count { it.done }
    val progress = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
    val week = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Tâches", bell = true)
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Mes tâches", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Text("Organise tes échéances et cours", fontSize = 13.sp, color = Gray)
                        }
                        Box(
                            Modifier.size(44.dp).background(GrayLight, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ViewAgenda, null, tint = Gray) }
                    }
                    Spacer(Modifier.height(14.dp))
                    TextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Rechercher une matière, un cours…", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Gray) },
                        shape = RoundedCornerShape(14.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filters.forEach { (label, type) ->
                            val count = if (type == null) tasks.size else tasks.count { it.type == type }
                            val active = selected == type
                            Row(
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(if (active) NavyLight else Color.White)
                                    .clickable { selected = type }.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "$label ($count)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    color = if (active) Navy else Ink
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(FieldBg).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(46.dp).background(GreenLight, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Verified, null, tint = Green) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Semaine $week", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            Text("$done tâches accomplies sur ${tasks.size} prévues", fontSize = 12.sp, color = Gray)
                        }
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { progress }, modifier = Modifier.size(46.dp),
                                color = Navy, trackColor = Color.White, strokeWidth = 4.dp
                            )
                            Text("${(progress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Navy)
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            "Aucune tâche trouvée. Appuie sur + pour en ajouter une.",
                            fontSize = 14.sp, color = Gray, modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                }
                items(shown, key = { it.id }) { task ->
                    TaskCard(task, showCheck = true, onClick = { onOpenTask(task.id) }, onCheck = { onToggle(task.id) })
                }
            }
        }
        FloatingActionButton(
            onClick = onNewTask,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = Navy, contentColor = Color.White, shape = RoundedCornerShape(18.dp)
        ) { Icon(Icons.Default.Add, "Nouvelle tâche") }
    }
}

// ================= Écran 4 : Détail d'une tâche =================
@Composable
fun TaskDetailScreen(
    task: Task,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleStep: (Int) -> Unit,
    onDelete: () -> Unit
) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Supprimer la tâche ?") },
            text = { Text("Cette action est définitive.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; onDelete() }) { Text("Supprimer", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Annuler") } }
        )
    }
    val isDevoir = task.type == TaskType.DEVOIR

    Column(Modifier.fillMaxSize().background(Bg)) {
        TopBar("Détail D'Une Tâche", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                Icon(Icons.Default.Share, "Partager", tint = Ink)
                Spacer(Modifier.width(20.dp))
                Icon(Icons.Default.MoreVert, "Menu", tint = Ink)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(task.type.bg).padding(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.background(Color.White, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(task.type.icon, null, tint = task.type.fg, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(task.type.label, color = task.type.fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Chip(if (task.done) "Terminée" else "À faire", Navy, NavyLight)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(58.dp).background(Color.White, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) { Icon(task.type.icon, null, tint = task.type.fg, modifier = Modifier.size(30.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(task.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(task.subject, fontSize = 13.sp, color = Gray)
                    }
                }
                if (task.type == TaskType.DEVOIR || task.type == TaskType.EXAMEN) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Verified, null, tint = Orange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isDevoir) "Livrable académique noté" else "Évaluation académique",
                            fontSize = 13.sp, color = Ink, modifier = Modifier.weight(1f)
                        )
                        if (task.coef > 0) Text("Coef. ${task.coef}", fontSize = 12.sp, color = Gray)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            WhiteCard {
                InfoRow(Icons.Default.CalendarMonth, NavyLight, Navy, "Date d'échéance", longDate(task.date))
                InfoRow(
                    Icons.Default.Schedule, OrangeLight, Orange,
                    if (isDevoir) "Horaire limite" else "Horaire",
                    if (isDevoir && task.end.isBlank()) "À rendre avant ${hourText(task.start)}" else task.timeText().replace(":", "h"),
                    badge = task.badge.ifBlank { null }, badgeFg = task.badgeFg, badgeBg = task.badgeBg
                )
                InfoRow(
                    Icons.Default.Folder, BlueLight, Blue,
                    if (isDevoir) "Lieu / Support de rendu" else "Lieu",
                    task.place.ifBlank { "Non précisé" }
                )
                InfoRow(Icons.Default.NotificationsActive, GreenLight, Green, "Notification", "Rappel actif : ${task.reminder}")
            }
            Spacer(Modifier.height(16.dp))
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, null, tint = Navy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Consignes & Détails", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    task.description.ifBlank { "Aucune consigne pour cette tâche." },
                    fontSize = 14.sp, color = Ink,
                    modifier = Modifier.fillMaxWidth().background(FieldBg, RoundedCornerShape(12.dp)).padding(14.dp)
                )
                if (task.steps.isNotEmpty()) Spacer(Modifier.height(8.dp))
                task.steps.forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = step.done, onCheckedChange = { onToggleStep(i) },
                            colors = CheckboxDefaults.colors(checkedColor = Navy)
                        )
                        Text(
                            step.label, fontSize = 14.sp, color = if (step.done) Gray else Ink,
                            textDecoration = if (step.done) TextDecoration.LineThrough else null
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Column(
            Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NavyButton("Modifier la tâche", Icons.Default.Edit, onClick = onEdit)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.clickable { confirm = true }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Delete, null, tint = Red, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Supprimer la tâche", color = Red, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

// ================= Écran 5 : Historique =================
@Composable
fun HistoryScreen(tasks: List<Task>, onOpenTask: (Int) -> Unit) {
    val done = tasks.filter { it.done }.sortedByDescending { parseDate(it.date)?.time ?: 0L }
    val groups = done.groupBy { monthLabel(it.date) }
    val pct = if (tasks.isEmpty()) 0 else done.size * 100 / tasks.size

    Column(Modifier.fillMaxSize()) {
        TopBar("Historique", bell = true)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Historique", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Tâches archivées et devoirs terminés", fontSize = 13.sp, color = Gray)
                }
                Box(Modifier.size(44.dp).background(GrayLight, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.FilterList, "Filtrer", tint = Gray)
                }
            }
            Spacer(Modifier.height(14.dp))
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(GreenLight, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CheckCircle, null, tint = Green)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${done.size} accomplis", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            if (done.isEmpty()) "Valide une tâche pour la retrouver ici" else "Continue comme ça !",
                            fontSize = 12.sp, color = Gray
                        )
                    }
                    Chip("$pct% réalisé", Green, GreenLight, Icons.AutoMirrored.Filled.TrendingUp)
                }
            }
            groups.forEach { (month, items) ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CalendarMonth, null, tint = Gray, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(month, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Gray, modifier = Modifier.weight(1f))
                    Text("${items.size} tâches", fontSize = 12.sp, color = Gray)
                }
                items.forEach { t ->
                    val footIcon = when (t.type) {
                        TaskType.DEVOIR -> Icons.AutoMirrored.Filled.Send
                        TaskType.COURS -> Icons.Default.Verified
                        TaskType.EXAMEN -> Icons.Default.Star
                        TaskType.AUTRE -> Icons.Outlined.CheckCircle
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
                            .background(Color.White).clickable { onOpenTask(t.id) }.height(IntrinsicSize.Min)
                    ) {
                        Box(Modifier.width(4.dp).fillMaxHeight().background(t.type.fg))
                        Column(Modifier.weight(1f).padding(14.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(t.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Chip("Terminée", Green, GreenLight, Icons.Default.CheckCircle)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Chip(t.type.label, t.type.fg, t.type.bg, t.type.icon)
                                Spacer(Modifier.width(8.dp))
                                Text("• ${t.subject}", fontSize = 13.sp, color = Gray)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(footIcon, null, tint = Gray, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Terminé le ${t.date}", fontSize = 12.sp, color = Gray, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Gray)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            WhiteCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(44.dp).background(NavyLight, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = Navy)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Toutes vos archives sont sécurisées", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center
                    )
                    Text(
                        "Vous conservez l'historique de vos cours et devoirs tout au long de l'année universitaire.",
                        fontSize = 12.sp, color = Gray, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// ================= Écran 6 : Formulaire de tâche =================
@Composable
fun TaskFormScreen(existing: Task?, onBack: () -> Unit, onSave: (Task) -> Unit) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: TaskType.DEVOIR) }
    var subject by remember { mutableStateOf(existing?.subject?.takeIf { it != "—" } ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: fmtDate(Date())) }
    var start by remember { mutableStateOf(existing?.start ?: "14:00") }
    var end by remember { mutableStateOf(existing?.end ?: "16:00") }
    var reminder by remember { mutableStateOf(existing?.reminder ?: "30 min avant") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var menu by remember { mutableStateOf(false) }
    val reminders = listOf("À l'heure", "15 min avant", "30 min avant", "1 heure avant", "2 heures avant", "1 jour avant")

    val s = toMin(start)
    val e = toMin(end)
    val timeOk = end.isBlank() || (s != null && e != null && e > s)
    val valid = title.isNotBlank() && date.isNotBlank() && start.isNotBlank() && timeOk

    Column(Modifier.fillMaxSize().background(Bg)) {
        TopBar("Formulaire De Tâche", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (existing == null) "Nouvelle tâche" else "Modifier la tâche",
                        fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink
                    )
                    Text("Organisez vos révisions et cours en toute sérénité", fontSize = 13.sp, color = Gray)
                }
                Box(Modifier.size(44.dp).background(NavyLight, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (existing == null) Icons.Default.Add else Icons.Default.Edit, null, tint = Navy)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("Titre de la tâche *", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink, modifier = Modifier.weight(1f))
                Text("${title.length} / 100", fontSize = 12.sp, color = Gray)
            }
            Spacer(Modifier.height(6.dp))
            TextField(
                value = title, onValueChange = { if (it.length <= 100) title = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("ex: TP Laravel, Examen d'Algèbre…", fontSize = 14.sp, color = Gray.copy(alpha = 0.6f)) },
                shape = RoundedCornerShape(14.dp), colors = fieldColors()
            )
            Spacer(Modifier.height(14.dp))
            Text("Type de tâche *", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskType.entries.forEach { t ->
                    val active = type == t
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (active) OrangeLight else FieldBg)
                            .clickable { type = t }.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(t.icon, null, tint = t.fg, modifier = Modifier.size(22.dp))
                        Text(
                            t.label, fontSize = 12.sp, color = if (active) Ink else Gray,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            PField("Matière", subject, { subject = it }, "ex: Programmation Web, Mathématiques…",
                leading = Icons.AutoMirrored.Filled.MenuBook)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DatePickerField("Date *", date, { date = it }, Modifier.weight(1f))
                TimePickerField("Heure de début *", start, Icons.Default.Schedule, { start = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimePickerField("Heure de fin", end, Icons.Default.Timer, { end = it }, Modifier.weight(1f), allowClear = true)
                Column(Modifier.weight(1f)) {
                    Text("Rappel / Alerte", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Box {
                        Row(
                            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(FieldBg)
                                .clickable { menu = true }.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Alarm, null, tint = Orange, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(reminder, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.UnfoldMore, null, tint = Gray, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            reminders.forEach { r ->
                                DropdownMenuItem(text = { Text(r) }, onClick = { reminder = r; menu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
            if (!timeOk) {
                Text(
                    "L'heure de fin doit être après l'heure de début.",
                    fontSize = 12.sp, color = Red, modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            PField("Description & Lieu", description, { description = it },
                "Salle d'amphi, consignes, chapitres à réviser…",
                singleLine = false, minHeight = 120.dp)
            Row(
                Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).background(GreenLight, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Verified, null, tint = Green)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Synchronisation instantanée", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("Ajout direct à votre calendrier étudiant Planify", fontSize = 12.sp, color = Gray)
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(Bg).navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NavyButton("Enregistrer la tâche", Icons.Default.CheckCircle, enabled = valid) {
                val keepBadge = existing != null && existing.type == type
                onSave(
                    Task(
                        id = existing?.id ?: 0,
                        title = title.trim(),
                        type = type,
                        subject = subject.ifBlank { "—" },
                        date = date,
                        start = start,
                        end = end,
                        place = existing?.place ?: "",
                        badge = if (keepBadge) existing!!.badge else type.label,
                        badgeFg = if (keepBadge) existing!!.badgeFg else type.fg,
                        badgeBg = if (keepBadge) existing!!.badgeBg else type.bg,
                        description = description,
                        done = existing?.done ?: false,
                        steps = existing?.steps ?: emptyList(),
                        reminder = reminder,
                        coef = existing?.coef ?: 0
                    )
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Annuler", color = Gray, fontWeight = FontWeight.Medium, fontSize = 14.sp,
                modifier = Modifier.clickable { onBack() }.padding(8.dp)
            )
        }
    }
}

// ================= Écran 7 : Profil =================
@Composable
fun ProfileScreen(
    user: User, tasks: List<Task>, store: Store,
    onUserChange: (User) -> Unit, onLogout: () -> Unit
) {
    var remind by remember { mutableStateOf(store.remind) }
    var silent by remember { mutableStateOf(store.silent) }
    var editing by remember { mutableStateOf(false) }

    val done = tasks.count { it.done }
    val late = tasks.count { !it.done && (daysFromToday(it.date) ?: 0) < 0 }
    val punctuality = if (done + late == 0) 100 else done * 100 / (done + late)
    val courses = tasks.count { it.type == TaskType.COURS }

    if (editing) {
        EditProfileDialog(user, onDismiss = { editing = false }, onSave = { onUserChange(it); editing = false })
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Profil", bell = true)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.size(100.dp)) {
                Box(Modifier.fillMaxSize().background(NavyLight, CircleShape), contentAlignment = Alignment.Center) {
                    Text(user.initials, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Navy)
                }
                Box(
                    Modifier.size(26.dp).align(Alignment.BottomEnd).background(Green, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.CheckCircle, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            }
            Spacer(Modifier.height(10.dp))
            Text(user.fullName, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Étudiant en ${user.track.substringBefore(" —")}", fontSize = 13.sp, color = Gray)
            Spacer(Modifier.height(8.dp))
            Chip("Compte académique vérifié", Blue, BlueLight, Icons.Default.Verified)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileStat(done.toString(), "Tâches faites", Green, GreenLight, Icons.Default.CheckCircle, Modifier.weight(1f))
                ProfileStat("$punctuality%", "Ponctualité", Navy, NavyLight, Icons.Default.Bolt, Modifier.weight(1f))
                ProfileStat(courses.toString(), "Cours", Blue, BlueLight, Icons.AutoMirrored.Filled.MenuBook, Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cursus & Identité", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.Badge, null, tint = Gray)
                }
                Spacer(Modifier.height(6.dp))
                InfoRow(Icons.Default.AccountBalance, FieldBg, Gray, "Établissement", user.school)
                InfoRow(Icons.Default.School, FieldBg, Gray, "Filière & Niveau", user.track)
                InfoRow(Icons.Default.Email, FieldBg, Gray, "Adresse e-mail", user.email,
                    badge = "Non modifiable", badgeFg = Gray, badgeBg = GrayLight)
                InfoRow(Icons.Default.CalendarMonth, FieldBg, Gray, "Année académique", user.year)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(NavyLight)
                    .clickable { editing = true },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Edit, null, tint = Navy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Modifier les informations", color = Navy, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Préférences d'études", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.Tune, null, tint = Gray)
                }
                Spacer(Modifier.height(10.dp))
                PrefRow(Icons.Default.NotificationsActive, NavyLight, Navy, "Notifications de rappel",
                    "15 min avant chaque échéance", remind) { remind = it; store.remind = it }
                PrefRow(Icons.Default.DoNotDisturbOn, BlueLight, Blue, "Mode silencieux en cours",
                    "Pendant les plages horaires de cours", silent) { silent = it; store.silent = it }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(RedLight)
                    .clickable { onLogout() },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Red, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Se déconnecter", color = Red, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EditProfileDialog(user: User, onDismiss: () -> Unit, onSave: (User) -> Unit) {
    var first by remember { mutableStateOf(user.first) }
    var last by remember { mutableStateOf(user.last) }
    var school by remember { mutableStateOf(user.school) }
    var track by remember { mutableStateOf(user.track) }
    var year by remember { mutableStateOf(user.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier les informations") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(first, { first = it }, label = { Text("Prénom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(last, { last = it }, label = { Text("Nom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(school, { school = it }, label = { Text("Établissement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(track, { track = it }, label = { Text("Filière & Niveau") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(year, { year = it }, label = { Text("Année académique") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = first.isNotBlank() && last.isNotBlank(),
                onClick = {
                    onSave(
                        user.copy(
                            first = first.trim(), last = last.trim(),
                            school = school.trim(), track = track.trim(), year = year.trim()
                        )
                    )
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
fun ProfileStat(value: String, label: String, fg: Color, bg: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(bg).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(label, fontSize = 11.sp, color = Gray)
    }
}

@Composable
fun PrefRow(
    icon: ImageVector, bg: Color, tint: Color, title: String, subtitle: String,
    checked: Boolean, onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(bg, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(subtitle, fontSize = 12.sp, color = Gray)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Navy, checkedThumbColor = Color.White)
        )
    }
}