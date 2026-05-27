package com.example.samsung4modulepraca3_5

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONArray

data class GitHubRepo(
    val id: Int,
    val fullName: String,
    val description: String,
    val stars: Int,
    val language: String
)

suspend fun loadRepos(context: Context): List<GitHubRepo> = withContext(Dispatchers.IO) {
    val inputStream = context.resources.openRawResource(R.raw.github_repos)
    val json = inputStream.bufferedReader().use { it.readText() }
    val array = JSONArray(json)
    val result = mutableListOf<GitHubRepo>()
    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        result.add(
            GitHubRepo(
                id = obj.getInt("id"),
                fullName = obj.getString("full_name"),
                description = obj.optString("description", ""),
                stars = obj.getInt("stargazers_count"),
                language = obj.optString("language", "Unknown")
            )
        )
    }
    result
}


fun <T> CoroutineScope.debounce(
    waitMs: Long = 500L,
    destinationFunction: (T) -> Unit
): (T) -> Unit {
    var debounceJob: Job? = null
    return { param: T ->
        debounceJob?.cancel()
        debounceJob = launch {
            delay(waitMs)
            destinationFunction(param)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Task3Screen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<GitHubRepo>>(emptyList()) }
    var allRepos by remember { mutableStateOf<List<GitHubRepo>>(emptyList()) }

    LaunchedEffect(Unit) {
        allRepos = loadRepos(context)
    }

    val debouncedSearch = remember {
        scope.debounce<String>(waitMs = 500L) { q ->
            scope.launch {
                isLoading = true
                val filtered = withContext(Dispatchers.Default) {
                    delay(300L)
                    if (q.isBlank()) emptyList()
                    else allRepos.filter {
                        it.fullName.contains(q, ignoreCase = true) ||
                        it.description.contains(q, ignoreCase = true) ||
                        it.language.contains(q, ignoreCase = true)
                    }
                }
                results = filtered
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Задание 3: Поиск репозиториев") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { newText ->
                    query = newText
                    if (newText.isBlank()) {
                        isLoading = false
                        results = emptyList()
                    } else {
                        isLoading = true
                        debouncedSearch(newText)
                    }
                },
                label = { Text("Поиск репозиториев...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (query.isNotBlank() && results.isEmpty()) {
                Text(
                    text = "Ничего не найдено",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results) { repo ->
                        RepoCard(repo)
                    }
                }
            }
        }
    }
}

@Composable
fun RepoCard(repo: GitHubRepo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = repo.fullName, style = MaterialTheme.typography.titleMedium)
            if (repo.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "★ ${repo.stars}", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = repo.language,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
