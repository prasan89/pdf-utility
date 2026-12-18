package com.pdfutil.android.ui.screens.tools

import androidx.compose.foundation.clickable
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

data class ToolCategory(val label: String, val operations: List<Pair<String, String>>)

val ALL_TOOL_CATEGORIES = listOf(
    ToolCategory("Organize", listOf("MERGE" to "Merge PDF", "SPLIT" to "Split PDF", "ROTATE" to "Rotate Pages", "DELETE_PAGES" to "Delete Pages", "EXTRACT_PAGES" to "Extract Pages", "REORDER_PAGES" to "Reorder Pages")),
    ToolCategory("Optimize", listOf("COMPRESS" to "Compress PDF", "REPAIR" to "Repair PDF", "FLATTEN" to "Flatten PDF")),
    ToolCategory("Convert from PDF", listOf("PDF_TO_WORD" to "PDF to Word", "PDF_TO_EXCEL" to "PDF to Excel", "PDF_TO_POWERPOINT" to "PDF to PowerPoint", "PDF_TO_JPG" to "PDF to JPG", "PDF_TO_PNG" to "PDF to PNG", "PDF_TO_HTML" to "PDF to HTML")),
    ToolCategory("Convert to PDF", listOf("WORD_TO_PDF" to "Word to PDF", "EXCEL_TO_PDF" to "Excel to PDF", "POWERPOINT_TO_PDF" to "PowerPoint to PDF", "JPG_TO_PDF" to "JPG to PDF", "HTML_TO_PDF" to "HTML to PDF")),
    ToolCategory("Security", listOf("PROTECT" to "Protect PDF", "UNLOCK" to "Unlock PDF", "REDACT" to "Redact PDF", "SIGN" to "Sign PDF")),
    ToolCategory("Advanced", listOf("OCR" to "OCR (Text Recognition)", "WATERMARK" to "Watermark PDF", "PAGE_NUMBERS" to "Add Page Numbers", "CROP" to "Crop Pages")),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    onNavigateToDashboard: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onNavigateToTool: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("All Tools", fontWeight = FontWeight.Bold) })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = false, onClick = onNavigateToDashboard, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Build, null) }, label = { Text("Tools") })
                NavigationBarItem(selected = false, onClick = onNavigateToHistory, icon = { Icon(Icons.Default.History, null) }, label = { Text("History") })
                NavigationBarItem(selected = false, onClick = onNavigateToAccount, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Account") })
            }
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            item {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tools…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                    }
                )
                Spacer(Modifier.height(16.dp))
            }

            val filtered = if (searchQuery.isBlank()) ALL_TOOL_CATEGORIES else {
                ALL_TOOL_CATEGORIES.mapNotNull { cat ->
                    val ops = cat.operations.filter { (_, label) -> label.contains(searchQuery, ignoreCase = true) }
                    if (ops.isEmpty()) null else cat.copy(operations = ops)
                }
            }

            filtered.forEach { category ->
                item {
                    Text(category.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                }
                items(category.operations) { (op, label) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        trailingContent = { Icon(Icons.Default.ChevronRight, null) },
                        modifier = Modifier.clickable { onNavigateToTool(op) }
                    )
                    HorizontalDivider()
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
