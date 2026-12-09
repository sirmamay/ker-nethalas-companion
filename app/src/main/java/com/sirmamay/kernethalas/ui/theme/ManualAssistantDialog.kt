package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.data.ManualAnswer
import com.sirmamay.kernethalas.data.ManualAssistant
import kotlinx.coroutines.launch

@Composable
fun ManualAssistantDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(ManualAssistant.getApiKey(context)) }
    var showKeyConfig by remember { mutableStateOf(apiKey.isBlank()) }
    var question by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<ManualAnswer?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Consultar Manual (IA)", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showKeyConfig = !showKeyConfig }) {
                    Icon(Icons.Default.Key, contentDescription = "Configurar API Key")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showKeyConfig) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API Key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            ManualAssistant.saveApiKey(context, apiKey)
                            showKeyConfig = false
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar API Key en este teléfono")
                    }
                    HorizontalDivider()
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Pregunta sobre reglas del manual...") },
                    placeholder = { Text("Ej: ¿Cómo funciona Parry o Exhaustion?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    enabled = !isLoading && question.isNotBlank(),
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = ManualAssistant.askManual(context, question.trim())
                            isLoading = false
                            result.fold(
                                onSuccess = { answer = it },
                                onFailure = { errorMessage = it.localizedMessage ?: "Error al consultar" }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isLoading) "Buscando en el manual..." else "Preguntar")
                }

                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                answer?.let { res ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = res.answer,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (res.citedPages.isNotEmpty()) {
                                Text(
                                    text = "Páginas consultadas: ${res.citedPages.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}