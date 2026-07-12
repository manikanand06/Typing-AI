package com.cleverclone.keyboard

import android.inputmethodservice.InputMethodService
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView
import android.view.View
import android.view.inputmethod.EditorInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * This is the actual system keyboard. Android loads this as a Service, not an Activity -
 * there is no normal UI lifecycle here. onCreateInputView() builds the keyboard view;
 * onStartInputView() fires every time the keyboard pops up in a text field.
 *
 * Must be registered in AndroidManifest.xml with:
 *   <service android:name=".CleverKeyboardService"
 *            android:permission="android.permission.BIND_INPUT_METHOD">
 *       <intent-filter><action android:name="android.view.InputMethod" /></intent-filter>
 *       <meta-data android:name="android.view.im" android:resource="@xml/method" />
 *   </service>
 */
class CleverKeyboardService : InputMethodService(), KeyboardView.OnKeyboardActionListener {

    private lateinit var keyboardView: KeyboardView
    private val scope = CoroutineScope(Dispatchers.Main)
    private val api = WritingApiClient() // wraps calls to your ASP.NET Core backend

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        keyboardView = root.findViewById(R.id.keyboard_view)
        keyboardView.keyboard = Keyboard(this, R.xml.qwerty)
        keyboardView.setOnKeyboardActionListener(this)

        root.findViewById<View>(R.id.btn_grammar).setOnClickListener { onFixGrammarTapped() }
        root.findViewById<View>(R.id.btn_tone).setOnClickListener { onToneTapped() }
        root.findViewById<View>(R.id.btn_paraphrase).setOnClickListener { onParaphraseTapped() }
        root.findViewById<View>(R.id.btn_translate).setOnClickListener { onTranslateTapped() }

        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // Detect password/sensitive fields and disable AI features - CleverType does this too.
        val isSensitiveField = info?.inputType?.and(0x00000080) != 0 // TYPE_TEXT_VARIATION_PASSWORD bit, simplified
        keyboardView.isEnabled = !isSensitiveField
    }

    // --- KeyboardView.OnKeyboardActionListener: fires on every key tap ---

    override fun onKey(primaryCode: Int, keyCodes: IntArray?) {
        when (primaryCode) {
            Keyboard.KEYCODE_DELETE -> currentInputConnection?.deleteSurroundingText(1, 0)
            10 -> currentInputConnection?.commitText("\n", 1) // ENTER
            else -> currentInputConnection?.commitText(primaryCode.toChar().toString(), 1)
        }
    }

    override fun onPress(primaryCode: Int) {}
    override fun onRelease(primaryCode: Int) {}
    override fun onText(text: CharSequence?) {}
    override fun swipeLeft() {}
    override fun swipeRight() {}
    override fun swipeDown() {}
    override fun swipeUp() {}

    /** Called when the user taps the "Fix Grammar" button in your AI toolbar. */
    private fun onFixGrammarTapped() {
        processAI { api.fixGrammar(it) }
    }

    private fun onToneTapped() {
        processAI { api.rewriteTone(it, "professional") }
    }

    private fun onParaphraseTapped() {
        processAI { api.paraphrase(it) }
    }

    private fun onTranslateTapped() {
        processAI { api.translate(it, "Spanish") }
    }

    private fun processAI(action: suspend (String) -> String) {
        val currentText = currentInputConnection?.getExtractedText(
            android.view.inputmethod.ExtractedTextRequest(), 0
        )?.text?.toString() ?: return

        scope.launch {
            val result = action(currentText)
            currentInputConnection?.let { ic ->
                ic.beginBatchEdit()
                ic.deleteSurroundingText(1000, 1000) // Clear current field (simplified)
                ic.commitText(result, 1)
                ic.endBatchEdit()
            }
        }
    }
}
