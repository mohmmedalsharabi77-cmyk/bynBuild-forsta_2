package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NotificationHelper
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.core.UserPreferencesManager
import com.example.data.model.JobReportDoc
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityBookmarkDoc
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.PlanTier
import com.example.data.model.ReportReason
import com.example.data.model.ReportStatus
import com.example.data.model.UserNotificationDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.UserResumeDoc
import com.example.data.model.VerifiedOpportunityDoc
import com.example.data.remote.OfficialScholarshipDirectory
import com.example.data.repository.AiCvRepository
import com.example.data.repository.ForsatiFirestoreRepository
import com.example.data.repository.NewOpportunityInput
import com.example.data.repository.OpportunityFeedRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OpportunityFilters(
    val query: String = "",
    val category: OpportunityCategory? = null,
    val type: OpportunityType? = null,
    val locationQuery: String = "",
    val remoteOnly: Boolean = false
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

class MainViewModel(
    private val currentUser: FirebaseUser,
    private val currentUserId: String,
    private val firestoreRepo: ForsatiFirestoreRepository,
    private val feedRepo: OpportunityFeedRepository,
    private val aiCvRepo: AiCvRepository,
    private val prefsManager: UserPreferencesManager
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        currentUser.isEmailVerified && currentUser.email == ForsatiFirestoreRepository.BOOTSTRAP_ADMIN_EMAIL
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _filters = MutableStateFlow(OpportunityFilters())
    val filters: StateFlow<OpportunityFilters> = _filters.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isOfflineCacheOnly = MutableStateFlow(false)
    val isOfflineCacheOnly: StateFlow<Boolean> = _isOfflineCacheOnly.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _cvAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val cvAiState: StateFlow<AiStreamState> = _cvAiState.asStateFlow()

    private val _pitchAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val pitchAiState: StateFlow<AiStreamState> = _pitchAiState.asStateFlow()

    val appPreferences = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), com.example.core.AppPreferences())

    val userProfileState: StateFlow<UiState<UserProfileDoc?>> =
        firestoreRepo.observeUserProfile(currentUserId).toUiState("Failed to load profile")

    val resumeState: StateFlow<UiState<UserResumeDoc?>> =
        firestoreRepo.observeResume(currentUserId).toUiState("Failed to load CV")

    val bookmarksState: StateFlow<UiState<List<OpportunityBookmarkDoc>>> =
        firestoreRepo.observeBookmarks(currentUserId).toUiState("Failed to load bookmarks")

    val notificationsState: StateFlow<UiState<List<UserNotificationDoc>>> =
        firestoreRepo.observeNotifications(currentUserId).toUiState("Failed to load alerts")

    private val approvedFirestoreOpportunities: StateFlow<List<Opportunity>> =
        firestoreRepo.observeApprovedOpportunities(currentUserId)
            .map { docs -> docs.map { it.toOpportunity() } }
            .catch { error ->
                unwrapAndRethrowIfCancellation(error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val cachedLiveFeed: StateFlow<List<Opportunity>> =
        feedRepo.observeCachedOpportunities()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allOpportunities: StateFlow<List<Opportunity>> = combine(
        approvedFirestoreOpportunities,
        cachedLiveFeed,
        appPreferences
    ) { community, liveCached, prefs ->
        val isArabic = prefs.language == "ar"
        val portals = OfficialScholarshipDirectory.getOfficialPortals(isArabic)
        val combined = (community.filter { it.sponsored } + community.filter { !it.sponsored } + liveCached + portals)
        combined.distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val filteredOpportunities: StateFlow<List<Opportunity>> = combine(
        allOpportunities,
        _filters
    ) { list, f ->
        list.filter { item ->
            val matchesQuery = f.query.isBlank() ||
                item.title.contains(f.query, ignoreCase = true) ||
                item.organization.contains(f.query, ignoreCase = true) ||
                item.description.contains(f.query, ignoreCase = true) ||
                item.sourceName.contains(f.query, ignoreCase = true)
            val matchesCat = f.category == null || item.category == f.category
            val matchesType = f.type == null || item.type == f.type
            val matchesLoc = f.locationQuery.isBlank() ||
                item.city.contains(f.locationQuery, ignoreCase = true) ||
                item.country.contains(f.locationQuery, ignoreCase = true)
            val matchesRemote = !f.remoteOnly || item.remote || item.type == OpportunityType.REMOTE || item.type == OpportunityType.FREELANCE
            matchesQuery && matchesCat && matchesType && matchesLoc && matchesRemote
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminOpportunitiesState: StateFlow<UiState<List<VerifiedOpportunityDoc>>> =
        if (_isAdmin.value) {
            firestoreRepo.observeAllOpportunitiesForAdmin(currentUserId).toUiState("Failed to load moderation queue")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val reportsState: StateFlow<UiState<List<JobReportDoc>>> =
        if (_isAdmin.value) {
            firestoreRepo.observeAllReportsForAdmin(currentUserId).toUiState("Failed to load reports")
        } else {
            firestoreRepo.observeMyReports(currentUserId).toUiState("Failed to load reports")
        }

    init {
        viewModelScope.launch {
            val lang = appPreferences.value.language
            firestoreRepo.ensureUserProfile(currentUser, lang)
            val verifiedAdmin = firestoreRepo.checkIsAdmin(currentUser)
            _isAdmin.value = verifiedAdmin
            refreshLiveFeeds()
        }
    }

    fun refreshLiveFeeds() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val result = feedRepo.refreshLiveFeeds()
                _isOfflineCacheOnly.value = result.fromCacheOnly
                if (result.fromCacheOnly && result.count == 0 && !result.errorMessage.isNullOrBlank()) {
                    _statusMessage.value = result.errorMessage
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSearchQuery(query: String) {
        _filters.update { it.copy(query = query) }
    }

    fun updateFilters(
        category: OpportunityCategory?,
        type: OpportunityType?,
        locationQuery: String,
        remoteOnly: Boolean
    ) {
        _filters.update {
            it.copy(
                category = category,
                type = type,
                locationQuery = locationQuery,
                remoteOnly = remoteOnly
            )
        }
    }

    fun resetFilters() {
        _filters.value = OpportunityFilters()
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            prefsManager.setLanguage(language)
            val profile = (userProfileState.value as? UiState.Success)?.data
            if (profile != null) {
                firestoreRepo.updateUserProfile(
                    userId = currentUserId,
                    displayName = profile.displayName,
                    specialization = profile.specialization,
                    city = profile.city,
                    country = profile.country,
                    bio = profile.bio,
                    preferredLanguage = language,
                    alertsEnabled = profile.alertsEnabled
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setLargeText(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setLargeText(enabled) }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setAlertsEnabled(enabled)
            val profile = (userProfileState.value as? UiState.Success)?.data
            if (profile != null) {
                firestoreRepo.updateUserProfile(
                    userId = currentUserId,
                    displayName = profile.displayName,
                    specialization = profile.specialization,
                    city = profile.city,
                    country = profile.country,
                    bio = profile.bio,
                    preferredLanguage = profile.preferredLanguage,
                    alertsEnabled = enabled
                )
            }
        }
    }

    fun toggleBookmark(opportunity: Opportunity, currentlySaved: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleBookmark(currentUserId, opportunity, currentlySaved)
            res.onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun saveProfileAndResume(
        fullName: String,
        headline: String,
        email: String,
        phone: String,
        city: String,
        country: String,
        specialization: String,
        summary: String,
        skillsCsv: String,
        experience: String,
        education: String,
        languagesCsv: String,
        portfolioUrl: String,
        successToast: String
    ) {
        viewModelScope.launch {
            val prefs = appPreferences.value
            val profileRes = firestoreRepo.updateUserProfile(
                userId = currentUserId,
                displayName = fullName,
                specialization = specialization,
                city = city,
                country = country,
                bio = headline,
                preferredLanguage = prefs.language,
                alertsEnabled = prefs.alertsEnabled
            )
            val resume = UserResumeDoc(
                userId = currentUserId,
                fullName = fullName.trim(),
                headline = headline.trim(),
                email = email.trim(),
                phone = phone.trim(),
                city = city.trim(),
                country = country.trim(),
                summary = summary.trim(),
                skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(25),
                experience = experience.trim(),
                education = education.trim(),
                languages = languagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                portfolioUrl = portfolioUrl.trim().takeIf { it.isNotBlank() }
            )
            val cvRes = firestoreRepo.saveResume(currentUserId, resume)
            if (profileRes.isSuccess && cvRes.isSuccess) {
                _statusMessage.value = successToast
            } else {
                _statusMessage.value = (cvRes.exceptionOrNull() ?: profileRes.exceptionOrNull())?.localizedMessage
            }
        }
    }

    fun runAiCvReview(resume: UserResumeDoc) {
        val isArabic = appPreferences.value.language == "ar"
        viewModelScope.launch {
            _cvAiState.value = AiStreamState.Loading
            try {
                var latestText = ""
                aiCvRepo.streamCvReview(resume, isArabic).collect { partial ->
                    latestText = partial
                    _cvAiState.value = AiStreamState.Streaming(partial)
                }
                _cvAiState.value = AiStreamState.Success(latestText)
                firestoreRepo.saveAiFeedbackToResume(currentUserId, latestText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI CV review failed", e)
                _cvAiState.value = AiStreamState.Error(e.localizedMessage ?: "AI review failed.")
            }
        }
    }

    fun generateApplicationPitch(opportunity: Opportunity) {
        val isArabic = appPreferences.value.language == "ar"
        val resume = (resumeState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _pitchAiState.value = AiStreamState.Loading
            try {
                var latestText = ""
                aiCvRepo.streamApplicationPitch(opportunity, resume, isArabic).collect { partial ->
                    latestText = partial
                    _pitchAiState.value = AiStreamState.Streaming(partial)
                }
                _pitchAiState.value = AiStreamState.Success(latestText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI pitch generation failed", e)
                _pitchAiState.value = AiStreamState.Error(e.localizedMessage ?: "AI pitch failed.")
            }
        }
    }

    fun resetPitchState() {
        _pitchAiState.value = AiStreamState.Idle
    }

    fun selectPlanTier(tier: PlanTier, successMsg: String) {
        viewModelScope.launch {
            firestoreRepo.updatePlanTier(currentUserId, tier)
                .onSuccess { _statusMessage.value = successMsg }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun scanForMatchingOpportunities(context: Context, isArabic: Boolean) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val spec = profile?.specialization.orEmpty().trim()
        val loc = profile?.country?.ifBlank { profile.city }.orEmpty().trim()
        val list = allOpportunities.value
        val match = list.firstOrNull { opp ->
            (spec.isNotBlank() && (opp.title.contains(spec, true) || opp.description.contains(spec, true) || opp.category.name.contains(spec, true))) ||
                (loc.isNotBlank() && (opp.country.contains(loc, true) || opp.city.contains(loc, true)))
        } ?: list.firstOrNull()

        if (match == null) return
        viewModelScope.launch {
            val title = if (isArabic) "فرصة مطابقة: ${match.title}" else "Match Found: ${match.title}"
            val body = "${match.organization} • ${match.sourceName} (${match.publishedDateText})"
            firestoreRepo.createMatchNotification(
                userId = currentUserId,
                title = title,
                body = body,
                opportunityId = match.id,
                sourceUrl = match.sourceUrl
            )
            NotificationHelper.showOpportunityNotification(
                context = context,
                title = title,
                body = body,
                notificationId = match.id.hashCode(),
                isArabic = isArabic
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun submitNewOpportunity(input: NewOpportunityInput, onSuccess: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.submitOpportunity(input, _isAdmin.value)
                .onSuccess {
                    _statusMessage.value = if (_isAdmin.value) "Published" else "Submitted for review"
                    onSuccess()
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun moderateOpportunity(id: String, status: OpportunityStatus, sponsored: Boolean) {
        viewModelScope.launch {
            firestoreRepo.moderateOpportunity(id, status, sponsored)
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun submitFakeJobReport(opportunity: Opportunity, reason: ReportReason, details: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.submitReport(opportunity, reason, details)
                .onSuccess {
                    _statusMessage.value = "Report submitted"
                    onSuccess()
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun updateReportStatus(reportId: String, status: ReportStatus) {
        viewModelScope.launch {
            firestoreRepo.updateReportStatus(reportId, status)
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.deleteUserAccountData(currentUserId)
                .onSuccess { onDeleted() }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackError, root)
                emit(UiState.Error(root.message ?: fallbackError))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun unwrapAndRethrowIfCancellation(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
