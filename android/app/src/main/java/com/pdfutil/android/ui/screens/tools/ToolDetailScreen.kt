package com.pdfutil.android.ui.screens.tools

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pdfutil.android.data.model.JobState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolDetailScreen(
    operation: String,
    onNavigateBack: () -> Unit,
    viewModel: ToolDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(operation) { viewModel.setOperation(operation) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri -> viewModel.onFileSelected(context, uri) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(operation.replace('_', ' '), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                uiState.isCompleted -> CompletedPanel(
                    downloadUrl = uiState.downloadUrl,
                    onDownload = { uiState.downloadUrl?.let { url ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    }},
                    onReset = viewModel::reset
                )
                uiState.isProcessing -> ProcessingPanel(progress = uiState.progress)
                else -> SelectFilePanel(
                    selectedFileName = uiState.selectedFileName,
                    isUploading = uiState.isUploading,
                    error = uiState.error,
                    onSelectFile = {
                        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                            type = "application/pdf"
                            addCategory(Intent.CATEGORY_OPENABLE)
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
                        }
                        filePicker.launch(intent)
                    },
                    onProcess = { viewModel.process(context) }
                )
            }
        }
    }
}

@Composable
private fun SelectFilePanel(
    selectedFileName: String?,
    isUploading: Boolean,
    error: String?,
    onSelectFile: () -> Unit,
    onProcess: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(32.dp))
        Card(Modifier.fillMaxWidth(), onClick = onSelectFile) {
            Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.UploadFile, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                if (selectedFileName != null) {
                    Text(selectedFileName, fontWeight = FontWeight.Medium)
                    Text("Tap to change file", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("Tap to select a PDF file", style = MaterialTheme.typography.titleMedium)
                    Text("Max 500MB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onProcess,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = selectedFileName != null && !isUploading
        ) {
            if (isUploading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Uploading…")
            } else {
                Text("Process File", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ProcessingPanel(progress: Int?) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator(Modifier.size(72.dp))
        Spacer(Modifier.height(24.dp))
        Text("Processing…", style = MaterialTheme.typography.titleMedium)
        progress?.let {
            Spacer(Modifier.height(8.dp))
            Text("$it%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CompletedPanel(downloadUrl: String?, onDownload: () -> Unit, onReset: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.CheckCircle, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("Done!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Your file is ready to download", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(32.dp))
        if (downloadUrl != null) {
            Button(onClick = onDownload, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Default.Download, null)
                Spacer(Modifier.width(8.dp))
                Text("Download File")
            }
            Spacer(Modifier.height(12.dp))
        }
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) { Text("Process Another File") }
    }
}
