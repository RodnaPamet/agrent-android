package bg.agrent.journal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bg.agrent.AgrentApp
import bg.agrent.api.CreateLogEntry
import bg.agrent.api.LogEntryStatus
import bg.agrent.api.LogEntryType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(app: AgrentApp) {
    val vm = remember { JournalViewModel(app) }
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var composing by remember { mutableStateOf(false) }

    LaunchedEffect(state.signedIn) { if (state.signedIn) vm.load() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Дневник") }) },
        floatingActionButton = {
            if (state.signedIn) {
                FloatingActionButton(onClick = { composing = true }) { Text("+") }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when {
                !state.signedIn -> Column(
                    Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally
                ) {
                    Text("Влезте в профила си")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { app.auth.begin(context) }) { Text("Вход") }
                }

                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                state.error != null -> Column(Modifier.padding(16.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.load() }) { Text("Опитай пак") }
                }

                state.entries.isEmpty() -> Text(
                    "Няма записи", Modifier.align(Alignment.Center)
                )

                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.entries) { e ->
                        ListItem(
                            headlineContent = { Text(e.title) },
                            supportingContent = { Text("${e.type.label} · ${e.status.label}") },
                            trailingContent = { Text(e.occurredAt.take(10)) },
                        )
                        HorizontalDivider()
                    }
                }
            }

            if (composing) {
                NewEntrySheet(
                    onDismiss = { composing = false },
                    onSave = { title, type, notes ->
                        vm.create(
                            CreateLogEntry(
                                type = type,
                                status = LogEntryStatus.DONE,
                                title = title,
                                notes = notes.ifBlank { null },
                            )
                        ) { composing = false }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewEntrySheet(
    onDismiss: () -> Unit,
    onSave: (String, LogEntryType, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(LogEntryType.ACTIVITY) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Заглавие") },
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notes, { notes = it }, label = { Text("Бележки") },
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.heightIn(max = 180.dp)) {
                items(LogEntryType.entries.toList()) { t ->
                    ListItem(
                        headlineContent = { Text(t.label) },
                        leadingContent = { RadioButton(t == type, onClick = { type = t }) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onSave(title, type, notes) },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Запази") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
