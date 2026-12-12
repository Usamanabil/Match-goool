package com.matchgoool.tv

import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Match Goool - إشعارات المباريات"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "مصمم خصيصاً لـ StarNet Twin 5000 AI (Android 14)"
            textSize = 16f
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 12, 0, 48)
            gravity = Gravity.CENTER
        }val permBtn = Button(this).apply {
            text = "1. تفعيل إذن الظهور فوق القنوات"
            isFocusable = true
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "الإذن مفعل وجاهز!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val testAlertBtn = Button(this).apply {
            text = "2. تجربة ظهور إشعار هدف فوق الشاشة"
            isFocusable = true
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    showSampleOverlay()
                } else {
                    Toast.makeText(this@MainActivity, "يرجى تفعيل الإذن أولاً من الزر السابق", Toast.LENGTH_SHORT).show()
                }
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(permBtn)
        layout.addView(testAlertBtn)
        setContentView(layout)
    }

    private fun showSampleOverlay() {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E61E293B"))
                cornerRadius = 24f
                setStroke(3, Color.parseColor("#22C55E"))
            }
        }val league = TextView(this).apply {
            text = "🏆 دوري أبطال أوروبا"
            textSize = 14f
            setTextColor(Color.parseColor("#FACC15"))
            gravity = Gravity.CENTER
        }

        val score = TextView(this).apply {
            text = "🎉 هدف!  ريال مدريد  2 - 1  بايرن ميونخ"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
            gravity = Gravity.CENTER
        }

        val time = TextView(this).apply {
            text = "الدقيقة 67' • اضغط زر الإغلاق أو سيختفي تلقائياً"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
        }

        card.addView(league)
        card.addView(score)
        card.addView(time)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 40
            y = 40
        }

        windowManager.addView(card, params)
        Handler(Looper.getMainLooper()).postDelayed({
            try { windowManager.removeView(card) } catch (_: Exception) {}
        }, 6000)
    }
}
