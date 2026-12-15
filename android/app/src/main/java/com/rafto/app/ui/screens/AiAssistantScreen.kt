package com.rafto.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.remote.AiProposedAction
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.ui.AiChatMessage
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoBlue

@Composable
fun AiAssistantScreen(
    lang: AppLanguage,
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    onSendMessage: (String, String?, String?) -> Unit,
    onConfirmAction: (String, AiProposedAction) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSendMessage(spoken, null, null)
            }
        }
    }

    val billLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                onSendMessage("Extract expense details from this bill.", b64, mime)
            }
        }
    }

    val quickPrompts = listOf(
        "Mera is mahine ka profit batao",
        "Meri gaadi ka average mileage kya hai?",
        "Aaj 1200 rupaye ka diesel bharwaya",
        "Customer se 2000 rupaye advance mile",
        "Pending customer payments?"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(tr(lang, "Rafto AI Assistant (Hindi / English / Hinglish)", "रफ़्तो AI सहायक (हिंदी / English / Hinglish)"), fontWeight = FontWeight.Bold)
                Text(
                    tr(lang, "Reads verified DB records. Requires your confirmation before saving.", "केवल सत्यापित रिकॉर्ड पढ़ता है। सहेजने से पहले आपकी पुष्टि ज़रूरी है।"),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { p ->
                AssistChip(onClick = { onSendMessage(p, null, null) }, label = { Text(p) })
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (msg.isUser) RaftoBlue else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    msg.proposedAction?.let { action ->
                        Spacer(Modifier.height(6.dp))
                        ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.widthIn(max = 310.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tr(lang, "Confirm Entry Before Saving", "सहेजने से पहले पुष्टि करें"), fontWeight = FontWeight.Bold)
                                Text("${action.actionType}: ${action.summary}")
                                Button(onClick = { onConfirmAction(msg.id, action) }) {
                                    Text(tr(lang, "Confirm & Save", "पुष्टि करें और सहेजें"))
                                }
                            }
                        }
                    }
                }
            }
            if (isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = { billLauncher.launch("image/*") }) {
                Icon(Icons.Default.AttachFile, contentDescription = "Upload Bill")
            }
            IconButton(onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                }
                runCatching { voiceLauncher.launch(intent) }
            }) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Input")
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(tr(lang, "Ask or speak in Hindi / English...", "हिंदी या English में पूछें...")) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(onClick = {
                if (input.isNotBlank()) {
                    onSendMessage(input.trim(), null, null)
                    input = ""
                }
            }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = RaftoBlue)
            }
        }
    }
}
