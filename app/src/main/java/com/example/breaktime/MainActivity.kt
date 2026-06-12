package com.example.breaktime

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvTimer: TextView
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnAction: Button
    private lateinit var btnStartStretching: Button
    private lateinit var fabHistoryTop: FloatingActionButton
    private lateinit var tvSuccessCount: TextView
    private lateinit var tvHealthXP: TextView

    private lateinit var npHours: NumberPicker
    private lateinit var npMinutes: NumberPicker
    private lateinit var npSeconds: NumberPicker
    private lateinit var pickerContainer: LinearLayout

    private var countDownTimer: CountDownTimer? = null
    private var isTimerRunning = false

    private var totalTimeInMillis: Long = 10 * 1000
    private var timeLeftInMillis: Long = totalTimeInMillis

    private val CHANNEL_ID = "BreakTime_Notification_Channel"
    private val NOTIFICATION_ID = 101
    private val NOTIFICATION_PERMISSION_CODE = 123

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        createNotificationChannel()
        checkNotificationPermission()

        tvTimer = findViewById(R.id.tvTimer)
        tvStatus = findViewById(R.id.tvStatus)
        progressBar = findViewById(R.id.progressBar)
        btnAction = findViewById(R.id.btnAction)
        btnStartStretching = findViewById(R.id.btnStartStretching)
        fabHistoryTop = findViewById(R.id.fabHistoryTop)
        tvSuccessCount = findViewById(R.id.tvSuccessCount)
        tvHealthXP = findViewById(R.id.tvHealthXP)

        npHours = findViewById(R.id.npHours)
        npMinutes = findViewById(R.id.npMinutes)
        npSeconds = findViewById(R.id.npSeconds)
        pickerContainer = findViewById(R.id.pickerContainer)

        npHours.minValue = 0
        npHours.maxValue = 23
        npHours.value = 0

        npMinutes.minValue = 0
        npMinutes.maxValue = 59
        npMinutes.value = 0

        npSeconds.minValue = 0
        npSeconds.maxValue = 59
        npSeconds.value = 10

        updateCountDownText(totalTimeInMillis)
        updateDashboardStats()

        npHours.setOnValueChangedListener { _, _, _ -> calculateTimeFromPickers() }
        npMinutes.setOnValueChangedListener { _, _, _ -> calculateTimeFromPickers() }
        npSeconds.setOnValueChangedListener { _, _, _ -> calculateTimeFromPickers() }

        fabHistoryTop.setOnClickListener { openHistoryDialog() }

        btnAction.setOnClickListener {
            if (isTimerRunning) {
                pauseTimer()
            } else {
                startTimer()
            }
        }

        btnStartStretching.setOnClickListener {
            val intent = Intent(this, ActiveBreakActivity::class.java)
            startActivity(intent)
        }

        // 🛠️ ตรวจสอบตอนเปิดแอปครั้งแรก: ถ้าเปิดมาจากการคลิก Notification ให้แสดงปุ่มยืดเส้นทันที
        handleNotificationIntent(intent)
    }

    // 🛠️ ดักจับกรณีที่แอปเปิดค้างไว้เบื้องหลัง (Background) แล้วผู้ใช้กดคลิกที่ตัวแจ้งเตือนเข้ามา
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    // 🛠️ ฟังก์ชันสำหรับเช็คค่าพิเศษและสั่งเปิดปุ่มยืดเส้นสายเมื่อคลิกผ่านแจ้งเตือน
    private fun handleNotificationIntent(intent: Intent?) {
        val isFromNotification = intent?.getBooleanExtra("FROM_NOTIFICATION_TIME_UP", false) ?: false
        if (isFromNotification) {
            showTimeUpUI()
            // ล้างค่าอินเทนต์ทิ้งไปหลังจากเปลี่ยนหน้าจอ เพื่อไม่ให้เกิดอาการบั๊กปุ่มค้างตอนกดปิด/เปิดแอปใหม่รอบหน้า
            intent?.removeExtra("FROM_NOTIFICATION_TIME_UP")
        }
    }

    // 🛠️ แยกชุดคำสั่งสำหรับการเปลี่ยนการแสดงผลหน้าจอ (UI) ตอนเวลาหมดออกเป็นฟังก์ชันส่วนกลาง
    private fun showTimeUpUI() {
        isTimerRunning = false
        timeLeftInMillis = totalTimeInMillis
        progressBar.progress = 0

        tvStatus.text = "หมดเวลาทำงาน! ได้เวลาพักผ่อน"
        btnAction.text = "เริ่มนับเวลาทำงานใหม่"
        btnAction.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#2D6A4F"))

        btnStartStretching.visibility = View.VISIBLE
        pickerContainer.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        updateDashboardStats()
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "เปิดการแจ้งเตือนระบบสำเร็จ! ⏰", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "หากต้องการรับการแจ้งเตือน กรุณาเปิดสิทธิ์ในตั้งค่าตัวเครื่องครับ", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun calculateTimeFromPickers() {
        val hours = npHours.value
        val minutes = npMinutes.value
        val seconds = npSeconds.value

        val totalSeconds = (hours * 3600) + (minutes * 60) + seconds
        totalTimeInMillis = totalSeconds.toLong() * 1000

        if (totalTimeInMillis == 0L) {
            totalTimeInMillis = 1000
        }

        timeLeftInMillis = totalTimeInMillis
        updateCountDownText(timeLeftInMillis)
        progressBar.progress = 100
    }

    private fun startTimer() {
        pickerContainer.visibility = View.INVISIBLE
        btnStartStretching.visibility = View.GONE

        tvStatus.text = "กำลังบันทึกเวลาทำงาน..."
        btnAction.text = "หยุดเวลาชั่วคราว"
        btnAction.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E63946"))
        isTimerRunning = true

        countDownTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateCountDownText(millisUntilFinished)
                val progress = (millisUntilFinished.toFloat() / totalTimeInMillis.toFloat() * 100).toInt()
                progressBar.progress = progress
            }

            override fun onFinish() {
                // เรียกใช้ฟังก์ชันปรับแต่ง UI ตอนเวลาหมด
                showTimeUpUI()
                sendTimeUpNotification()
            }
        }.start()
    }

    private fun pauseTimer() {
        countDownTimer?.cancel()
        isTimerRunning = false
        tvStatus.text = "หยุดเวลาชั่วคราว"
        btnAction.text = "นับเวลาต่อ"
        btnAction.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#2D6A4F"))
        pickerContainer.visibility = View.VISIBLE
    }

    private fun updateCountDownText(millis: Long) {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        if (hours > 0) {
            tvTimer.text = String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            tvTimer.text = String.format("%02d:%02d", minutes, seconds)
        }
    }

    private fun sendTimeUpNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        // 🛠️ แก้ไขหลัก: แนบค่าพารามิเตอร์พิเศษ "FROM_NOTIFICATION_TIME_UP" ใส่ไปใน Intent ด้วย
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("FROM_NOTIFICATION_TIME_UP", true)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, pendingIntentFlags)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ BreakTime: หมดเวลาทำงานแล้ว")
            .setContentText("🚨 ได้เวลาขยับร่างกายแล้ว! ดึงเวลาออกกำลังกายยืดเส้นยืดสายกันเถอะ")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, builder.build())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "BreakTime Reminder"
            val descriptionText = "แจ้งเตือนเมื่อหมดเวลาทำงานและได้เวลาออกกำลังกาย"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateDashboardStats() {
        val sharedPreferences = getSharedPreferences("BreakTimePrefs", Context.MODE_PRIVATE)
        val savedHistory = sharedPreferences.getString("history_log", "") ?: ""

        if (savedHistory.isNotEmpty()) {
            val count = savedHistory.split("✅").size - 1
            val calculatedXP = count * 10

            tvSuccessCount.text = "$count ครั้ง"
            tvHealthXP.text = "$calculatedXP XP"
        } else {
            tvSuccessCount.text = "0 ครั้ง"
            tvHealthXP.text = "0 XP"
        }
    }

    private fun openHistoryDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_history, null)
        val tvDialogHistoryLog = dialogView.findViewById<TextView>(R.id.tvDialogHistoryLog)
        val btnCloseHistory = dialogView.findViewById<Button>(R.id.btnCloseHistory)

        val sharedPreferences = getSharedPreferences("BreakTimePrefs", Context.MODE_PRIVATE)
        val savedHistory = sharedPreferences.getString("history_log", "") ?: ""

        if (savedHistory.isNotEmpty()) {
            tvDialogHistoryLog.text = savedHistory
        } else {
            tvDialogHistoryLog.text = "ยังไม่มีประวัติการบันทึก"
        }

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnCloseHistory.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}