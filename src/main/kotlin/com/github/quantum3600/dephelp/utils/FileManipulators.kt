package com.github.quantum3600.dephelp.utils

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.externalSystem.importing.ImportSpecBuilder
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import org.jetbrains.plugins.gradle.util.GradleConstants
import java.nio.file.Paths

data class ParsedDependency(val group: String, val artifact: String, val cleanAlias: String)

fun parseCoordinate(coordinate: String): ParsedDependency {
    val parts = coordinate.split(":")
    val group = parts.getOrNull(0) ?: ""
    val artifact = parts.getOrNull(1) ?: ""
    val cleanAlias = artifact.ifBlank { group.substringAfterLast(".") }.replace(".", "-").replace("_", "-")
    return ParsedDependency(group, artifact, cleanAlias)
}

fun findOrCreateTomlFile(project: Project): VirtualFile? {
    val basePath = project.basePath ?: return null
    val tomlPath = Paths.get(basePath, "gradle", "libs.version.toml")
    val fileManager = VirtualFileManager.getInstance()
    var file = fileManager.findFileByNioPath(tomlPath)

    if (file == null) {
        val root = fileManager.findFileByNioPath(Paths.get(basePath)) ?: return null
        file = WriteAction.compute<VirtualFile, Throwable> {
            val gradleFolder = root.findChild("gradle") ?: root.createChildDirectory(null, "gradle")
            gradleFolder.createChildData(null, "libs.version.toml")
        }
    }
    return file
}

fun findBuildGradleFile(project: Project, moduleName: String): VirtualFile? {
    val module = ModuleManager.getInstance(project).modules.find { it.name == moduleName } ?: return null
    val modulePath = module.moduleNioFile.parent ?: return null
    val gradleKtsPath = Paths.get(modulePath.toString(), "build.gradle.kts")
    return VirtualFileManager.getInstance().findFileByNioPath(gradleKtsPath)
}

fun appendToLibraryToml(project: Project, tomlFile: VirtualFile, coordinate: String, version: String) {
    val parsed = parseCoordinate(coordinate)
    var content = VfsUtilCore.loadText(tomlFile)

    val versionLine = "${parsed.cleanAlias} = \"$version\""
    val libraryLine = "${parsed.cleanAlias} = { group = \"${parsed.group}\", name = \"${parsed.artifact}\", version.ref = \"${parsed.cleanAlias}\" }"

    if (!content.contains("[versions]")) content += "\n[versions]\n"
    content = content.replace("[versions]", "[versions]\n$versionLine")
    if (!content.contains("[libraries]")) content += "\n[libraries]\n"
    content = content.replace("[libraries]", "[libraries]\n$libraryLine")

    writeText(project, tomlFile, content)
}

fun appendToPluginToml(project: Project, tomlFile: VirtualFile, pluginId: String, version: String) {
    var content = VfsUtilCore.loadText(tomlFile)
    val cleanAlias = pluginId.substringAfterLast(".").replace(".", "-")

    val versionLine = "$cleanAlias = \"$version\""
    val pluginLine = "$cleanAlias = { id = \"$pluginId\", version.ref = \"$cleanAlias\" }"

    if (!content.contains("[versions]")) content += "\n[versions]\n"
    content = content.replace("[versions]", "[versions]\n$versionLine")
    if (!content.contains("[plugins]")) content += "\n[plugins]\n"
    content = content.replace("[plugins]", "[plugins]\n$pluginLine")

    writeText(project, tomlFile, content)
}

fun injectDependencyIntoGradle(project: Project, file: VirtualFile, alias: String, scope: String) {
    val content = VfsUtilCore.loadText(file)
    val gradleRef = "libs." + alias.replace("-", ".")
    val line = "    $scope($gradleRef)"

    val idx = content.indexOf("dependencies {")
    val updated = if (idx == -1) "$content\n\ndependencies {\n$line\n}\n"
    else StringBuilder(content).insert(content.indexOf("{", idx) + 1, "\n$line").toString()
    writeText(project, file, updated)
}

fun injectDependencyWithExclusions(project: Project, file: VirtualFile, alias: String, scope: String, exGroup: String, exArtifact: String) {
    val content = VfsUtilCore.loadText(file)
    val gradleRef = "libs." + alias.replace("-", ".")
    val line = """
        $scope($gradleRef) {
            exclude(group = "$exGroup", module = "$exArtifact")
        }
    """.trimIndent().lines().joinToString("\n") { "    $it" }

    val idx = content.indexOf("dependencies {")
    val updated = if (idx == -1) "$content\n\ndependencies {\n$line\n}\n"
    else StringBuilder(content).insert(content.indexOf("{", idx) + 1, "\n$line").toString()
    writeText(project, file, updated)
}

fun injectPluginToRootGradle(project: Project, alias: String) {
    val basePath = project.basePath ?: return
    val file = VirtualFileManager.getInstance().findFileByNioPath(Paths.get(basePath, "build.gradle.kts")) ?: return
    val content = VfsUtilCore.loadText(file)
    val line = "    alias(libs.plugins.${alias.replace("-", ".")}) apply false"

    val idx = content.indexOf("plugins {")
    val updated = if (idx == -1) "plugins {\n$line\n}\n\n$content"
    else StringBuilder(content).insert(content.indexOf("{", idx) + 1, "\n$line").toString()
    writeText(project, file, updated)
}

fun injectPluginToModuleGradle(project: Project, file: VirtualFile, alias: String) {
    val content = VfsUtilCore.loadText(file)
    val line = "    alias(libs.plugins.${alias.replace("-", ".")})"

    val idx = content.indexOf("plugins {")
    val updated = if (idx == -1) "plugins {\n$line\n}\n\n$content"
    else StringBuilder(content).insert(content.indexOf("{", idx) + 1, "\n$line").toString()
    writeText(project, file, updated)
}

private fun writeText(project: Project, file: VirtualFile, text: String) {
    WriteCommandAction.runWriteCommandAction(project, "DepHelp Update System", null, Runnable {
        file.setBinaryContent(text.toByteArray(Charsets.UTF_8))
    })
}

fun triggerGradleSync(project: Project) {
    ExternalSystemUtil.refreshProjects(ImportSpecBuilder(project, GradleConstants.SYSTEM_ID))
}