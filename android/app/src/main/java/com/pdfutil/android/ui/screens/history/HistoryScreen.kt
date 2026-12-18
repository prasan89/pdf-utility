package com.pdfutil.android.ui.screens.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pdfutil.android.data.model.Job
import com.pdfutil.android.data.model.JobState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onNavigateToDashboard: () -> Unit,
    onNavigateToTools: () -> Unit,
    onNavigateToAccount: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Job History", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = viewModel::refresh) { Icon(Icons.Default.Refresh, "Refresh") }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = false, onClick = onNavigateToDashboard, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                NavigationBarItem(selected = false, onClick = onNavigateToTools, icon = { Icon(Icons.Default.Build, null) }, label = { Text("Tools") })
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.History, null) }, label = { Text("History") })
                NavigationBarItem(selected = false, onClick = onNavigateToAccount, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Account") })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                uiState.jobs.isEmpty() -> {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("No jobs yet", style = MaterialTheme.typography.titleMedium)
                        Text("Processed files will appear here", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    item { Spacer(Modifier.height(8.dp)) }
                    items(uiState.jobs, key = { it.id }) { job -> HistoryJobCard(job); Spacer(Modifier.height(8.dp)) }
                    if (uiState.hasMore) {
                        item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (uiState.isLoadingMore) CircularProgressIndicator(Modifier.size(24.dp))
                                else TextButton(onClick = viewModel::loadMore) { Text("Load more") }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryJobCard(job: Job) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when (job.state) {
                    JobState.COMPLETED -> Icons.Default.CheckCircle
                    JobState.FAILED -> Icons.Default.Error
                    JobState.CANCELLED -> Icons.Default.Cancel
                    else -> Icons.Default.HourglassEmpty
                },
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = when (job.state) {
                    JobState.COMPLETED -> MaterialTheme.colorScheme.primary
                    JobState.FAILED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(job.operation.replace('_', ' '), fontWeight = FontWeight.Medium)
                Text(job.state.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                job.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
            if (job.state == JobState.COMPLETED) {
                Icon(Icons.Default.Download, "Download", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
