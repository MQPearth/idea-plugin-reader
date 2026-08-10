package com.idea.plugin.reader.services

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.diagnostic.Logger
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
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
    private var pages: List<String> = emptyList()
    private var lastError: String? = null
    private var loaded: Boolean = false

    private val logger = Logger.getInstance(ReaderSettingsService::class.java)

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
        pages = emptyList()
        loaded = true
        val pathText = myState.filePath.trim()
        if (pathText.isBlank()) return

        try {
            val path = Path.of(pathText)
            if (!path.exists() || !path.isRegularFile()) {
                lastError = "Reader: file not found"
                return
            }

            pages = readPages(path, effectiveMaxChars())
            if (pages.isEmpty()) {
                myState.index = 0
            } else {
                myState.index = myState.index.coerceIn(0, pages.size - 1)
            }
        } catch (e: Exception) {
            logger.warn("Unable to read text file '$pathText'", e)
            lastError = "Reader: failed to read file"
        }
    }

    /**
     * Reads with a strict decoder so malformed input can trigger a charset
     * fallback instead of being silently replaced by replacement characters.
     */
    private fun readPages(path: Path, maxChars: Int): List<String> {
        val pages = ArrayList<String>()
        var lastCodingException: CharacterCodingException? = null

        for (charset in candidateCharsets(path)) {
            pages.clear()
            try {
                val decoder = charset.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                Files.newInputStream(path).use { input ->
                    InputStreamReader(input, decoder).buffered().useLines { sequence ->
                        sequence.forEach { raw ->
                            appendPages(pages, raw.removePrefix("\uFEFF"), maxChars)
                        }
                    }
                }
                return pages.toList()
            } catch (e: CharacterCodingException) {
                lastCodingException = e
            }
        }

        throw lastCodingException ?: IllegalStateException("No supported charset could read $path")
    }

    private fun candidateCharsets(path: Path): List<Charset> {
        val bom = Files.newInputStream(path).use { input ->
            val bytes = ByteArray(3)
            val count = input.read(bytes)
            bytes.copyOf(count.coerceAtLeast(0))
        }
        val bomCharset = when {
            bom.size >= 3 && bom[0] == 0xEF.toByte() && bom[1] == 0xBB.toByte() && bom[2] == 0xBF.toByte() -> StandardCharsets.UTF_8
            bom.size >= 2 && bom[0] == 0xFF.toByte() && bom[1] == 0xFE.toByte() -> StandardCharsets.UTF_16LE
            bom.size >= 2 && bom[0] == 0xFE.toByte() && bom[1] == 0xFF.toByte() -> StandardCharsets.UTF_16BE
            else -> null
        }
        val common = listOf(StandardCharsets.UTF_8, Charset.forName("GB18030"), Charset.defaultCharset())
        return (listOfNotNull(bomCharset) + common.filter { it != bomCharset }).distinct()
    }

    private fun appendPages(pages: MutableList<String>, raw: String, maxChars: Int) {
        val line = raw.trimEnd()
        if (line.isEmpty()) {
            pages.add("")
            return
        }
        val limit = maxChars.coerceAtLeast(1)
        var start = 0
        while (start < line.length) {
            val end = (start + limit).coerceAtMost(line.length)
            pages.add(line.substring(start, end))
            start = end
        }
    }

    private fun effectiveMaxChars(): Int = myState.maxChars.coerceAtLeast(1)


    companion object {
        fun getInstance(): ReaderSettingsService =
            ApplicationManager.getApplication().getService(ReaderSettingsService::class.java)
    }

}
