package np.com.patro.offline.keyboard

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import np.com.patro.offline.R
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.databinding.ActivityKeyboardBinding

class KeyboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityKeyboardBinding
    private val np by lazy { AppPreferences(this).isNepaliLanguage }
    private val manager by lazy { getSystemService(InputMethodManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (AppPreferences(this).themeMode == AppThemeMode.LIGHT_PAPER) setTheme(R.style.Theme_Patro_LightPaper)
        super.onCreate(savedInstanceState)
        binding = ActivityKeyboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        with(binding) {
            back.contentDescription = if (np) "फर्कनुहोस्" else "Back"
            back.setOnClickListener { finish() }
            titleText.text = if (np) "नेपाली किबोर्ड" else "Nepali keyboard"
            practice.hint = if (np) "यहाँ लेख्नुहोस्…" else "Try typing here…"
            practice.showSoftInputOnFocus = false
            practice.requestFocus()
            val editor = practice.onCreateInputConnection(EditorInfo())
            val keyboard = KeyboardView(this@KeyboardActivity, { editor }) {
                editor?.commitText("\n", 1)
            }
            keyboardContainer.addView(keyboard)
            KeyboardControls(styleControls, keyboard, np)
            // Keep a usable settings area in landscape and when the user enlarges text.
            if (resources.configuration.screenHeightDp < 700 || resources.configuration.fontScale > 1.3f) {
                root.removeView(previewPanel)
                settingsContent.addView(previewPanel, 0)
            }
            practice.setOnClickListener { keyboard.finishWord() }
            copyText.text = if (np) "कपी" else "Copy"
            copyText.setOnClickListener {
                keyboard.finishWord()
                if (practice.text.isNotBlank()) {
                    getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("MitiSutra", practice.text.toString()))
                    Toast.makeText(this@KeyboardActivity, if (np) "कपी भयो" else "Copied", Toast.LENGTH_SHORT).show()
                }
            }
            instructions.text = if (np) "अरू एपमा पनि चलाउन MitiSutra नेपाली सक्षम गरेर छान्नुहोस्।"
                else "To type in other apps, enable and select MitiSutra नेपाली."
            helpText.text = if (np) {
                "अ आ थिचेर स्वर अक्षर लेख्नुहोस्। क + ि = कि, क + ् + र = क्र। Roman मा namaste लेख्दा नमस्ते बन्छ। भाषा बदल्न स्पेसमा दायाँ वा बायाँ स्वाइप गर्नुहोस्। ग्लोब थिचेर पहिलेकै किबोर्ड छान्न सक्नुहुन्छ।\n\nइमोजी थिचिराखेर ★ मा राख्न वा हटाउन मिल्छ। 🇳🇵 मा नेपाली सन्देश छन्।\n\nकिबोर्डले टाइप गरेको कुरा रेकर्ड गर्दैन वा सर्भरमा पठाउँदैन।"
            } else {
                "Tap अ आ for vowels. क + ि = कि and क + ् + र = क्र. In Roman mode, type namaste for नमस्ते. Swipe the space bar to change languages. Use the globe to switch back.\n\nHold an emoji to add or remove a favorite. Tap 🇳🇵 for Nepali greetings.\n\nThe keyboard does not log or transmit your typing."
            }
            enable.setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
            selectKeyboard.text = if (np) "२. किबोर्ड छान्नुहोस्" else "2. Choose keyboard"
            selectKeyboard.setOnClickListener { manager.showInputMethodPicker() }
        }
    }

    override fun onResume() {
        super.onResume()
        val enabled = manager.enabledInputMethodList.any { it.packageName == packageName }
        binding.enable.text = when {
            enabled && np -> "✓ सक्षम छ • सेटिङ"
            enabled -> "✓ Enabled • Settings"
            np -> "१. किबोर्ड सक्षम गर्नुहोस्"
            else -> "1. Enable keyboard"
        }
        binding.selectKeyboard.isEnabled = enabled
    }
}
