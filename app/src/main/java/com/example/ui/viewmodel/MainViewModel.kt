package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BirthdayRepository
import com.example.data.model.Agent
import com.example.data.model.AgentContribution
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.BirthdayEvent
import com.example.data.model.EventStatus
import com.example.data.model.SettingsSnapshot
import com.example.data.model.WorkspaceSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardOverview(
    val settings: WorkspaceSettings,
    val agents: List<Agent>,
    val events: List<BirthdayEvent>,
    val needsOnboarding: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: BirthdayRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedEventId = MutableStateFlow<String?>(null)
    val selectedEventId: StateFlow<String?> = _selectedEventId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val autoTriggeredEventIds = mutableSetOf<String>()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing $label", error)
                emit(UiState.Error(error.localizedMessage ?: "Erreur lors du chargement ($label)"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val settingsState: StateFlow<UiState<SettingsSnapshot>> =
        repository.observeSettings(currentUserId).toUiState("paramètres")

    val agentsState: StateFlow<UiState<List<Agent>>> =
        repository.observeAgents(currentUserId).toUiState("agents")

    val eventsState: StateFlow<UiState<List<BirthdayEvent>>> =
        repository.observeBirthdayEvents(currentUserId).toUiState("campagnes")

    val overviewState: StateFlow<UiState<DashboardOverview>> = combine(
        settingsState,
        agentsState,
        eventsState
    ) { settingsUi, agentsUi, eventsUi ->
        when {
            settingsUi is UiState.Error -> UiState.Error(settingsUi.message)
            agentsUi is UiState.Error -> UiState.Error(agentsUi.message)
            eventsUi is UiState.Error -> UiState.Error(eventsUi.message)
            settingsUi is UiState.Success && agentsUi is UiState.Success && eventsUi is UiState.Success ->
                UiState.Success(
                    DashboardOverview(
                        settings = settingsUi.data.settings,
                        agents = agentsUi.data,
                        events = eventsUi.data,
                        needsOnboarding = !settingsUi.data.isConfigured
                    )
                )
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val selectedContributionsState: StateFlow<UiState<List<AgentContribution>>> =
        _selectedEventId
            .flatMapLatest { eventId ->
                if (eventId.isNullOrBlank()) {
                    flowOf<UiState<List<AgentContribution>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeContributions(currentUserId, eventId)
                        .map<List<AgentContribution>, UiState<List<AgentContribution>>> { UiState.Success(it) }
                        .catch { error ->
                            if (error is CancellationException) throw error
                            Log.w(TAG, "Error observing contributions", error)
                            emit(UiState.Error(error.localizedMessage ?: "Erreur lors du chargement des cotisations"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            overviewState.collect { ui ->
                if (ui is UiState.Success && !ui.data.needsOnboarding) {
                    autoOpenDueWeeklyCampaigns(ui.data)
                }
            }
        }
    }

    private suspend fun autoOpenDueWeeklyCampaigns(overview: DashboardOverview) {
        val windowDays = overview.settings.reminderDaysBefore.toInt().coerceIn(1, 30)
        val existingIds = overview.events.map { it.id }.toSet()
        val activeAgents = overview.agents.filter { it.active && it.id.isNotBlank() }

        activeAgents.forEach { agent ->
            val (daysUntil, year) = BirthdayDateUtils.nextBirthdayInfo(
                agent.birthDay.toInt(),
                agent.birthMonth.toInt()
            )
            val eventId = BirthdayDateUtils.deterministicEventId(agent.id, year)
            if (daysUntil in 0..windowDays && eventId !in existingIds && eventId !in autoTriggeredEventIds) {
                autoTriggeredEventIds.add(eventId)
                val result = repository.openOrSyncCampaign(
                    celebratedAgent = agent,
                    allAgents = overview.agents,
                    celebrationYear = year,
                    imposedAmount = overview.settings.defaultContributionAmount,
                    currency = overview.settings.currency
                )
                if (result.isSuccess) {
                    _snackbarEvents.tryEmit(
                        "Cotisation J-$daysUntil ouverte pour ${agent.fullName} (${BirthdayDateUtils.formatAmount(overview.settings.defaultContributionAmount, overview.settings.currency)}/agent)"
                    )
                } else {
                    autoTriggeredEventIds.remove(eventId)
                }
            }
        }
    }

    fun selectEvent(eventId: String?) {
        _selectedEventId.value = eventId
    }

    fun addOrUpdateAgent(agent: Agent, isEdit: Boolean) {
        viewModelScope.launch {
            val res = if (isEdit) repository.updateAgent(agent) else repository.addAgent(agent)
            res.onSuccess {
                _snackbarEvents.tryEmit(if (isEdit) "Fiche agent mise à jour" else "${agent.fullName} ajouté à l'équipe")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Impossible d'enregistrer l'agent")
            }
        }
    }

    fun deleteAgent(agent: Agent) {
        viewModelScope.launch {
            repository.deleteAgent(agent.id)
                .onSuccess { _snackbarEvents.tryEmit("${agent.fullName} retiré de l'annuaire") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la suppression") }
        }
    }

    fun openOrSyncCampaign(
        agent: Agent,
        allAgents: List<Agent>,
        settings: WorkspaceSettings,
        openDetailOnSuccess: Boolean = false,
    ) {
        viewModelScope.launch {
            val (_, year) = BirthdayDateUtils.nextBirthdayInfo(agent.birthDay.toInt(), agent.birthMonth.toInt())
            repository.openOrSyncCampaign(
                celebratedAgent = agent,
                allAgents = allAgents,
                celebrationYear = year,
                imposedAmount = settings.defaultContributionAmount,
                currency = settings.currency
            ).onSuccess { eventId ->
                if (openDetailOnSuccess) {
                    _selectedEventId.value = eventId
                }
                _snackbarEvents.tryEmit("Cotisation ouverte pour ${agent.fullName}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Impossible d'ouvrir la cotisation")
            }
        }
    }

    fun toggleContribution(
        event: BirthdayEvent,
        contribution: AgentContribution,
        paid: Boolean,
        paymentMethod: String,
        note: String,
        allContributions: List<AgentContribution>,
    ) {
        viewModelScope.launch {
            repository.toggleContributionPaid(
                event = event,
                contribution = contribution,
                paid = paid,
                paymentMethod = paymentMethod,
                note = note,
                allContributions = allContributions
            ).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur de mise à jour")
            }
        }
    }

    fun markAllPaid(
        event: BirthdayEvent,
        contributions: List<AgentContribution>,
        paymentMethod: String = "Espèces",
    ) {
        viewModelScope.launch {
            repository.markAllContributionsPaid(event, contributions, paymentMethod)
                .onSuccess { _snackbarEvents.tryEmit("Toutes les cotisations ont été validées") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la validation") }
        }
    }

    fun updateEventDetails(
        event: BirthdayEvent,
        giftTitle: String,
        partyDetails: String,
        imposedAmount: Double,
        contributions: List<AgentContribution>,
    ) {
        viewModelScope.launch {
            repository.updateEventDetails(event, giftTitle, partyDetails, imposedAmount, contributions)
                .onSuccess { _snackbarEvents.tryEmit("Organisation et montant mis à jour") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur de mise à jour") }
        }
    }

    fun updateEventStatus(eventId: String, status: EventStatus) {
        viewModelScope.launch {
            repository.updateEventStatus(eventId, status)
                .onSuccess { _snackbarEvents.tryEmit("Statut mis à jour : ${status.labelFr}") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Impossible de modifier le statut") }
        }
    }

    fun saveSettings(settings: WorkspaceSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
                .onSuccess { _snackbarEvents.tryEmit("Paramètres enregistrés") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur d'enregistrement") }
        }
    }

    fun setAllAgentsActive(active: Boolean) {
        viewModelScope.launch {
            repository.setAllAgentsActive(active)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (active) "Tous les agents sont maintenant actifs"
                        else "Tous les agents ont été désactivés"
                    )
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la mise à jour") }
        }
    }

    fun closeAllActiveCampaigns() {
        viewModelScope.launch {
            repository.closeAllActiveCampaigns()
                .onSuccess { _snackbarEvents.tryEmit("Toutes les campagnes actives ont été clôturées") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la clôture") }
        }
    }

    fun clearCampaignsAndContributions() {
        viewModelScope.launch {
            repository.clearCampaignsAndContributions()
                .onSuccess {
                    _selectedEventId.value = null
                    _snackbarEvents.tryEmit("Historique des cotisations et campagnes réinitialisé")
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la réinitialisation") }
        }
    }

    fun clearAllWorkspaceData(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAllWorkspaceData()
                .onSuccess {
                    _selectedEventId.value = null
                    onCleared()
                    _snackbarEvents.tryEmit("Toutes les données (agents et cotisations) ont été effacées")
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Erreur lors de la suppression") }
        }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
