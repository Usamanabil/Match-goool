package com.starnet.matchalert

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class ScoreOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: LinearLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val lastScores = mutableMapOf<Int, String>()
    private val notifiedPreMatch = mutableSetOf<Int>()
    private val notifiedKickOff = mutableSetOf<Int>()
    private var isLoopRunning = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "TEST_BANNER") {
            val prefs = getSharedPreferences("match_prefs", Context.MODE_PRIVATE)
            val isEnglish = prefs.getInt("text_lang", 0) == 1
            val league = if (isEnglish) "🏆 UEFA Champions League" else "🏆 دوري أبطال أوروبا"
            val home = if (isEnglish) "Real Madrid" else "ريال مدريد"
            val away = if (isEnglish) "Bayern Munich" else "بايرن ميونخ"
            val status = if (isEnglish) "⚽ GOAL! • 67'" else "⚽ هدف! • الدقيقة 67'"

            val baseMedia = "https://" + "media.api-sports.io/football/teams/"
            loadLogosAndShow(league, home, away, "2 - 1", status, "${baseMedia}541.png", "${baseMedia}157.png")
        }
        if (!isLoopRunning) {
            isLoopRunning = true
            startPolling()
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "silent_match_channel"
        val channel = NotificationChannel(channelId, "خدمة نتائج المباريات", NotificationManager.IMPORTANCE_LOW).apply {
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("متابع المباريات يعمل في الخلفية")
            .setContentText("رصد تنبيهات ما قبل المباراة والبداية والأهداف")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setSilent(true)
            .build()

        startForeground(101, notification)
    }

    private fun startPolling() {
        val runnable = object : Runnable {
            override fun run() {
                checkTodayMatches()
                handler.postDelayed(this, 45_000)
            }
        }
        handler.postDelayed(runnable, 3_000)
    }

    private fun checkTodayMatches() {
        val prefs = getSharedPreferences("match_prefs", Context.MODE_PRIVATE)
        val apiKey = prefs.getString("api_key", "") ?: ""
        if (apiKey.isBlank()) return

        val isEnglish = prefs.getInt("text_lang", 0) == 1
        val notifyPre = prefs.getBoolean("notify_pre", true)
        val preMinutes = prefs.getInt("pre_minutes", 15)
        val notifyKickOff = prefs.getBoolean("notify_kickoff", true)
        val notifyGoals = prefs.getBoolean("notify_goals", true)
        val onlyFav = prefs.getBoolean("only_fav", false)
        val favList = (prefs.getString("favorites", "") ?: "").split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        executor.execute {
            try {
                val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val apiEndpoint = "https://" + "v3.football.api-sports.io/fixtures?date=$todayDate"
                val conn = (URL(apiEndpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("x-apisports-key", apiKey)
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }

                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().readText()
                    val responseArray = JSONObject(body).getJSONArray("response")
                    val nowSec = System.currentTimeMillis() / 1000L

                    for (i in 0 until responseArray.length()) {
                        val item = responseArray.getJSONObject(i)
                        val fixture = item.getJSONObject("fixture")
                        val leagueObj = item.getJSONObject("league")
                        val teams = item.getJSONObject("teams")
                        val goals = item.getJSONObject("goals")

                        val matchId = fixture.getInt("id")
                        val timestamp = fixture.optLong("timestamp", 0L)
                        val statusObj = fixture.getJSONObject("status")
                        val statusShort = statusObj.optString("short", "")
                        val elapsed = statusObj.optInt("elapsed", 0)

                        val leagueName = leagueObj.getString("name")
                        val homeObj = teams.getJSONObject("home")
                        val awayObj = teams.getJSONObject("away")
                        val homeName = homeObj.getString("name")
                        val awayName = awayObj.getString("name")
                        val homeLogo = homeObj.optString("logo", "")
                        val awayLogo = awayObj.optString("logo", "")

                        if (onlyFav && favList.isNotEmpty()) {
                            val combined = "$leagueName $homeName $awayName".lowercase()
                            if (favList.none { combined.contains(it) }) continue
                        }

                        if (notifyPre && statusShort == "NS" && timestamp > nowSec) {
                            val diffMin = ((timestamp - nowSec) / 60).toInt()
                            if (diffMin in 1..preMinutes && !notifiedPreMatch.contains(matchId)) {
                                notifiedPreMatch.add(matchId)
                                val statusMsg = if (isEnglish) "⏰ Starts in $diffMin min" else "⏰ تبدأ المباراة بعد $diffMin دقيقة"
                                loadLogosAndShow("🏆 $leagueName", homeName, awayName, "VS", statusMsg, homeLogo, awayLogo)
                            }
                        }

                        if (notifyKickOff && statusShort in setOf("1H", "LIVE") && elapsed <= 3 && !notifiedKickOff.contains(matchId)) {
                            notifiedKickOff.add(matchId)
                            lastScores[matchId] = "0-0"
                            val statusMsg = if (isEnglish) "📣 Kick-Off! Match Started" else "📣 بدأت المباراة الآن!"
                            loadLogosAndShow("🏆 $leagueName", homeName, awayName, "0 - 0", statusMsg, homeLogo, awayLogo)
                        }

                        if (notifyGoals && statusShort in setOf("1H", "2H", "ET", "P", "LIVE")) {
                            val homeGoals = goals.optInt("home", 0)
                            val awayGoals = goals.optInt("away", 0)
                            val currentScore = "$homeGoals-$awayGoals"
                            val prevScore = lastScores[matchId]

                            if (prevScore == null) {
                                lastScores[matchId] = currentScore
                            } else if (prevScore != currentScore) {
                                lastScores[matchId] = currentScore
                                val statusMsg = if (isEnglish) "⚽ GOAL! • $elapsed'" else "⚽ هدف! • الدقيقة $elapsed'"
                                loadLogosAndShow("🏆 $leagueName", homeName, awayName, "$homeGoals - $awayGoals", statusMsg, homeLogo, awayLogo)
                            }
                        }
                    }
                }
                conn.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        if (urlStr.isBlank()) return null
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            val bmp = BitmapFactory.decodeStream(conn.inputStream)
            conn.disconnect()
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun formatNumbers(input: String, useArabicIndic: Boolean): String {
        if (!useArabicIndic) return input
        val arabicIndic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return input.map { if (it in '0'..'9') arabicIndic[it - '0'] else it }.joinToString("")
    }

    private fun loadLogosAndShow(league: String, homeName: String, awayName: String, centerScore: String, statusText: String, homeLogoUrl: String, awayLogoUrl: String) {
        executor.execute {
            val homeBmp = downloadBitmap(homeLogoUrl)
            val awayBmp = downloadBitmap(awayLogoUrl)
            handler.post {
                showMatchOverlay(league, homeName, awayName, centerScore, statusText, homeBmp, awayBmp)
            }
        }
    }

    private fun showMatchOverlay(league: String, homeName: String, awayName: String, centerScore: String, statusText: String, homeLogo: Bitmap?, awayLogo: Bitmap?) {
        removeOverlay()

        val prefs = getSharedPreferences("match_prefs", Context.MODE_PRIVATE)
        val useArabicIndic = prefs.getInt("num_lang", 0) == 1  val posIdx = prefs.getInt("pos", 0)
        val sizeIdx = prefs.getInt("size", 1)
        val themeIdx = prefs.getInt("theme", 0)
        val shapeIdx = prefs.getInt("shape", 0)
        val durationMs = prefs.getInt("duration_ms", 5000).toLong()

        val formattedScore = formatNumbers(centerScore, useArabicIndic)
        val formattedStatus = formatNumbers(statusText, useArabicIndic)

        val (bgColor, textColor, accentColor) = when (themeIdx) {
            1 -> Triple(Color.parseColor("#E61B5E20"), Color.WHITE, Color.parseColor("#A5D6A7"))
            2 -> Triple(Color.parseColor("#E60D47A1"), Color.parseColor("#FFD54F"), Color.WHITE)
            3 -> Triple(Color.parseColor("#F2FFFFFF"), Color.BLACK, Color.parseColor("#2E7D32"))
            else -> Triple(Color.parseColor("#E6141414"), Color.WHITE, Color.parseColor("#4CAF50"))
        }

        val (leagueSize, teamSize, scoreSize, metaSize, logoPx, padH, padV) = when (sizeIdx) {
            0 -> arrayOf(12f, 14f, 17f, 12f, 42, 20, 12)
            2 -> arrayOf(17f, 20f, 25f, 16f, 72, 38, 22)
            else -> arrayOf(14f, 17f, 21f, 14f, 56, 28, 16)
        }

        val bgDrawable = GradientDrawable().apply {
            setColor(bgColor)
            when (shapeIdx) {
                0 -> cornerRadius = 28f
                1 -> cornerRadius = 0f
                2 -> { cornerRadius = 14f; setStroke(5, accentColor) }
            }
        }

        overlayView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bgDrawable
            setPadding(padH as Int, padV as Int, padH, padV)
            gravity = Gravity.CENTER

            addView(TextView(context).apply {
                text = league
                textSize = leagueSize as Float
                setTextColor(accentColor)
                gravity = Gravity.CENTER
            })

            val matchRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 10, 0, 10)
            }

            fun buildTeamBox(name: String, logo: Bitmap?): LinearLayout {
                return LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    if (logo != null) {
                        addView(ImageView(context).apply {
                            setImageBitmap(logo)
                            layoutParams = LinearLayout.LayoutParams(logoPx as Int, logoPx).apply { bottomMargin = 4 }
                        })
                    }
                    addView(TextView(context).apply {
                        text = name
                        textSize = teamSize as Float
                        setTextColor(textColor)
                        setTypeface(null, Typeface.BOLD)
                        gravity = Gravity.CENTER
                    })
                }
            }

            matchRow.addView(buildTeamBox(homeName, homeLogo))
            matchRow.addView(TextView(context).apply {
                text = formattedScore
                textSize = scoreSize as Float
                setTextColor(accentColor)
                setTypeface(null, Typeface.BOLD)
                setPadding(24, 0, 24, 0)
                gravity = Gravity.CENTER
            })
            matchRow.addView(buildTeamBox(awayName, awayLogo))
            addView(matchRow)

            addView(TextView(context).apply {
                text = formattedStatus
                textSize = metaSize as Float
                setTextColor(accentColor)
                gravity = Gravity.CENTER
            })
        }

        val gravityPos = when (posIdx) {
            0 -> Gravity.TOP or Gravity.END
            1 -> Gravity.TOP or Gravity.START
            2 -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            3 -> Gravity.BOTTOM or Gravity.END
            else -> Gravity.BOTTOM or Gravity.START
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = gravityPos
            x = 40
            y = 40
        }

        windowManager.addView(overlayView, params)
        handler.postDelayed({ removeOverlay() }, durationMs)
    }

    private fun removeOverlay() {
        overlayView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
            overlayView = null
        }
    }

    override fun onDestroy() {
        removeOverlay()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
