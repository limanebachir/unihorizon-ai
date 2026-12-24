package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDocTarget
import com.example.data.AiStreamState
import com.example.data.AiVaultRepository
import com.example.data.AppLanguage
import com.example.data.ApplicationEntry
import com.example.data.ApplicationStatus
import com.example.data.FallbackUniversities
import com.example.data.MatchFilter
import com.example.data.MatchScoreCalculator
import com.example.data.PreferencesRepository
import com.example.data.StudentProfile
import com.example.data.UiState
import com.example.data.University
import com.example.data.UniversitySyncRepository
import com.example.data.UserDataRepository
import com.example.data.VaultEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UniversityMatchItem(
    val university: University,
    val matchScore: Int,
    val daysLeft: Long?,
    val isSaved: Boolean
)

class MainViewModel(
    private val userDataRepository: UserDataRepository,
    private val syncRepository: UniversitySyncRepository,
    private val preferencesRepository: PreferencesRepository,
    private val aiVaultRepository: AiVaultRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _universities = MutableStateFlow<List<University>>(FallbackUniversities.list)
    val universities: StateFlow<List<University>> = _universities.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _catalogSyncedRemote = MutableStateFlow(false)
    val catalogSyncedRemote: StateFlow<Boolean> = _catalogSyncedRemote.asStateFlow()

    private val _selectedFilter = MutableStateFlow(MatchFilter.ALL)
    val selectedFilter: StateFlow<MatchFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedVaultUniId = MutableStateFlow<String?>(null)
    val selectedVaultUniId: StateFlow<String?> = _selectedVaultUniId.asStateFlow()

    private val _aiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiState: StateFlow<AiStreamState> = _aiState.asStateFlow()

    private val _events = MutableSharedFlow<UiToastEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiToastEvent> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<StudentProfile?>> = userDataRepository.observeProfile(currentUserId)
        .map<StudentProfile?, UiState<StudentProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Profile observe error", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val applicationsState: StateFlow<UiState<List<ApplicationEntry>>> =
        userDataRepository.observeApplications(currentUserId)
            .map<List<ApplicationEntry>, UiState<List<ApplicationEntry>>> { list ->
                UiState.Success(list.sortedByDescending { it.updatedAt?.seconds ?: 0L })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Applications observe error", root)
                emit(UiState.Error(root.message ?: "Failed to load tracker"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val vaultState: StateFlow<UiState<List<VaultEntry>>> =
        userDataRepository.observeVaultEntries(currentUserId)
            .map<List<VaultEntry>, UiState<List<VaultEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Vault observe error", root)
                emit(UiState.Error(root.message ?: "Failed to load AI vault"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            val initial = syncRepository.loadInitialCatalog()
            _universities.value = initial.universities
            _catalogSyncedRemote.value = initial.updatedAt != null
        }
    }

    fun setFilter(filter: MatchFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectVaultUniversity(universityId: String) {
        _selectedVaultUniId.value = universityId
        _aiState.value = AiStreamState.Idle
    }

    fun clearAiState() {
        _aiState.value = AiStreamState.Idle
    }

    fun refreshFromGithub(customUrl: String? = null) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                if (!customUrl.isNullOrBlank()) {
                    preferencesRepository.setGithubUrl(customUrl)
                }
                val result = syncRepository.syncFromGithub(customUrl)
                _universities.value = result.universities
                _catalogSyncedRemote.value = result.fromRemote || result.updatedAt != null
                if (result.fromRemote) {
                    _events.emit(UiToastEvent.SyncSuccess(result.universities.size))
                } else {
                    _events.emit(UiToastEvent.SyncFallback)
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun clearCatalogCache() {
        viewModelScope.launch {
            preferencesRepository.clearCatalogCache()
            _universities.value = FallbackUniversities.list
            _catalogSyncedRemote.value = false
            _events.emit(UiToastEvent.CacheCleared)
        }
    }

    fun saveProfile(profile: StudentProfile) {
        viewModelScope.launch {
            val res = userDataRepository.saveProfile(currentUserId, profile)
            if (res.isSuccess) {
                _events.emit(UiToastEvent.ProfileSaved)
            } else {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun toggleSaveUniversity(university: University, currentlySaved: Boolean) {
        viewModelScope.launch {
            val res = userDataRepository.saveOrToggleUniversity(
                userId = currentUserId,
                university = university,
                shouldSave = !currentlySaved
            )
            if (res.isFailure) {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun updateTrackerEntry(
        universityId: String,
        status: ApplicationStatus,
        notes: String,
        applicationDate: String,
        portalRefId: String
    ) {
        viewModelScope.launch {
            val res = userDataRepository.updateTrackerEntry(
                userId = currentUserId,
                universityId = universityId,
                status = status,
                notes = notes,
                applicationDate = applicationDate,
                portalRefId = portalRefId
            )
            if (res.isSuccess) {
                _events.emit(UiToastEvent.TrackerUpdated)
            } else {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun deleteApplication(universityId: String) {
        viewModelScope.launch {
            val res = userDataRepository.deleteApplication(currentUserId, universityId)
            if (res.isSuccess) {
                _events.emit(UiToastEvent.TrackerRemoved)
            } else {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun clearAllApplications() {
        viewModelScope.launch {
            val res = userDataRepository.clearAllApplications(currentUserId)
            if (res.isSuccess) {
                _events.emit(UiToastEvent.TrackerCleared)
            } else {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun saveVaultEntry(
        universityId: String,
        docLanguage: AppLanguage,
        motivationLetter: String,
        academicCvBullets: String,
        checklistDone: List<String>,
        notifyUser: Boolean = true
    ) {
        viewModelScope.launch {
            val res = userDataRepository.saveVaultEntry(
                userId = currentUserId,
                universityId = universityId,
                docLanguage = docLanguage,
                motivationLetter = motivationLetter,
                academicCvBullets = academicCvBullets,
                checklistDone = checklistDone
            )
            if (res.isSuccess) {
                if (notifyUser) _events.emit(UiToastEvent.VaultSaved)
            } else {
                _events.emit(UiToastEvent.SaveError)
            }
        }
    }

    fun generateWithAi(
        target: AiDocTarget,
        university: University,
        profile: StudentProfile?,
        docLanguage: AppLanguage,
        currentLetter: String,
        currentCv: String,
        checklistDone: List<String>
    ) {
        viewModelScope.launch {
            _aiState.value = AiStreamState.Loading(target)
            try {
                val resultText = when (target) {
                    AiDocTarget.LETTER -> aiVaultRepository.streamMotivationLetter(
                        university = university,
                        profile = profile,
                        language = docLanguage,
                        onChunk = { accumulated ->
                            _aiState.value = AiStreamState.Streaming(target, accumulated)
                        }
                    )
                    AiDocTarget.CV -> aiVaultRepository.streamAcademicCvBullets(
                        university = university,
                        profile = profile,
                        language = docLanguage,
                        onChunk = { accumulated ->
                            _aiState.value = AiStreamState.Streaming(target, accumulated)
                        }
                    )
                }
                if (resultText.isNotBlank()) {
                    _aiState.value = AiStreamState.Success(target, resultText)
                    userDataRepository.saveVaultEntry(
                        userId = currentUserId,
                        universityId = university.id,
                        docLanguage = docLanguage,
                        motivationLetter = if (target == AiDocTarget.LETTER) resultText else currentLetter,
                        academicCvBullets = if (target == AiDocTarget.CV) resultText else currentCv,
                        checklistDone = checklistDone
                    )
                } else {
                    _aiState.value = AiStreamState.Error("The AI returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiState.value = AiStreamState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiStreamState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun buildMatches(
        universities: List<University>,
        profile: StudentProfile?,
        applications: List<ApplicationEntry>,
        filter: MatchFilter,
        query: String
    ): List<UniversityMatchItem> {
        val savedIds = applications.filter { it.saved }.map { it.universityId }.toSet()
        val trimmedQuery = query.trim().lowercase()

        return universities
            .map { uni ->
                UniversityMatchItem(
                    university = uni,
                    matchScore = MatchScoreCalculator.calculateScore(uni, profile),
                    daysLeft = MatchScoreCalculator.daysUntilDeadline(uni.deadlineIso),
                    isSaved = uni.id in savedIds
                )
            }
            .filter { item ->
                val u = item.university
                val matchesFilter = when (filter) {
                    MatchFilter.ALL -> true
                    MatchFilter.SCHOLARSHIPS -> u.fullScholarship
                    MatchFilter.FRANCE_EUROPE -> u.region == "france_europe"
                    MatchFilter.TURKEY -> u.region == "turkey"
                    MatchFilter.CANADA -> u.region == "canada"
                    MatchFilter.GCC_GULF -> u.region == "gcc_gulf"
                    MatchFilter.HIGH_MATCH -> item.matchScore >= 80
                }
                val matchesSearch = trimmedQuery.isBlank() ||
                    u.name.lowercase().contains(trimmedQuery) ||
                    u.city.lowercase().contains(trimmedQuery) ||
                    u.country.lowercase().contains(trimmedQuery) ||
                    u.program.lowercase().contains(trimmedQuery) ||
                    u.scholarshipType.lowercase().contains(trimmedQuery)
                matchesFilter && matchesSearch
            }
            .sortedByDescending { it.matchScore }
    }

    companion object {
        private const val TAG = "MainViewModel"
    }
}

sealed interface UiToastEvent {
    data object ProfileSaved : UiToastEvent
    data object TrackerUpdated : UiToastEvent
    data object TrackerRemoved : UiToastEvent
    data object TrackerCleared : UiToastEvent
    data object VaultSaved : UiToastEvent
    data object CacheCleared : UiToastEvent
    data class SyncSuccess(val count: Int) : UiToastEvent
    data object SyncFallback : UiToastEvent
    data object SaveError : UiToastEvent
}
