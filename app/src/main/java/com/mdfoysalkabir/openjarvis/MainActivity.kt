package com.mdfoysalkabir.openjarvis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mdfoysalkabir.openjarvis.assistant.GeminiClient
import com.mdfoysalkabir.openjarvis.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ChatScreen()
                }
            }
        }
    }
}

@Composable
fun ChatScreen() {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()

    var showSettings by remember { mutableStateOf(settings.apiKey.isEmpty()) }
    var apiKeyInput by remember { mutableStateOf(settings.apiKey) }
    var modelInput by remember { mutableStateOf(settings.model) }
    var settingsMessage by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                fromUser = false,
                text = "Assalamu alaikum! Ami Open-Jarvis. Settings e Gemini API key boshaile ami real AI reply dite parbo."
            )
        )
    }
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Open-Jarvis",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { showSettings = !showSettings }) {
                Text(if (showSettings) "Close" else "Settings")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (showSettings) {
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("Gemini API key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = modelInput,
                onValueChange = { modelInput = it },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    settings.apiKey = apiKeyInput
                    settings.model = modelInput
                    settingsMessage = if (settings.apiKey.isEmpty()) {
                        "API key khali ache. Google AI Studio theke key niye boshao."
                    } else {
                        "Save hoyeche. Ekhon message pathao."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save settings")
            }
            if (settingsMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = settingsMessage, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(messages) { message ->
                val label = if (message.fromUser) "You" else "Jarvis"
                Text(
                    text = "$label: ${message.text}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        if (isSending) {
            Text(text = "Jarvis bhabche...", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Message likho") },
                modifier = Modifier.weight(1f),
                enabled = !isSending
            )
            Button(
                onClick = {
                    val text = input.trim()
                    if (text.isEmpty() || isSending) return@Button

                    messages.add(ChatMessage(fromUser = true, text = text))
                    input = ""

                    val apiKey = settings.apiKey
                    if (apiKey.isEmpty()) {
                        messages.add(
                            ChatMessage(
                                fromUser = false,
                                text = "Age Settings e Gemini API key boshao, tahole ami AI reply dite parbo."
                            )
                        )
                        showSettings = true
                        return@Button
                    }

                    isSending = true
                    val history = messages.toList()
                    scope.launch {
                        val reply = try {
                            withContext(Dispatchers.IO) {
                                GeminiClient.generateReply(apiKey, settings.model, history)
                            }
                        } catch (e: Exception) {
                            "AI reply ante parlam na: ${e.message ?: "unknown error"}. " +
                                "API key, model naam ar internet check koro."
                        }
                        messages.add(ChatMessage(fromUser = false, text = reply))
                        isSending = false
                    }
                },
                enabled = !isSending,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp)
            ) {
                Text("Send")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChatScreenPreview() {
    MaterialTheme {
        ChatScreen()
    }
}
