package com.example.samsung4modulepraca3_5

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONArray

data class SocialPost(
    val id: Int,
    val userId: Int,
    val title: String,
    val body: String,
    val avatarColor: String
)

data class Comment(
    val postId: Int,
    val id: Int,
    val name: String,
    val body: String
)

enum class LoadStatus { LOADING, READY, ERROR }

data class PostCardState(
    val post: SocialPost,
    val status: LoadStatus = LoadStatus.LOADING,
    val avatarColor: Color = Color.Gray,
    val comments: List<Comment> = emptyList(),
    val error: String = ""
)

suspend fun loadPosts(context: Context): List<SocialPost> = withContext(Dispatchers.IO) {
    val text = context.resources.openRawResource(R.raw.social_posts)
        .bufferedReader().use { it.readText() }
    val arr = JSONArray(text)
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        SocialPost(
            id = o.getInt("id"),
            userId = o.getInt("userId"),
            title = o.getString("title"),
            body = o.getString("body"),
            avatarColor = o.getString("avatarColor")
        )
    }
}

suspend fun loadComments(context: Context): List<Comment> = withContext(Dispatchers.IO) {
    val text = context.resources.openRawResource(R.raw.comments)
        .bufferedReader().use { it.readText() }
    val arr = JSONArray(text)
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Comment(
            postId = o.getInt("postId"),
            id = o.getInt("id"),
            name = o.getString("name"),
            body = o.getString("body")
        )
    }
}

fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color.Gray
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Task4Screen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val postStates = remember { mutableStateListOf<PostCardState>() }
    var loadingJob by remember { mutableStateOf<Job?>(null) }

    fun startLoading() {
        loadingJob?.cancel()
        postStates.clear()

        loadingJob = scope.launch {
            val postsDeferred = async { loadPosts(context) }
            val commentsDeferred = async { loadComments(context) }
            val posts = postsDeferred.await()
            val allComments = commentsDeferred.await()

            posts.forEach { post ->
                postStates.add(PostCardState(post = post))
            }

            posts.map { post ->
                launch {
                    try {
                        supervisorScope {
                            val avatarDeferred = async {
                                delay((400..1200).random().toLong())
                                if ((0..4).random() == 0)
                                    throw Exception("Аватарка не загрузилась")
                                parseColor(post.avatarColor)
                            }
                            val commentsDeferred2 = async {
                                delay((300..900).random().toLong())
                                allComments.filter { it.postId == post.id }
                            }
                            val avatar = avatarDeferred.await()
                            val comments = commentsDeferred2.await()

                            val idx = postStates.indexOfFirst { it.post.id == post.id }
                            if (idx >= 0) {
                                postStates[idx] = postStates[idx].copy(
                                    status = LoadStatus.READY,
                                    avatarColor = avatar,
                                    comments = comments
                                )
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val idx = postStates.indexOfFirst { it.post.id == post.id }
                        if (idx >= 0) {
                            postStates[idx] = postStates[idx].copy(
                                status = LoadStatus.ERROR,
                                error = e.message ?: "Ошибка загрузки"
                            )
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { startLoading() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Задание 4: Социальная лента") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = { startLoading() }) {
                        Text("Обновить")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            items(postStates) { state ->
                PostCard(state)
            }
        }
    }
}

@Composable
fun PostCard(state: PostCardState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (state.status) {
                    LoadStatus.LOADING -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.LightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                    LoadStatus.READY -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(state.avatarColor)
                        )
                    }
                    LoadStatus.ERROR -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.LightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Ошибка",
                                tint = Color.Red,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = state.post.title, style = MaterialTheme.typography.titleMedium)
                    val statusText = when (state.status) {
                        LoadStatus.LOADING -> "Загрузка..."
                        LoadStatus.READY   -> "Пользователь ${state.post.userId}"
                        LoadStatus.ERROR   -> "Ошибка: ${state.error}"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (state.status) {
                            LoadStatus.ERROR -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = state.post.body, style = MaterialTheme.typography.bodyMedium)
            if (state.status == LoadStatus.READY && state.comments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Комментарии (${state.comments.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                state.comments.forEach { comment ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${comment.name}: ${comment.body}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
