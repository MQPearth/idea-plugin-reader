package com.idea.plugin.reader.services

import com.idea.plugin.reader.ui.ReaderStatusBarWidget
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import java.util.concurrent.CopyOnWriteArrayList

@Service(Service.Level.APP)
class ReaderWidgetUpdater {
    private val widgets = CopyOnWriteArrayList<ReaderStatusBarWidget>()

    fun register(widget: ReaderStatusBarWidget) {
        widgets.addIfAbsent(widget)
    }

    fun unregister(widget: ReaderStatusBarWidget) {
        widgets.remove(widget)
    }

    fun updateAll() {
        widgets.forEach { it.refresh() }
    }

    companion object {
        fun getInstance(): ReaderWidgetUpdater =
            ApplicationManager.getApplication().getService(ReaderWidgetUpdater::class.java)
    }
}
