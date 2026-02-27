package com.idea.plugin.reader.actions

import com.idea.plugin.reader.services.ReaderSettingsService
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent

class ReaderDisableAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        ReaderSettingsService.getInstance().setEnabled(false)
    }
}
