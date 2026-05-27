package com.example.samsung4modulepraca3_5

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.samsung4modulepraca3_5.ui.theme.Samsung4modulePraca35Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Samsung4modulePraca35Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

enum class Screen { MAIN, TASK3, TASK4 }

@Composable
fun AppNavigation() {
    var screen by remember { mutableStateOf(Screen.MAIN) }

    BackHandler(enabled = screen != Screen.MAIN) {
        screen = Screen.MAIN
    }

    when (screen) {
        Screen.MAIN -> MainMenuScreen(
            onTask3 = { screen = Screen.TASK3 },
            onTask4 = { screen = Screen.TASK4 }
        )
        Screen.TASK3 -> Task3Screen(onBack = { screen = Screen.MAIN })
        Screen.TASK4 -> Task4Screen(onBack = { screen = Screen.MAIN })
    }
}

@Composable
fun MainMenuScreen(onTask3: () -> Unit, onTask4: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Модуль 4 — Практические задания",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = onTask3,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Задание 3: Поиск репозиториев GitHub")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onTask4,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Задание 4: Социальная лента")
        }
    }
}
