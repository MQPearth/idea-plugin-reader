package com.idea.plugin.reader.ui

import com.idea.plugin.reader.services.ReaderSettingsService
import com.idea.plugin.reader.services.ReaderWidgetUpdater
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import java.awt.Component

class ReaderStatusBarWidget : StatusBarWidget, StatusBarWidget.TextPresentation {
    private var statusBar: StatusBar? = null

    override fun ID(): String = ID

    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        ReaderWidgetUpdater.getInstance().register(this)
    }

    override fun dispose() {
        ReaderWidgetUpdater.getInstance().unregister(this)
        statusBar = null
    }

    override fun getText(): String = ReaderSettingsService.getInstance().buildText()

    override fun getAlignment(): Float = Component.RIGHT_ALIGNMENT

    override fun getTooltipText(): String = ReaderSettingsService.getInstance().buildTooltip()

    override fun getClickConsumer(): Consumer<MouseEvent>? {
        return Consumer { ReaderSettingsService.getInstance().setEnabled(false) }
    }

    fun refresh() {
        statusBar?.updateWidget(ID)
    }

    companion object {
        const val ID = "IdeaPluginReaderStatusBar"
    }
}
