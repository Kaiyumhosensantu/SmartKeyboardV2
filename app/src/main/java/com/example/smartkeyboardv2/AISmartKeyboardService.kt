package com.example.smartkeyboardv2

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class AISmartKeyboardService : InputMethodService() {

    private var soundEnabled = true
    private var isBangla = true
    private var layoutModeIndex = 0
    private val layoutModes = listOf("Avro", "Jatiya", "Provat")

    private val neonColors = listOf(
        "#FF2A85", "#FF7A00", "#FFD600", "#00E676", "#00E5FF",
        "#2979FF", "#D500F9", "#FF1744", "#00BFA5", "#FF9100"
    )

    private val banglaRows = listOf(
        listOf("দ", "ন", "স", "ম", "র", "ত", "ক", "প", "ব", "ল"),
        listOf("া", "ি", "ী", "ু", "ূ", "ে", "ৈ", "ো", "ৌ", "ং"),
        listOf("হ", "য", "ট", "ড", "চ", "জ", "গ", "ফ", "শ", "ধ")
    )

    private val englishRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private lateinit var numberRow: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var btnLayoutMode: Button
    private lateinit var btnShiftLang: Button
    private lateinit var btnSoundToggle: Button

    override fun onCreateInputView(): View {
        val rootView = layoutInflater.inflate(R.layout.keyboard_view, null)

        numberRow = rootView.findViewById(R.id.number_row)
        keysContainer = rootView.findViewById(R.id.keys_container)
        btnLayoutMode = rootView.findViewById(R.id.btn_layout_mode)
        btnShiftLang = rootView.findViewById(R.id.btn_shift_lang)
        btnSoundToggle = rootView.findViewById(R.id.btn_sound_toggle)

        setupNumberRow()
        renderKeys()
        setupActionButtons(rootView)

        return rootView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        renderKeys()
    }

    private fun setupNumberRow() {
        numberRow.removeAllViews()
        val digits = listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")
        digits.forEachIndexed { idx, digit ->
            val btn = createNeonKeyButton(digit, neonColors[idx % neonColors.size], 13f)
            numberRow.addView(btn)
        }
    }

    private fun renderKeys() {
        keysContainer.removeAllViews()
        val activeRows = if (isBangla) banglaRows else englishRows

        activeRows.forEachIndexed { rowIdx, rowKeys ->
            val rowLayout = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(44)
                ).apply {
                    bottomMargin = dpToPx(4)
                }
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            rowKeys.forEachIndexed { keyIdx, label ->
                val colorHex = neonColors[(rowIdx * 3 + keyIdx) % neonColors.size]
                val keyBtn = createNeonKeyButton(label, colorHex, 16f)
                rowLayout.addView(keyBtn)
            }

            keysContainer.addView(rowLayout)
        }

        btnShiftLang.text = if (isBangla) "বাং / ENG" else "ENG / বাং"
        btnLayoutMode.text = if (isBangla) layoutModes[layoutModeIndex] else "QWERTY"
    }

    private fun createNeonKeyButton(text: String, neonHex: String, textSizeSp: Float): Button {
        val neonColor = Color.parseColor(neonHex)
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(8).toFloat()
            setColor(Color.parseColor("#111827"))
            setStroke(dpToPx(2), neonColor)
        }

        return Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                marginEnd = dpToPx(3)
            }
            background = drawable
            this.text = text
            setTextColor(Color.WHITE)
            textSize = textSizeSp
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setOnClickListener {
                playKeyFeedback()
                currentInputConnection?.commitText(text, 1)
            }
        }
    }

    private fun setupActionButtons(rootView: View) {
        btnShiftLang.setOnClickListener {
            playKeyFeedback()
            isBangla = !isBangla
            renderKeys()
        }

        btnLayoutMode.setOnClickListener {
            playKeyFeedback()
            if (isBangla) {
                layoutModeIndex = (layoutModeIndex + 1) % layoutModes.size
                renderKeys()
                Toast.makeText(this, "Layout: ${layoutModes[layoutModeIndex]}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "English QWERTY Active", Toast.LENGTH_SHORT).show()
            }
        }

        btnSoundToggle.setOnClickListener {
            soundEnabled = !soundEnabled
            btnSoundToggle.text = if (soundEnabled) "🔊" else "🔇"
            playKeyFeedback()
        }

        rootView.findViewById<Button>(R.id.btn_space).setOnClickListener {
            playKeyFeedback()
            currentInputConnection?.commitText(" ", 1)
        }

        rootView.findViewById<Button>(R.id.btn_backspace).setOnClickListener {
            playKeyFeedback()
            currentInputConnection?.deleteSurroundingText(1, 0)
        }

        rootView.findViewById<Button>(R.id.btn_enter).setOnClickListener {
            playKeyFeedback()
            currentInputConnection?.sendKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER)
            )
            currentInputConnection?.sendKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER)
            )
        }

        rootView.findViewById<Button>(R.id.btn_ai_fix).setOnClickListener {
            playKeyFeedback()
            val selected = currentInputConnection?.getSelectedText(0)?.toString()
            if (!selected.isNullOrBlank()) {
                val cleaned = selected.trim().replace(Regex("\\s+"), " ")
                currentInputConnection?.commitText(cleaned, 1)
                Toast.makeText(this, "AI Fix applied", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Select text to AI Fix", Toast.LENGTH_SHORT).show()
            }
        }

        rootView.findViewById<Button>(R.id.btn_translate).setOnClickListener {
            playKeyFeedback()
            isBangla = !isBangla
            renderKeys()
            Toast.makeText(this, if (isBangla) "Switched to Bangla" else "Switched to English", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playKeyFeedback() {
        if (soundEnabled) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK)
        }
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18)
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
