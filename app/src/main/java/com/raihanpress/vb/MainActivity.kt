package com.raihanpress.vb


import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TermuxFileEditorScreen()
            }
        }
    }
}

@Composable
fun TermuxFileEditorScreen() {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Koi file select nahi ki hai") }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            selectedUri = uri
            runCatching { readTextFromUri(context, uri) }
                .onSuccess {
                    fileText = it
                    status = "File khul gayi"
                }
                .onFailure {
                    status = "Padhne mein error: ${it.message}"
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { openFileLauncher.launch(arrayOf("*/*")) }) {
                Text("File Kholein")
            }
            Button(
                enabled = selectedUri != null,
                onClick = {
                    val uri = selectedUri ?: return@Button
                    runCatching { writeTextToUri(context, uri, fileText) }
                        .onSuccess { status = "File save ho gayi" }
                        .onFailure { status = "Save karne mein error: ${it.message}" }
                }
            ) {
                Text("Save")
            }
        }

        Text(text = status, style = MaterialTheme.typography.bodySmall)

        OutlinedTextField(
            value = fileText,
            onValueChange = { fileText = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            textStyle = TextStyle(fontFamily = FontFamily.Monospace),
            placeholder = { Text("Yahan file ka text dikhega...") }
        )
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String {
    val raw = context.contentResolver.openInputStream(uri)?.use { input ->
        input.bufferedReader(Charsets.UTF_8).readText()
    } ?: error("Input stream nahi khula")
    return raw.replace("\r\n", "\n").replace("\r", "\n")
}

private fun writeTextToUri(context: Context, uri: Uri, content: String) {
    val linuxText = content.replace("\r\n", "\n").replace("\r", "\n")
    // "wt" purani file ko truncate karke naya text likhta hai taaki extra kachra na bache
    context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
        output.write(linuxText.toByteArray(Charsets.UTF_8))
    } ?: error("Output stream nahi khula")
}