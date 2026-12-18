package com.pdfutil.android.ui.screens.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
fun DashboardScreen(
    onNavigateToTools: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onNavigateToTool: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PDF Utility", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToAccount) { Icon(Icons.Default.AccountCircle, "Account") }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                NavigationBarItem(selected = false, onClick = onNavigateToTools, icon = { Icon(Icons.Default.Build, null) }, label = { Text("Tools") })
                NavigationBarItem(selected = false, onClick = onNavigateToHistory, icon = { Icon(Icons.Default.History, null) }, label = { Text("History") })
                NavigationBarItem(selected = false, onClick = onNavigateToAccount, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Account") })
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            item {
                Spacer(Modifier.height(16.dp))
                Text("Welcome back!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                uiState.profile?.displayName?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(20.dp))
            }

            item {
                Text("Quick Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(listOf(
                        Triple("MERGE", "Merge PDF", Icons.Default.LibraryBooks),
                        Triple("SPLIT", "Split PDF", Icons.Default.CallSplit),
                        Triple("COMPRESS", "Compress", Icons.Default.Compress),
                        Triple("PDF_TO_WORD", "To Word", Icons.Default.TextSnippet),
                    )) { (op, label, icon) ->
                        Card(modifier = Modifier.width(100.dp).clickable { onNavigateToTool(op) }) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onNavigateToHistory) { Text("See all") }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (uiState.isLoading) {
                item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
            } else if (uiState.recentJobs.isEmpty()) {
                item {
                    Text("No recent activity. Try one of the tools above!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(uiState.recentJobs) { job ->
                    JobCard(job = job)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun JobCard(job: Job) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when (job.state) {
                    JobState.COMPLETED -> Icons.Default.CheckCircle
                    JobState.FAILED -> Icons.Default.Error
                    JobState.PROCESSING, JobState.QUEUED -> Icons.Default.HourglassEmpty
                    else -> Icons.Default.Schedule
                },
                contentDescription = null,
                tint = when (job.state) {
                    JobState.COMPLETED -> MaterialTheme.colorScheme.primary
                    JobState.FAILED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(job.operation.replace('_', ' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(job.state.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
