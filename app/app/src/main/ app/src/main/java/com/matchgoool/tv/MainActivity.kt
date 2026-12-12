package com.starnet.matchalert

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("match_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(40, 30, 40, 30)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun addTitle(text: String) {
            root.addView(TextView(this).apply {
                this.text = text
                setTextColor(Color.parseColor("#4CAF50"))
                textSize = 19f
                setPadding(0, 18, 0, 6)
            })
        }

        fun createSpinner(items: Array<String>, selectedIndex: Int): Spinner {
            return Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items)
                setSelection(selectedIndex.coerceIn(0, items.size - 1))
                setBackgroundColor(Color.parseColor("#2A2A2A"))
                isFocusable = true
            }
        }

        root.addView(TextView(this).apply {
            text = "⚽ إعدادات إشعارات المباريات (StarNet Twin 5000)"
            setTextColor(Color.WHITE)
            textSize = 23f
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 20)
        })

        addTitle("1. لغة نصوص الإشعار:")
        val textLangs = arrayOf("العربية (هدف / بدأت المباراة / تبدأ بعد)", "English (GOAL / KICK-OFF / Starts in)")
        val textLangSpinner = createSpinner(textLangs, prefs.getInt("text_lang", 0))
        root.addView(textLangSpinner)

        addTitle("2. شكل ولغة الأرقام (النتيجة والدقائق):")
        val numLangs = arrayOf("أرقام إنجليزية (0 1 2 3)", "أرقام عربية/هندية (٠ ١ ٢ ٣)")
        val numLangSpinner = createSpinner(numLangs, prefs.getInt("num_lang", 0))
        root.addView(numLangSpinner)

        addTitle("3. أنواع التنبيهات المطلوبة:")
        val preMatchCheck = CheckBox(this).apply {
            text = "تفعيل إشعار التذكير قبل بدء المباراة"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("notify_pre", true)
            isFocusable = true
        }
        root.addView(preMatchCheck)

        addTitle("4. عدد الدقائق قبل بدء المباراة لإظهار التذكير:")
        val preMinutesInput = EditText(this).apply {
            hint = "مثال: 15 أو 30 أو 60"
            setText(prefs.getInt("pre_minutes", 15).toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.parseColor("#2A2A2A"))
            setPadding(20, 16, 20, 16)
            isFocusable = true
        }
        root.addView(preMinutesInput)

        val kickOffCheck = CheckBox(this).apply {
            text = "تفعيل إشعار لحظة بدء المباراة (صافرة البداية)"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("notify_kickoff", true)
            isFocusable = true
        }
        root.addView(kickOffCheck)

        val goalCheck = CheckBox(this).apply {
            text = "تفعيل إشعارات الأهداف لحظة تسجيلها"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("notify_goals", true)
            isFocusable = true
        }
        root.addView(goalCheck)

        addTitle("5. مكان ظهور الإشعار:")
        val positions = arrayOf("أعلى اليمين", "أعلى اليسار", "أعلى المنتصف", "أسفل اليمين", "أسفل اليسار")
        val posSpinner = createSpinner(positions, prefs.getInt("pos", 0))
        root.addView(posSpinner)

        addTitle("6. حجم الإشعار والشعارات:")
        val sizes = arrayOf("صغير", "متوسط", "كبير")
        val sizeSpinner = createSpinner(sizes, prefs.getInt("size", 1))
        root.addView(sizeSpinner)

        addTitle("7. ألوان الإشعار:")
        val themes = arrayOf(
            "أسود رياضي شفاف + نص أبيض",
            "أخضر ملاعب + نص أبيض",
            "أزرق ليلي + نص ذهبي",
            "أبيض ناصع + نص أسود"
        )
        val themeSpinner = createSpinner(themes, prefs.getInt("theme", 0))
        root.addView(themeSpinner)

        addTitle("8. تصميم الإطار:")
        val shapes = arrayOf("بطاقة دائرية الحواف", "مستطيل حاد", "إطار رياضي ملون")
        val shapeSpinner = createSpinner(shapes, prefs.getInt("shape", 0))
        root.addView(shapeSpinner)

        addTitle("9. مدة ظهور الإشعار (بدون صوت):")
        val durations = arrayOf("3 ثوانٍ", "5 ثوانٍ", "8 ثوانٍ", "12 ثانية", "15 ثانية")
        val durSpinner = createSpinner(durations, prefs.getInt("dur_idx", 1))
        root.addView(durSpinner)

        addTitle("10. البطولات والأندية والمنتخبات المفضلة (افصل بفاصلة):")
        val favInput = EditText(this).apply {
            hint = "مثال: Premier League, Champions League, Al Ahly, Real Madrid, Egypt"
            setText(prefs.getString("favorites", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.parseColor("#2A2A2A"))
            setPadding(20, 16, 20, 16)
            isFocusable = true
        }
        root.addView(favInput)

        val onlyFavCheck = CheckBox(this).apply {
            text = "عرض إشعارات المفضلة فقط"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("only_fav", false)
            isFocusable = true
        }
        root.addView(onlyFavCheck)

        addTitle("11. مفتاح API-Football المجاني:")
        val apiKeyInput = EditText(this).apply {
            hint = "الصق مفتاح API هنا"
            setText(prefs.getString("api_key", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.parseColor("#2A2A2A"))
            setPadding(20, 16, 20, 16)
            isFocusable = true
        }
        root.addView(apiKeyInput)

        fun saveSettings() {
            val durValues = intArrayOf(3000, 5000, 8000, 12000, 15000)
            val preMins = preMinutesInput.text.toString().toIntOrNull()?.coerceIn(1, 240) ?: 15
            prefs.edit()
                .putInt("text_lang", textLangSpinner.selectedItemPosition)
                .putInt("num_lang", numLangSpinner.selectedItemPosition)
                .putBoolean("notify_pre", preMatchCheck.isChecked)
                .putInt("pre_minutes", preMins)
                .putBoolean("notify_kickoff", kickOffCheck.isChecked)
                .putBoolean("notify_goals", goalCheck.isChecked)
                .putInt("pos", posSpinner.selectedItemPosition)
                .putInt("size", sizeSpinner.selectedItemPosition)
                .putInt("theme", themeSpinner.selectedItemPosition)
                .putInt("shape", shapeSpinner.selectedItemPosition)
                .putInt("dur_idx", durSpinner.selectedItemPosition)
                .putInt("duration_ms", durValues[durSpinner.selectedItemPosition])
                .putString("favorites", favInput.text.toString().trim())
                .putBoolean("only_fav", onlyFavCheck.isChecked)
                .putString("api_key", apiKeyInput.text.toString().trim())
                .apply()
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 25, 0, 20)
        }

        val testBtn = Button(this).apply {
            text = "👁️ تجربة الإشعار بالشعارات"
            setBackgroundColor(Color.parseColor("#1976D2"))
            setTextColor(Color.WHITE)
            textSize = 18f
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 15, 0)
            }
        }

        val startBtn = Button(this).apply {
            text = "✅ حفظ وتشغيل الخدمة"
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setTextColor(Color.WHITE)
            textSize = 18f
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(15, 0, 0, 0)
            }
        }

        testBtn.setOnClickListener {
            saveSettings()
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                startForegroundService(Intent(this, ScoreOverlayService::class.java).apply {
                    action = "TEST_BANNER"
                })
            }
        }

        startBtn.setOnClickListener {
            saveSettings()
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "يرجى تفعيل إذن الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                startForegroundService(Intent(this, ScoreOverlayService::class.java))
                Toast.makeText(this, "تم تفعيل التنبيهات بنجاح", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        btnRow.addView(testBtn)
        btnRow.addView(startBtn)
        root.addView(btnRow)

        scroll.addView(root)
        setContentView(scroll)
        testBtn.requestFocus()
    }
}
