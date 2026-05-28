package com.github.quantum3600.dephelp.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.quantum3600.dephelp.services.RepositoryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DependencyPluginViewModel(private val coroutineScope: CoroutineScope) {
    var rawInput: String by mutableStateOf("")
    var selectedVersion: String by mutableStateOf("")
    var selectedScope: String by mutableStateOf("implementation")
    val checkedModulesMap = mutableStateMapOf<String, Boolean>()

    // Security & Transitive Exclusion States
    var isExclusionEnabled: Boolean by mutableStateOf(false)
    var excludeGroup: String by mutableStateOf("")
    var excludeArtifact: String by mutableStateOf("")

    // Automatic Inference States
    var isPluginMode: Boolean by mutableStateOf(false)
    var availableVersions: List<String> by mutableStateOf(listOf())
    var isHistoryLoading: Boolean by mutableStateOf(false)

    fun onInputChanged(newInput: String) {
        rawInput = newInput
        isPluginMode = newInput.isNotBlank() && !newInput.contains(":")
        if (newInput.contains(":") && newInput.substringAfter(":").isNotBlank()) {
            loadVersionHistory(newInput)
        }
    }

    private fun loadVersionHistory(coordinate: String) {
        isHistoryLoading = true
        coroutineScope.launch {
            val versions = withContext(Dispatchers.IO) {
                RepositoryService.fetchVersionsFromMavenCentral(coordinate)
            }
            if (rawInput == coordinate) {
                availableVersions = versions
                if (versions.isNotEmpty()) selectedVersion = versions.first()
                isHistoryLoading = false
            }
        }
    }
}