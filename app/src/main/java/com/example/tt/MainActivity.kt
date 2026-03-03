package com.example.tt

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GitHubRepoSearchScreen()
                }
            }
        }
    }
}
@Composable
fun GitHubRepoSearchScreen() {
    val context = LocalContext.current

    // Scope, привязанный к жизненному циклу composable (отменится при уходе из композиции)
    val scope: CoroutineScope = rememberCoroutineScope()

    // UI-состояния
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<GithubRepo>>(emptyList()) }

    // Данные (весь список репозиториев) грузим один раз из локального JSON
    var allRepos by remember { mutableStateOf<List<GithubRepo>>(emptyList()) }

    // Job для debounce (ожидание перед запуском поиска)
    var debounceJob by remember { mutableStateOf<Job?>(null) }

    // Job для реального поиска (его отменяем при новом вводе)
    var searchJob by remember { mutableStateOf<Job?>(null) }

    // Загрузка JSON из assets при появлении экрана (через rememberCoroutineScope)
    DisposableEffect(Unit) {
        val loadJob = scope.launch {
            isLoading = true
            errorText = null
            try {
                // Чтение/парсинг — в IO, чтобы не блокировать UI
                allRepos = withContext(Dispatchers.IO) {
                    readReposFromAssets(context, "github_repos.json")
                }
                // По умолчанию можно показать всё или пусто — выберем пусто
                results = emptyList()
            } catch (e: Exception) {
                errorText = "Не удалось загрузить github_repos.json: ${e.message ?: "неизвестная ошибка"}"
            } finally {
                isLoading = false
            }
        }

        onDispose {
            // При уходе с экрана отменяем загрузку (если ещё идёт)
            loadJob.cancel()
            debounceJob?.cancel()
            searchJob?.cancel()
        }
    }

    // UI
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextField(
            value = query,
            onValueChange = { newValue ->
                query = newValue

                // 1) Отменяем предыдущий debounce, если пользователь продолжает печатать
                debounceJob?.cancel()

                // 2) Запускаем новый debounce: ждём N мс, потом делаем поиск
                debounceJob = scope.launch {
                    delay(500) // debounce задержка из задания

                    // Перед запуском нового поиска отменяем предыдущий поиск
                    searchJob?.cancel()

                    // Запускаем поиск
                    searchJob = scope.launch {
                        isLoading = true
                        errorText = null

                        try {
                            // async + await, как требует задание
                            val searchTask: Deferred<List<GithubRepo>> = async {
                                // Имитируем сетевую/тяжёлую работу поиска
                                delay(300)

                                // Фильтрация по строкам.
                                withContext(Dispatchers.Default) {
                                    val q = query.trim()
                                    if (q.isEmpty()) {
                                        emptyList()
                                    } else {
                                        allRepos.filter { repo ->
                                            repo.fullName.contains(q, ignoreCase = true) ||
                                                    (repo.description?.contains(q, ignoreCase = true) == true) ||
                                                    (repo.language?.contains(q, ignoreCase = true) == true)
                                        }
                                    }
                                }
                            }

                            results = searchTask.await()
                        } catch (e: CancellationException) {
                            // Это нормальная ситуация: пользователь продолжил печатать, и поиск отменили
                        } catch (e: Exception) {
                            errorText = "Ошибка поиска: ${e.message ?: "неизвестная ошибка"}"
                        } finally {
                            isLoading = false
                        }
                    }
                }
            },
            label = { Text("Поиск репозиториев GitHub") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Индикатор загрузки во время поиска/загрузки JSON
        if (isLoading) {
            Row(modifier = Modifier.fillMaxWidth()) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Загрузка...", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Сообщение об ошибке (если есть)
        if (errorText != null) {
            Text(
                text = errorText!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Результаты в LazyColumn
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(results) { repo ->
                RepoRow(repo = repo)
            }
        }
    }
}

@Composable
private fun RepoRow(repo: GithubRepo) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = repo.fullName, style = MaterialTheme.typography.titleMedium)
        if (!repo.description.isNullOrBlank()) {
            Text(text = repo.description!!, style = MaterialTheme.typography.bodyMedium)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "★ ${repo.stars}", style = MaterialTheme.typography.bodySmall)
            Text(text = repo.language ?: "-", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Serializable
data class GithubRepo(
    val id: Long,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    @SerialName("stargazers_count") val stars: Int,
    val language: String? = null
)

// Чтение и парсинг JSON из assets
private fun readReposFromAssets(context: Context, fileName: String): List<GithubRepo> {
    val jsonText = context.assets.open(fileName).bufferedReader().use { it.readText() }
    val json = Json {
        ignoreUnknownKeys = true // безопасно, если в JSON есть лишние поля
    }
    return json.decodeFromString(jsonText)
}