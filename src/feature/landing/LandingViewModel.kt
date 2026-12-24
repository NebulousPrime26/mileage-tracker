package com.nebulousprime26.mileage_tracker.feature.landing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.nebulousprime26.mileage_tracker.data.preferences.SettingsRepository
import com.nebulousprime26.mileage_tracker.data.preferences.AppLanguage
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogProvider
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogRelease

class LandingViewModel(app: Application) : AndroidViewModel(app) {

    data class ChangelogUiState(
        val allReleases: List<ChangelogRelease> = emptyList(),
        val newReleases: List<ChangelogRelease> = emptyList(),
        val showPopup: Boolean = false,
        val showFullChangelog: Boolean = false,
    )

    private val settingsRepository = SettingsRepository(app)

    private val _changelog = MutableStateFlow(ChangelogUiState())
    val changelog: StateFlow<ChangelogUiState> = _changelog.asStateFlow()

    init {
        // Collect rather than read once: the ViewModel survives the Activity
        // recreation caused by AppCompatDelegate locale changes, so an
        // init-time first() would freeze the changelog in whatever language
        // the app had at first creation.
        viewModelScope.launch {
            settingsRepository.appLanguage.collect { language ->
                reloadChangelog(language)
            }
        }
    }

    private suspend fun reloadChangelog(language: AppLanguage) {
        val provider = ChangelogProvider(
            baseContext = getApplication(),
            languageTag = language.tag,
        )
        val all = provider.loadAll()
        if (all.isEmpty()) return

        val lastSeen = settingsRepository.lastSeenChangelogVersion.first()

        val newReleases: List<ChangelogRelease> = when {
            lastSeen.isBlank() -> all.take(1)
            else -> {
                val idx = all.indexOfFirst { it.version == lastSeen }
                if (idx <= 0) all.take(1) else all.take(idx)
            }
        }

        val latest = all.first().version
        val upToDate = latest == lastSeen

        _changelog.update {
            it.copy(
                allReleases = all,
                newReleases = newReleases,
                showPopup = !upToDate && newReleases.isNotEmpty(),
            )
        }
    }

    fun dismissChangelog() {
        viewModelScope.launch {
            _changelog.value.allReleases.firstOrNull()?.let {
                settingsRepository.setLastSeenChangelogVersion(it.version)
            }
            _changelog.update { it.copy(showPopup = false) }
        }
    }

    fun openFullChangelog() = _changelog.update { it.copy(showFullChangelog = true) }
    fun closeFullChangelog() = _changelog.update { it.copy(showFullChangelog = false) }

}