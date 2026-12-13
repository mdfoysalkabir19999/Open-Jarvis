package com.mdfoysalkabir.openjarvis

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.os.Build
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.mdfoysalkabir.openjarvis.data.ChatHistoryStore
import com.mdfoysalkabir.openjarvis.data.NoteItem
import com.mdfoysalkabir.openjarvis.data.NotesStore
import com.mdfoysalkabir.openjarvis.data.Trade
import com.mdfoysalkabir.openjarvis.data.TradeStore
import com.mdfoysalkabir.openjarvis.data.Reminder
import com.mdfoysalkabir.openjarvis.data.ReminderStore
import com.mdfoysalkabir.openjarvis.reminders.ReminderScheduler
import com.mdfoysalkabir.openjarvis.skills.NotesCommand
import com.mdfoysalkabir.openjarvis.skills.PhoneAction
import com.mdfoysalkabir.openjarvis.skills.PhoneActionParser
import com.mdfoysalkabir.openjarvis.skills.NotesParser
import com.mdfoysalkabir.openjarvis.skills.ReminderParser
import com.mdfoysalkabir.openjarvis.skills.TradeCommand
import com.mdfoysalkabir.openjarvis.skills.TradeParser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.mdfoysalkabir.openjarvis.data.SettingsStore
import com.mdfoysalkabir.openjarvis.voice.SpeechSpeaker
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
    var speakReplies by remember { mutableStateOf(settings.speakReplies) }
    val speaker = remember { SpeechSpeaker(context) }

    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    val reminderStore = remember { ReminderStore(context) }
    val reminders = remember {
        mutableStateListOf<Reminder>().apply {
            addAll(reminderStore.load().filter { it.triggerAtMillis > System.currentTimeMillis() })
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val notesStore = remember { NotesStore(context) }
    val noteItems = remember {
        mutableStateListOf<NoteItem>().apply { addAll(notesStore.load()) }
    }

    fun refreshNotes() {
        noteItems.clear()
        noteItems.addAll(notesStore.load())
    }

    val tradeStore = remember { TradeStore(context) }
    val trades = remember {
        mutableStateListOf<Trade>().apply { addAll(tradeStore.load()) }
    }

    fun refreshTrades() {
        trades.clear()
        trades.addAll(tradeStore.load())
    }

    val historyStore = remember { ChatHistoryStore(context) }
    val messages = remember {
        val saved = historyStore.load()
        if (saved.isNotEmpty()) {
            mutableStateListOf<ChatMessage>().apply { addAll(saved) }
        } else {
            mutableStateListOf(
                ChatMessage(
                    fromUser = false,
                    text = "Assalamu alaikum! Ami Open-Jarvis. Settings e Gemini API key boshaile ami real AI reply dite parbo."
                )
            )
        }
    }

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        historyStore.save(messages)
    }
    var input by remember { mutableStateOf("") }
    var voiceMessage by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                input = spoken
                voiceMessage = "Voice shunechi. Thik thakle Send chap dao, na hole edit kore nao."
            } else {
                voiceMessage = "Voice bujhte parlam na. Abar try koro."
            }
        }
    }

    fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Kotha bolo, Jarvis shunche...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            voiceMessage = "Ei phone e voice recognition service pawa gelo na. Google app / speech service enable kore dekho."
        }
    }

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
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Jarvis mukhe reply bolbe",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(top = 12.dp)
                )
                Switch(
                    checked = speakReplies,
                    onCheckedChange = {
                        speakReplies = it
                        settings.speakReplies = it
                        if (!it) speaker.stop()
                    }
                )
            }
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
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    historyStore.clear()
                    messages.clear()
                    addMessage(
                        ChatMessage(
                            fromUser = false,
                            text = "History muche dilam. Notun kore shuru kori!"
                        )
                    )
                    settingsMessage = "Conversation history muche fela hoyeche."
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear conversation history")
            }
            if (trades.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Trade Journal", style = MaterialTheme.typography.titleMedium)
                trades.forEachIndexed { index, trade ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(
                            text = "${index + 1}. ${trade.pair} ${trade.direction} " +
                                "entry ${trade.entry} SL ${trade.stopLoss} TP ${trade.takeProfit}" +
                                (trade.exit?.let { " exit $it" } ?: " (open)") +
                                (trade.resultR?.let { " = ${"%.2f".format(it)}R" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(top = 10.dp)
                        )
                        OutlinedButton(onClick = {
                            tradeStore.remove(trade.id)
                            refreshTrades()
                        }) {
                            Text("Delete")
                        }
                    }
                }
            }
            if (noteItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Notes & To-do", style = MaterialTheme.typography.titleMedium)
                noteItems.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        if (item.isTodo) {
                            Checkbox(
                                checked = item.done,
                                onCheckedChange = {
                                    notesStore.setDone(item.id, it)
                                    refreshNotes()
                                }
                            )
                        }
                        Text(
                            text = (if (item.isTodo) "To-do: " else "Note: ") + item.text +
                                if (item.done) " (done)" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(top = 12.dp)
                        )
                        OutlinedButton(onClick = {
                            notesStore.remove(item.id)
                            refreshNotes()
                        }) {
                            Text("Delete")
                        }
                    }
                }
            }
            if (reminders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Reminders", style = MaterialTheme.typography.titleMedium)
                reminders.forEach { reminder ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(
                            text = "${reminder.text} — " + SimpleDateFormat(
                                "dd MMM, h:mm a", Locale.getDefault()
                            ).format(Date(reminder.triggerAtMillis)),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(top = 10.dp)
                        )
                        OutlinedButton(onClick = {
                            ReminderScheduler.cancel(context, reminder.id)
                            reminderStore.remove(reminder.id)
                            reminders.remove(reminder)
                        }) {
                            Text("Cancel")
                        }
                    }
                }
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

        if (voiceMessage.isNotEmpty()) {
            Text(text = voiceMessage, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { startVoiceInput() },
                enabled = !isSending,
                modifier = Modifier.padding(end = 8.dp, top = 8.dp)
            ) {
                Text("Voice")
            }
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

                    addMessage(ChatMessage(fromUser = true, text = text))
                    input = ""

                    val tradeCommand = TradeParser.parse(text)
                    if (tradeCommand != null) {
                        val reply = when (tradeCommand) {
                            is TradeCommand.LogTrade -> {
                                val trade = tradeStore.add(tradeCommand.trade)
                                refreshTrades()
                                "Trade log korlam: ${trade.pair} ${trade.direction}, " +
                                    "entry ${trade.entry}, SL ${trade.stopLoss}, " +
                                    "TP ${trade.takeProfit}, lot ${trade.lot}. " +
                                    "Plan onujayi chol, SL sorabi na."
                            }
                            is TradeCommand.CloseTrade -> {
                                val all = tradeStore.load()
                                val target = all.getOrNull(tradeCommand.index - 1)
                                if (target == null) {
                                    "Oi number er trade pelam na. 'journal dekhao' bole dekhe nao."
                                } else if (target.exit != null) {
                                    "Trade ${tradeCommand.index} agei close kora ache."
                                } else {
                                    val closed = tradeStore.close(target.id, tradeCommand.exit)
                                    refreshTrades()
                                    val rText = closed?.resultR?.let {
                                        "${"%.2f".format(it)}R"
                                    } ?: "?"
                                    val plText = closed?.profitLoss?.let {
                                        " P/L $${"%.2f".format(it)}."
                                    } ?: ""
                                    "Trade close korlam: ${target.pair} ${target.direction} " +
                                        "exit ${tradeCommand.exit}, result $rText.$plText " +
                                        "Lesson ta note rakho."
                                }
                            }
                            is TradeCommand.ShowJournal -> {
                                val all = tradeStore.load()
                                if (all.isEmpty()) {
                                    "Journal khali. Bolte paro: trade log koro BTCUSD long " +
                                        "entry 48415 sl 47300 tp 48800 lot 0.01 risk 100"
                                } else {
                                    val closed = all.filter { it.resultR != null }
                                    val wins = closed.count { (it.resultR ?: 0.0) > 0 }
                                    val totalR = closed.sumOf { it.resultR ?: 0.0 }
                                    buildString {
                                        appendLine("Trade Journal:")
                                        all.forEachIndexed { index, trade ->
                                            appendLine(
                                                "${index + 1}. ${trade.pair} ${trade.direction} " +
                                                    "entry ${trade.entry} SL ${trade.stopLoss} " +
                                                    "TP ${trade.takeProfit} lot ${trade.lot}" +
                                                    (trade.exit?.let { " exit $it" } ?: " (open)") +
                                                    (trade.resultR?.let {
                                                        " = ${"%.2f".format(it)}R"
                                                    } ?: "")
                                            )
                                        }
                                        if (closed.isNotEmpty()) {
                                            val winRate = wins * 100 / closed.size
                                            append(
                                                "Closed ${closed.size}, win $wins " +
                                                    "($winRate%), total ${"%.2f".format(totalR)}R"
                                            )
                                        }
                                    }.trim()
                                }
                            }
                        }
                        addMessage(ChatMessage(fromUser = false, text = reply))
                        if (settings.speakReplies) speaker.speak(reply)
                        return@Button
                    }

                    val phoneAction = PhoneActionParser.parse(text)
                    if (phoneAction != null) {
                        val reply = try {
                            when (phoneAction) {
                                is PhoneAction.Call -> {
                                    val intent = Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:${phoneAction.number}")
                                    )
                                    context.startActivity(intent)
                                    "Dialer khule dilam ${phoneAction.number} number e. " +
                                        "Call button chap dilei call jabe."
                                }
                                is PhoneAction.Message -> {
                                    val intent = Intent(
                                        Intent.ACTION_SENDTO,
                                        Uri.parse("smsto:${phoneAction.number}")
                                    ).apply {
                                        putExtra("sms_body", phoneAction.text)
                                    }
                                    context.startActivity(intent)
                                    "Message app khule dilam ${phoneAction.number} number er jonno, " +
                                        "lekha bosano ache. Send chap dilei jabe."
                                }
                            }
                        } catch (e: ActivityNotFoundException) {
                            "Ei phone e dialer/message app khujte parlam na."
                        }
                        addMessage(ChatMessage(fromUser = false, text = reply))
                        if (settings.speakReplies) speaker.speak(reply)
                        return@Button
                    }

                    val notesCommand = NotesParser.parse(text)
                    if (notesCommand != null) {
                        val reply = when (notesCommand) {
                            is NotesCommand.AddNote -> {
                                notesStore.add(notesCommand.text, isTodo = false)
                                refreshNotes()
                                "Note rekhe dilam: ${notesCommand.text}"
                            }
                            is NotesCommand.AddTodo -> {
                                notesStore.add(notesCommand.text, isTodo = true)
                                refreshNotes()
                                "To-do te add korlam: ${notesCommand.text}"
                            }
                            is NotesCommand.ListItems -> {
                                val items = notesStore.load()
                                if (items.isEmpty()) {
                                    "Ekhono kono note ba to-do nai. Bolte paro: note rakho ... / todo add koro ..."
                                } else {
                                    buildString {
                                        appendLine("Tor notes ar to-do:")
                                        items.forEachIndexed { index, item ->
                                            val kind = if (item.isTodo) "To-do" else "Note"
                                            val status = if (item.done) " [done]" else ""
                                            appendLine("${index + 1}. [$kind] ${item.text}$status")
                                        }
                                    }.trim()
                                }
                            }
                            is NotesCommand.CompleteTodo -> {
                                val todos = notesStore.load().filter { it.isTodo }
                                val target = todos.getOrNull(notesCommand.index - 1)
                                if (target == null) {
                                    "Oi number er to-do pelam na. Age 'todo list dekhao' bole dekhe nao."
                                } else {
                                    notesStore.setDone(target.id, true)
                                    refreshNotes()
                                    "Done mark korlam: ${target.text}. Bhalo kaj!"
                                }
                            }
                        }
                        addMessage(ChatMessage(fromUser = false, text = reply))
                        if (settings.speakReplies) speaker.speak(reply)
                        return@Button
                    }

                    val parsedReminder = ReminderParser.parse(text)
                    if (parsedReminder != null) {
                        if (Build.VERSION.SDK_INT >= 33) {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        }
                        val reminder = Reminder(
                            id = System.currentTimeMillis().toInt(),
                            text = parsedReminder.text,
                            triggerAtMillis = parsedReminder.triggerAtMillis
                        )
                        reminderStore.add(reminder)
                        reminders.add(reminder)
                        ReminderScheduler.schedule(context, reminder)
                        val whenText = SimpleDateFormat(
                            "dd MMM, h:mm a", Locale.getDefault()
                        ).format(Date(reminder.triggerAtMillis))
                        val confirmation =
                            "Thik ache! $whenText te mone koriye dibo: ${reminder.text}"
                        addMessage(ChatMessage(fromUser = false, text = confirmation))
                        if (settings.speakReplies) speaker.speak(confirmation)
                        return@Button
                    }

                    val apiKey = settings.apiKey
                    if (apiKey.isEmpty()) {
                        addMessage(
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
                        addMessage(ChatMessage(fromUser = false, text = reply))
                        if (settings.speakReplies) {
                            speaker.speak(reply)
                        }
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
