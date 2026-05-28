package com.github.quantum3600.dephelp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.ExperimentalJewelApi
import org.jetbrains.jewel.ui.component.Checkbox
import org.jetbrains.jewel.ui.component.Dropdown
import org.jetbrains.jewel.ui.component.RadioButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField

@OptIn(ExperimentalJewelApi::class)
@Composable
fun DependencyDialogContent(
    availableModules: List<String>,
    viewModel: DependencyPluginViewModel
) {
    LaunchedEffect(availableModules) {
        availableModules.forEach { module ->
            if (!viewModel.checkedModulesMap.containsKey(module)) {
                viewModel.checkedModulesMap[module] = availableModules.size == 1
            }
        }
    }
    val inputState = remember { TextFieldState(viewModel.rawInput) }
    val excludeGroupState = remember { TextFieldState(viewModel.excludeGroup) }
    val excludeArtifactState = remember { TextFieldState(viewModel.excludeArtifact) }
    Column(
        modifier = Modifier.padding(16.dp).width(480.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Search Package or input explicit ID:")
        TextField(
            state = inputState,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g., com.squareup.retrofit2:retrofit  OR  org.jetbrains.kotlin.jvm") }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Inferred Mode:")
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = !viewModel.isPluginMode, onClick = { viewModel.isPluginMode = false })
                Spacer(modifier = Modifier.width(4.dp))
                Text("Library Dependency")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = viewModel.isPluginMode, onClick = { viewModel.isPluginMode = true })
                Spacer(modifier = Modifier.width(4.dp))
                Text("Gradle Plugin")
            }
        }

        Text("Target Version:")
        if (viewModel.isHistoryLoading) {
            Text("Querying repo history...", modifier = Modifier.padding(vertical = 4.dp))
        } else {
            Dropdown(
                modifier = Modifier.fillMaxWidth(),
                menuContent = {
                    if (viewModel.availableVersions.isEmpty()) {
                        selectableItem(selected = true, onClick = {}) { Text(viewModel.selectedVersion.ifBlank { "1.0.0" }) }
                    } else {
                        viewModel.availableVersions.forEach { ver ->
                            selectableItem(selected = (ver == viewModel.selectedVersion), onClick = { viewModel.selectedVersion = ver }) {
                                Text(ver)
                            }
                        }
                    }
                }
            ) {
                Text(viewModel.selectedVersion.ifBlank { "Specify version" })
            }
        }

        if (!viewModel.isPluginMode) {
            val scopes = listOf("implementation", "api", "testImplementation", "compileOnly")
            Text("Configuration Scope:")
            Dropdown(
                modifier = Modifier.fillMaxWidth(),
                menuContent = {
                    scopes.forEach { scope ->
                        selectableItem(selected = (scope == viewModel.selectedScope), onClick = { viewModel.selectedScope = scope }) {
                            Text(scope)
                        }
                    }
                }
            ) {
                Text(viewModel.selectedScope)
            }
        } else {
            Text("✨ Plugin will be registered in root build file as 'apply false' and applied inside target modules.")
        }

        Text("Apply to Target Modules:")
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 100.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            availableModules.forEach { name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = viewModel.checkedModulesMap[name] ?: false,
                        onCheckedChange = { viewModel.checkedModulesMap[name] = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(name)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("Security & Optimizations:")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.isExclusionEnabled,
                onCheckedChange = { viewModel.isExclusionEnabled = it }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Strip redundant/unsafe transitive dependencies")
        }

        if (viewModel.isExclusionEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextField(
                    state = excludeGroupState,
                    placeholder = { Text("Group (e.g., org.json)") },
                    modifier = Modifier.weight(1f)
                )
                TextField(
                    state = excludeArtifactState,
                    placeholder = { Text("Artifact (e.g., json)") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}