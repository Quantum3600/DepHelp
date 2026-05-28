package com.github.quantum3600.dephelp.actions

import com.github.quantum3600.dephelp.ui.DependencyDialog
import com.github.quantum3600.dephelp.utils.appendToLibraryToml
import com.github.quantum3600.dephelp.utils.appendToPluginToml
import com.github.quantum3600.dephelp.utils.findBuildGradleFile
import com.github.quantum3600.dephelp.utils.findOrCreateTomlFile
import com.github.quantum3600.dephelp.utils.injectDependencyIntoGradle
import com.github.quantum3600.dephelp.utils.injectDependencyWithExclusions
import com.github.quantum3600.dephelp.utils.injectPluginToModuleGradle
import com.github.quantum3600.dephelp.utils.injectPluginToRootGradle
import com.github.quantum3600.dephelp.utils.parseCoordinate
import com.github.quantum3600.dephelp.utils.triggerGradleSync
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent

class AddDependencyAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val dialog = DependencyDialog(project)

        if (dialog.showAndGet()) {
            val vm = dialog.viewModel
            val tomlFile = findOrCreateTomlFile(project) ?: return
            val targetModules = vm.checkedModulesMap.filter { it.value }.keys.toList()

            if (vm.isPluginMode) {
                val cleanAlias = vm.rawInput.substringAfterLast(".").replace(".", "-")
                appendToPluginToml(project, tomlFile, vm.rawInput, vm.selectedVersion)
                injectPluginToRootGradle(project, cleanAlias)

                targetModules.forEach { name ->
                    findBuildGradleFile(project, name)?.let { injectPluginToModuleGradle(project, it, cleanAlias) }
                }
            } else {
                val parsed = parseCoordinate(vm.rawInput)
                appendToLibraryToml(project, tomlFile, vm.rawInput, vm.selectedVersion)

                targetModules.forEach { name ->
                    findBuildGradleFile(project, name)?.let { file ->
                        if (vm.isExclusionEnabled && vm.excludeGroup.isNotBlank() && vm.excludeArtifact.isNotBlank()) {
                            injectDependencyWithExclusions(
                                project = project,
                                file = file,
                                alias = parsed.cleanAlias,
                                scope = vm.selectedScope,
                                exGroup = vm.excludeGroup.trim(),
                                exArtifact = vm.excludeArtifact.trim()
                            )
                        } else {
                            injectDependencyIntoGradle(project, file, parsed.cleanAlias, vm.selectedScope)
                        }
                    }
                }
            }
            triggerGradleSync(project)
        }
    }
}