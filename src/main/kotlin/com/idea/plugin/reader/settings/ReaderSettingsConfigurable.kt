package com.idea.plugin.reader.settings

import com.idea.plugin.reader.services.ReaderSettingsService
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import javax.swing.*
import javax.swing.SpinnerNumberModel

class ReaderSettingsConfigurable : SearchableConfigurable {
    private var component: JPanel? = null
    private var pathField: TextFieldWithBrowseButton? = null
    private var enabledCheckBox: JBCheckBox? = null
    private var maxCharsSpinner: JSpinner? = null   // 改这里

    override fun getId(): String = "com.idea.plugin.reader.settings"

    override fun getDisplayName(): String = "Text Reader"

    override fun createComponent(): JComponent {
        val path = TextFieldWithBrowseButton(JBTextField())
        val descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor()
        descriptor.withFileFilter { it.extension.equals("txt", ignoreCase = true) }
        descriptor.title = "Select Text File"
        path.addBrowseFolderListener(
            "Select Text File",
            "Choose a .txt file to display in the status bar.",
            null,
            descriptor
        )

        val enabled = JBCheckBox("Enable status bar text")

        // ✅ 用 JSpinner 替代 JBIntSpinner
        val maxChars = JSpinner(
            SpinnerNumberModel(120, 1, 10000, 1)
        )

        val reloadButton = JButton("Reload file")
        reloadButton.addActionListener {
            val service = ReaderSettingsService.getInstance()
            val newPath = path.text.trim()
            val newMax = (maxChars.value as Int)
            val oldPath = service.state.filePath
            val oldMax = service.state.maxChars

            if (newPath != oldPath) {
                service.setFilePath(newPath)
            }
            if (newMax != oldMax) {
                service.setMaxChars(newMax)
            }
            if (newPath == oldPath && newMax == oldMax) {
                service.reloadFile()
            }
        }

        component = FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("Text file path:"), path, 1, false)
            .addComponent(enabled, 1)
            .addLabeledComponent(JBLabel("Max chars per page:"), maxChars, 1, false)
            .addComponent(reloadButton, 1)
            .addComponentFillVertically(JPanel(), 0)
            .panel

        pathField = path
        enabledCheckBox = enabled
        maxCharsSpinner = maxChars
        reset()
        return component as JPanel
    }

    override fun isModified(): Boolean {
        val service = ReaderSettingsService.getInstance()
        val currentPath = pathField?.text?.trim().orEmpty()
        val currentEnabled = enabledCheckBox?.isSelected ?: true
        val currentMax = (maxCharsSpinner?.value as Int)

        return currentPath != service.state.filePath ||
                currentEnabled != service.state.enabled ||
                currentMax != service.state.maxChars
    }

    override fun apply() {
        val service = ReaderSettingsService.getInstance()
        val newEnabled = enabledCheckBox?.isSelected ?: true
        val newPath = pathField?.text?.trim().orEmpty()
        val newMax = (maxCharsSpinner?.value as Int)

        service.setEnabled(newEnabled)

        if (newPath != service.state.filePath) {
            service.setFilePath(newPath)
        }
        if (newMax != service.state.maxChars) {
            service.setMaxChars(newMax)
        }
    }

    override fun reset() {
        val service = ReaderSettingsService.getInstance()
        pathField?.text = service.state.filePath
        enabledCheckBox?.isSelected = service.state.enabled
        maxCharsSpinner?.value = service.state.maxChars
    }

    override fun disposeUIResources() {
        component = null
        pathField = null
        enabledCheckBox = null
        maxCharsSpinner = null
    }
}