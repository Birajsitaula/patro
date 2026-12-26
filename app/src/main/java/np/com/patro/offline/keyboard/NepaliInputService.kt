package np.com.patro.offline.keyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo

class NepaliInputService : InputMethodService() {
    private var keyboard: KeyboardView? = null

    override fun onEvaluateFullscreenMode() = false

    override fun onCreateInputView(): View =
        KeyboardView(this, { currentInputConnection }) {
            if (!sendDefaultEditorAction(true)) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }.also { keyboard = it }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboard?.start(info.inputType)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (newSelStart != newSelEnd || newSelEnd != candidatesEnd) keyboard?.finishWord()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboard?.clearWord()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        keyboard?.clearWord()
        super.onFinishInput()
    }
}
