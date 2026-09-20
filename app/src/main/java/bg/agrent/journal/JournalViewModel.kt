package bg.agrent.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bg.agrent.AgrentApp
import bg.agrent.api.CreateLogEntry
import bg.agrent.api.JournalApi
import bg.agrent.api.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class JournalViewModel(private val app: AgrentApp) : ViewModel() {

    data class State(
        val signedIn: Boolean = false,
        val loading: Boolean = false,
        val entries: List<LogEntry> = emptyList(),
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State(signedIn = app.auth.isSignedIn()))
    val state: StateFlow<State> = _state

    fun refreshSignInState() { _state.value = _state.value.copy(signedIn = app.auth.isSignedIn()) }

    fun load() {
        if (!app.auth.isSignedIn()) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            runCatching { JournalApi.list(app.api) }
                .onSuccess { _state.value = State(signedIn = true, entries = it) }
                .onFailure { _state.value = _state.value.copy(loading = false, error = it.message) }
        }
    }

    /**
     * The idempotency key is minted HERE, once per logical create, and reused
     * if the call is retried. Minting it inside the API layer would produce a
     * new key per attempt and duplicate the entry on a flaky connection.
     */
    fun create(entry: CreateLogEntry, onDone: () -> Unit) {
        val key = UUID.randomUUID().toString()
        viewModelScope.launch {
            runCatching { JournalApi.create(app.api, entry, key) }
                .onSuccess { load(); onDone() }
                .onFailure { _state.value = _state.value.copy(error = it.message) }
        }
    }
}
