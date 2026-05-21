package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.ui.AddEditScreen
import com.example.ui.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.EventViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val viewModel = ViewModelProvider(this)[EventViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf("home") }
                    var editingEventId by remember { mutableStateOf<Long?>(null) }

                    if (currentScreen == "home") {
                        HomeScreen(
                            viewModel = viewModel,
                            onAddEditRequest = { id ->
                                editingEventId = id
                                currentScreen = "add_edit"
                            }
                        )
                    } else {
                        AddEditScreen(
                            viewModel = viewModel,
                            eventId = editingEventId,
                            onNavigateBack = {
                                editingEventId = null
                                currentScreen = "home"
                            }
                        )
                    }
                }
            }
        }
    }
}

