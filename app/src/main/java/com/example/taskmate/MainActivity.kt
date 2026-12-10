package com.example.taskmate

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class Task(
    val id: Long,
    val title: String,
    val description: String,
    val priority: String,
    val completed: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TaskMateApp()
            }
        }
    }
}

fun loadTasks(context: Context): List<Task> {
    val prefs = context.getSharedPreferences("taskmate", Context.MODE_PRIVATE)
    val json = prefs.getString("tasks", "[]") ?: "[]"

    return try {
        val array = JSONArray(json)
        (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            Task(
                id = obj.optLong("id"),
                title = obj.optString("title"),
                description = obj.optString("description"),
                priority = obj.optString("priority", "Средний"),
                completed = obj.optBoolean("completed")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

fun saveTasks(context: Context, tasks: List<Task>) {
    val array = JSONArray()

    tasks.forEach { task ->
        array.put(
            JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("description", task.description)
                put("priority", task.priority)
                put("completed", task.completed)
            }
        )
    }

    context.getSharedPreferences("taskmate", Context.MODE_PRIVATE)
        .edit()
        .putString("tasks", array.toString())
        .apply()
}

@Composable
fun TaskMateApp() {
    val context = LocalContext.current

    val tasks = remember {
        mutableStateListOf<Task>().apply {
            addAll(loadTasks(context))
        }
    }

    var showDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("Все") }

    val activeCount = tasks.count { !it.completed }
    val completedCount = tasks.count { it.completed }

    val visibleTasks = tasks.filter {
        when (selectedFilter) {
            "Активные" -> !it.completed
            "Выполненные" -> it.completed
            else -> true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true }
            ) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "TaskMate",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Твои дела под контролем",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Мои задачи",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Осталось: $activeCount")
                        Text("Выполнено: $completedCount")
                    }

                    Text(
                        text = "$completedCount/${tasks.size}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Список задач",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Все", "Активные", "Выполненные").forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (visibleTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (tasks.isEmpty()) {
                            "Пока нет задач.\nНажми +, чтобы добавить первую!"
                        } else {
                            "Здесь пока пусто."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(
                        items = visibleTasks,
                        key = { it.id }
                    ) { task ->

                        TaskCard(
                            task = task,
                            onCheckedChange = { checked ->
                                val index = tasks.indexOfFirst { it.id == task.id }
                                if (index != -1) {
                                    tasks[index] = task.copy(completed = checked)
                                    saveTasks(context, tasks)
                                }
                            },
                            onDelete = {
                                tasks.removeAll { it.id == task.id }
                                saveTasks(context, tasks)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddTaskDialog(
            onDismiss = { showDialog = false },
            onAdd = { title, description, priority ->
                tasks.add(
                    Task(
                        id = System.currentTimeMillis(),
                        title = title,
                        description = description,
                        priority = priority
                    )
                )
                saveTasks(context, tasks)
                showDialog = false
            }
        )
    }
}

@Composable
fun TaskCard(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = onCheckedChange
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (task.completed)
                            MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )

                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(onClick = onDelete) {
                    Text("Удалить")
                }
            }

            Text(
                text = "Приоритет: ${task.priority}",
                fontSize = 12.sp,
                color = when (task.priority) {
                    "Высокий" -> MaterialTheme.colorScheme.error
                    "Низкий" -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Средний") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Новая задача")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название задачи") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание") }
                )

                Text(
                    text = "Приоритет",
                    fontWeight = FontWeight.Bold
                )

                Column {
                    listOf("Низкий", "Средний", "Высокий").forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = priority == option,
                                onClick = { priority = option }
                            )
                            Text(option)
                        }
                    }
                }
            }
        },
        confirmButton = {Button(
            onClick = {
                if (title.isNotBlank()) {
                    onAdd(title.trim(), description.trim(), priority)
                }
            },
            enabled = title.isNotBlank()
        ) {
            Text("Добавить")
        }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}