package com.bugenzhao.mnga.model

import androidx.compose.foundation.text.input.TextFieldState
import com.bugenzhao.mnga.protos.datamodel.PostAttachment
import com.bugenzhao.mnga.protos.service.AsyncRequest
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Generic compose-and-send state machine behind every posting flow, ported
 * from `Models/GenericPostModel.swift`.
 */
abstract class GenericPostModel(private val scope: CoroutineScope) {

    /** Which page the refreshed list should reload after sending. */
    sealed class PageToReload {
        data object Last : PageToReload()
        data class Exact(val page: Int) : PageToReload()

        companion object {
            val First = Exact(1)
        }
    }

    interface Task {
        val actionTitle: String
        val hashKey: String
        fun buildUploadAttachmentRequest(data: ByteArray): AsyncRequest?
    }

    /** One compose session; identified by its random seed. */
    data class Context(
        val seed: UUID = UUID.randomUUID(),
        val task: Task,
        val to: String? = null,
        val subject: String? = null,
        val content: String? = null,
        val attachments: List<PostAttachment> = emptyList(),
        val anonymous: Boolean? = null,
    )

    private val _showEditor = MutableStateFlow(false)
    val showEditor: StateFlow<Boolean> = _showEditor

    private val _context = MutableStateFlow<Context?>(null)
    val context: StateFlow<Context?> = _context

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending

    private val _sent = MutableStateFlow<Context?>(null)
    val sent: StateFlow<Context?> = _sent

    private val contexts = HashMap<String, Context>()
    private val initialContexts = HashMap<UUID, Context>()

    /** Present the editor after a short delay (let the trigger menu dismiss). */
    fun showAfter(action: Task) {
        scope.launch {
            delay(300)
            show(action)
        }
    }

    fun show(action: Task) {
        val key = action.hashKey
        if (_showEditor.value) return
        _sent.value = null
        _context.value = null
        _showEditor.value = true
        val draft = contexts[key]
        if (draft != null) {
            _context.value = draft
        } else {
            scope.launch { buildContext(action) }
        }
    }

    fun discardCurrentContext() {
        if (!_showEditor.value) return
        reset()
        _showEditor.value = false
    }

    fun send() {
        val ctx = _context.value ?: return
        _isSending.value = true
        scope.launch { doSend(ctx) }
    }

    private fun reset() {
        _context.value?.let {
            contexts.remove(it.task.hashKey)
            initialContexts.remove(it.seed)
        }
        _context.value = null
        _isSending.value = false
    }

    fun onSendSuccess(context: Context) {
        _sent.value = context
        _showEditor.value = false
        scope.launch {
            delay(500)
            reset()
        }
    }

    fun onSendError() {
        _isSending.value = false
    }

    /** Called when the editor is dismissed without sending. */
    fun editorDismissed() {
        val current = _context.value
        if (current != null && _sent.value == null) {
            val hasDraftContent = initialContexts[current.seed]?.let { initial ->
                (current.content != initial.content && !current.content.isNullOrBlank()) ||
                    (current.subject != initial.subject && !current.subject.isNullOrBlank()) ||
                    (current.to != initial.to && !current.to.isNullOrBlank()) ||
                    (current.attachments != initial.attachments && current.attachments.isNotEmpty())
            } ?: false
            if (hasDraftContent) {
                ToastModel.showAuto(ToastModel.Message.Success("Draft Saved"))
            } else {
                // An untouched editor is not a draft. Drop the fetched empty
                // context so opening the editor again starts a fresh session.
                contexts.remove(current.task.hashKey)
                initialContexts.remove(current.seed)
            }
            _context.value = null
        }
        _showEditor.value = false
    }

    protected fun onBuildContextSuccess(task: Task, context: Context) {
        initialContexts.putIfAbsent(context.seed, context)
        contexts[task.hashKey] = context
        _context.value = context
    }

    protected fun onBuildContextError() {
        scope.launch {
            delay(2500)
            _showEditor.value = false
        }
    }

    /** Fetch prerequisites and end in [onBuildContextSuccess]/[onBuildContextError]. */
    protected abstract suspend fun buildContext(task: Task)

    /** Perform the flow's request(s); end in [onSendSuccess]/[onSendError]. */
    protected abstract suspend fun doSend(context: Context)
}

/**
 * Text + selection state for BBCode editing, ported from
 * `Models/ContentEditorModel.swift`.
 *
 * 正文与选区由 Compose 的 [TextFieldState] 承载：贴图、BBCode 工具栏和图片上传
 * 都直接改这个状态，输入框也从它读值。这样两边不会再出现「改了但没进输入框」
 * 的偏差，也不用再手工镜像一份文本与选区。
 *
 * 状态由调用方在组合里创建并传入（[TextFieldState] 属于组合期对象）。
 */
class ContentEditorModel(val state: TextFieldState) {

    enum class Panel { STICKER, NONE }

    val showing = MutableStateFlow(Panel.NONE)
    val image = MutableStateFlow<ByteArray?>(null)
    val showingImagePicker = MutableStateFlow(false)

    /** 当前正文。 */
    val text: String get() = state.text.toString()

    /** 当前选区。 */
    val selection: androidx.compose.ui.text.TextRange get() = state.selection

    fun showSticker() {
        showing.value = Panel.STICKER
    }

    fun showImagePicker() {
        showingImagePicker.value = true
    }

    /** Insert [string] at the selection, replacing it; caret lands after it. */
    fun insert(string: String) {
        state.edit {
            val start = selection.min.coerceIn(0, length)
            val end = selection.max.coerceIn(0, length)
            replace(start, end, string)
            selection = androidx.compose.ui.text.TextRange(
                start + string.length,
                start + string.length,
            )
        }
    }

    /** Wrap the current selection with open/close markers. */
    fun wrapTag(open: String, close: String) {
        state.edit {
            val start = selection.min.coerceIn(0, length)
            val end = selection.max.coerceIn(0, length)
            val inner = asCharSequence().toString().substring(start, end)
            replace(start, end, open + inner + close)
            selection = androidx.compose.ui.text.TextRange(
                start + open.length,
                start + open.length + inner.length,
            )
        }
    }

    fun appendTag(tag: String, attribute: String? = null) {
        val open = if (attribute != null) "[$tag=$attribute]" else "[$tag]"
        wrapTag(open, "[/$tag]")
    }

    fun appendBold() = appendTag("b")
    fun appendDel() = appendTag("del")
    fun appendQuoted() = appendTag("quote")

    fun appendCollapsed(collapsedLabel: String) = appendTag("collapse", collapsedLabel)

    fun appendAt() = wrapTag("[@", "]")

    fun insertSeparator() = insert("\n======\n")

    fun appendHeader() = wrapTag("===", "===")

    fun appendColor(c: String) = appendTag("color", c)

    fun appendSize(s: String) = appendTag("size", s)

    fun appendDice() = appendTag("dice")

    /** Insert the BBCode for a sticker image name. */
    fun insertSticker(name: String) = insert(com.bugenzhao.mnga.util.Stickers.code(name))
}

