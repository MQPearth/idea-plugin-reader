package com.idea.plugin.reader.services

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile

@Service(Service.Level.APP)
@State(name = "IdeaPluginReaderState", storages = [Storage("idea-plugin-reader.xml")])
class ReaderSettingsService : PersistentStateComponent<ReaderSettingsService.State> {

    data class State(
        var enabled: Boolean = true,
        var filePath: String = "",
        var index: Int = 0,
        var maxChars: Int = 120
    )

    private var myState = State()
    private var lines: List<String> = emptyList()
    private var pages: List<String> = emptyList()
    private var lastError: String? = null
    private var loaded: Boolean = false

    override fun getState(): State = myState

    override fun loadState(state: State) {
        this.myState = state
        loadFileLines()
    }

    fun setEnabled(enabled: Boolean) {
        myState.enabled = enabled
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun setFilePath(path: String) {
        myState.filePath = path.trim()
        myState.index = 0
        loadFileLines()
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun setMaxChars(maxChars: Int) {
        myState.maxChars = maxChars.coerceAtLeast(1)
        myState.index = 0
        loadFileLines()
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun reloadFile() {
        myState.index = 0
        loaded = false
        loadFileLines()
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun pageUp() {
        if (!myState.enabled) return
        ensureLoaded()
        if (pages.isEmpty()) return
        myState.index = (myState.index - 1).coerceAtLeast(0)
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun pageDown() {
        if (!myState.enabled) return
        ensureLoaded()
        if (pages.isEmpty()) return
        myState.index = (myState.index + 1).coerceAtMost(pages.size - 1)
        ReaderWidgetUpdater.getInstance().updateAll()
    }

    fun buildText(): String {
        if (!myState.enabled) return ""

        val path = myState.filePath.trim()
        if (path.isBlank()) {
            return "Reader: set txt path"
        }

        ensureLoaded()

        lastError?.let { return it }

        if (pages.isEmpty()) {
            return "Reader: file empty"
        }

        val safeIndex = myState.index.coerceIn(0, pages.size - 1)
        val rawPage = pages[safeIndex]
        val prefix = "${safeIndex + 1}/${pages.size} "
        val line = rawPage
        return prefix + line
    }

    fun buildTooltip(): String {
        if (!myState.enabled) return "Reader disabled"
        val path = myState.filePath.trim()
        if (path.isBlank()) return "Reader: set txt path"
        lastError?.let { return it }
        ensureLoaded()
        if (pages.isEmpty()) return "Reader: file empty"
        val safeIndex = myState.index.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val prefix = "${safeIndex + 1}/${pages.size} "
        val line = pages[safeIndex]
        return "Path: $path\n$prefix$line"
    }

    private fun ensureLoaded() {
        if (loaded) return
        loadFileLines()
    }

    private fun loadFileLines() {
        lastError = null
        lines = emptyList()
        pages = emptyList()
        loaded = true
        val pathText = myState.filePath.trim()
        if (pathText.isBlank()) return

        val path = Path.of(pathText)
        if (!path.exists() || !path.isRegularFile()) {
            lastError = "Reader: file not found"
            return
        }

        try {
            lines = Files.readAllLines(path)
            pages = buildPages(lines, effectiveMaxChars())
            if (pages.isEmpty()) {
                myState.index = 0
            } else {
                myState.index = myState.index.coerceIn(0, pages.size - 1)
            }
        } catch (e: Exception) {
            lastError = "Reader: failed to read file"
        }
    }

    private fun buildPages(lines: List<String>, maxChars: Int): List<String> {
        if (lines.isEmpty()) return emptyList()
        val pages = ArrayList<String>()
        val limit = maxChars.coerceAtLeast(1)
        for (raw in lines) {
            val line = raw.trimEnd()
            if (line.isEmpty()) {
                pages.add("")
                continue
            }
            if (line.length <= limit) {
                pages.add(line)
                continue
            }
            var start = 0
            while (start < line.length) {
                val end = (start + limit).coerceAtMost(line.length)
                pages.add(line.substring(start, end))
                start = end
            }
        }
        return pages
    }

    private fun effectiveMaxChars(): Int = myState.maxChars.coerceAtLeast(1)


    companion object {
        fun getInstance(): ReaderSettingsService =
            ApplicationManager.getApplication().getService(ReaderSettingsService::class.java)
    }

}

