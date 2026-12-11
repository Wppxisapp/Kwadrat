package com.eisenhower.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

enum class Quadrant(val title: String, val sub: String, val accent: Color, val bgLight: Color, val bgDark: Color) {
    Q1("Q1: ZRÓB", "Pilne i Ważne", Color(0xFFD32F2F), Color(0xFFFFEBEE), Color(0xFF3E1A1A)),
    Q2("Q2: ZAPLANUJ", "Niepilne i Ważne", Color(0xFF1976D2), Color(0xFFE3F2FD), Color(0xFF162A3E)),
    Q3("Q3: DELEGUJ", "Pilne i Nieważne", Color(0xFFE65100), Color(0xFFFFF3E0), Color(0xFF3A2612)),
    Q4("Q4: USUŃ", "Niepilne i Nieważne", Color(0xFF616161), Color(0xFFF5F5F5), Color(0xFF242424))
}

data class Task(val id: Long, val title: String, val q: Quadrant, val done: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            val trace = throwable.stackTraceToString()
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("CrashLog", trace))
        }

        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeViewModelStoreOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)
        setContentView(root)

        try {
            val composeView = ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    val dark = isSystemInDarkTheme()
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            EisenhowerApp(dark)
                        }
                    }
                }
            }
            root.addView(composeView)
        } catch (e: Throwable) {
            val tv = TextView(this).apply {
                text = "Błąd uruchamiania:\n${e.stackTraceToString()}"
                setPadding(32, 32, 32, 32)
            }
            root.removeAllViews()
            root.addView(ScrollView(this).apply { addView(tv) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EisenhowerApp(dark: Boolean) {
    var tasks by remember {
        mutableStateOf(
            listOf(
                Task(1L, "Pilny telefon do klienta", Quadrant.Q1),
                Task(2L, "Plan projektu na tydzień", Quadrant.Q2),
                Task(3L, "Odpisać na maile", Quadrant.Q3),
                Task(4L, "Przeglądanie internetu", Quadrant.Q4)
            )
        )
    }
    var nextId by remember { mutableStateOf(5L) }
    var addFor by remember { mutableStateOf<Quadrant?>(null) }
    var moveTask by remember { mutableStateOf<Task?>(null) }
    var text by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kwadrat Eisenhowera", fontWeight = FontWeight.Bold) }) }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Quadrant.Q1 to Quadrant.Q2, Quadrant.Q3 to Quadrant.Q4).forEach { (left, right) ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(left, right).forEach { q ->
                        val qTasks = tasks.filter { it.q == q }
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (dark) q.bgDark else q.bgLight,
                            border = BorderStroke(1.5.dp, q.accent.copy(alpha = 0.5f))
                        ) {
                            Column(Modifier.fillMaxSize().padding(8.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(q.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = q.accent, maxLines = 1)
                                        Text(q.sub, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, maxLines = 1)
                                    }
                                    IconButton(onClick = { text = ""; addFor = q }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Add, "Dodaj", tint = q.accent)
                                    }
                                }
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(qTasks, key = { it.id }) { task ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = task.done,
                                                    onCheckedChange = {
                                                        tasks = tasks.map { if (it.id == task.id) it.copy(done = !it.done) else it }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Text(
                                                    text = task.title,
                                                    fontSize = 12.sp,
                                                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                                                )
                                                IconButton(onClick = { moveTask = task }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Default.ArrowForward, "Przenieś", modifier = Modifier.size(16.dp), tint = q.accent)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    addFor?.let { q ->
        AlertDialog(
            onDismissRequest = { addFor = null },
            title = { Text("Nowe zadanie (${q.title})", color = q.accent) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, placeholder = { Text("Treść zadania...") }) },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        tasks = tasks + Task(nextId++, text.trim(), q)
                        addFor = null
                    }
                }) { Text("Dodaj") }
            },
            dismissButton = { TextButton(onClick = { addFor = null }) { Text("Anuluj") } }
        )
    }

    moveTask?.let { task ->
        AlertDialog(
            onDismissRequest = { moveTask = null },
            title = { Text("Przenieś do ćwiartki:") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Quadrant.values().forEach { targetQ ->
                        OutlinedButton(
                            onClick = {
                                tasks = tasks.map { if (it.id == task.id) it.copy(q = targetQ) else it }
                                moveTask = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("${targetQ.title} (${targetQ.sub})", color = targetQ.accent) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moveTask = null }) { Text("Zamknij") } }
        )
    }
}
// KONIEC_MAIN_ACTIVITY
