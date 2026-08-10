# Idea Plugin Reader

这是一个 IntelliJ IDEA 插件，用于在状态栏右下角显示来自 `.txt` 文件的文本内容，并提供分页控制功能。


## Demo

![demo](doc/demo.gif)

## 功能需求（根据用户要求）

1. 在右下角状态栏显示文本内容。
2. 在 Settings 中允许设置文本文件路径（`.txt` 文件）。
3. 支持快捷键进行向上 / 向下翻页。
4. 提供一键隐藏状态栏文本的方式，并可在 Settings 中重新启用。
5. 在 Settings 中提供“重新加载”按钮，当 `.txt` 文件内容发生变化但路径未变时可手动刷新。
6. 重新加载文件时，页码会重置为第一页。
7. 允许在 Settings 中配置每页最大字符数。
8. 如果某一行超过最大字符数，应自动拆分为多页（例如：100 个字符，最大 50，则拆为 2 页）。



## 用户控制方式

### Settings（设置）

`Text Reader` 设置页面包含：

- 启用 / 禁用状态栏文本
- 选择 `.txt` 文件路径
- 设置 `每页最大字符数`
- `Reload file`（重新加载文件）按钮



### 快捷键（默认）

- 上一页：`Alt + Shift + PageUp`
- 下一页：`Alt + Shift + PageDown`
- 隐藏：`Alt + Shift + End`



### 一键隐藏

- 点击状态栏中的文本即可禁用
- 可在 Settings 中重新启用

### 构建

- gradle buildPlugin



## 行为说明

- 分页基于“生成后的页面”，而不仅仅是按行分页，分页逻辑会依据设置的最大字符数自动拆分文本。
- 重新加载文件或修改相关设置后，会重新读取文件内容，并自动重置为第一页。



This README and the plugin were written by Codex.
