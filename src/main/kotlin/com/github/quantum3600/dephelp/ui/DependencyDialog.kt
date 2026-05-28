package com.github.quantum3600.dephelp.ui

import androidx.compose.ui.awt.ComposePanel
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.jetbrains.jewel.bridge.theme.SwingBridgeTheme
import org.jetbrains.jewel.foundation.ExperimentalJewelApi
import javax.swing.JComponent

class DependencyDialog(private val project: Project) : DialogWrapper(project, true) {

    private val dialogScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val viewModel = DependencyPluginViewModel(dialogScope)

    init {
        title = "DepHelp — Package Manager Ecosystem"
        init()
    }

    @OptIn(ExperimentalJewelApi::class)
    override fun createCenterPanel(): JComponent {
        val modulesList = ModuleManager.getInstance(project).modules
            .map { it.name }
            .filter { !it.contains("kotlin_bundle") }
            .sorted()

        return ComposePanel().apply {
            setContent {
                SwingBridgeTheme {
                    DependencyDialogContent(availableModules = modulesList, viewModel = viewModel)
                }
            }
        }
    }

    override fun dispose() {
        super.dispose()
        dialogScope.cancel()
    }
}