package com.example.breaktime

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActiveBreakActivity : AppCompatActivity() {

    private lateinit var tvExerciseTitle: TextView
    private lateinit var tvExerciseDesc: TextView
    private lateinit var imgExercise: ImageView
    private lateinit var progressBarCircle: ProgressBar
    private lateinit var tvTimerCircle: TextView
    private lateinit var btnSkip: Button
    private lateinit var btnNext: Button

    private var countDownTimer: CountDownTimer? = null
    private val exerciseDuration: Long = 30 * 1000
    private var timeLeftInMillis: Long = exerciseDuration

    // 🚀 อัปเดตผูกรูปภาพเข้ากับท่าบริหารทั้ง 5 ท่าแล้วครับ
    private val exercises = listOf(
        Exercise("1. Neck Stretch", "เอียงคอไปทางซ้ายและขวาช้าๆ ค้างไว้ข้างละ 15 วินาที", R.drawable.img),
        Exercise("2. Shoulder Roll", "หมุนไหล่ไปข้างหน้าและข้างหลังเพื่อลดความตึงเครียด", R.drawable.img_1),
        Exercise("3. Wrist Stretch", "เหยียดแขนไปข้างหน้า ใช้มืออีกข้างดึงปลายนิ้วเข้าหาตัว", R.drawable.img_2),
        Exercise("4. Back Twist", "นั่งหลังตรงแล้วบิดตัวไปทางซ้ายและขวาเบาๆ", R.drawable.img_3),
        Exercise("5. Quad Stretch", "ยืนทรงตัวด้วยขาข้างหนึ่ง ยิงสะโพกไปข้างหน้า แล้วใช้มือดึงข้อเท้าอีกข้างเข้าหาบั้นท้าย ค้างไว้", R.drawable.img_4)
    )

    private var currentExerciseIndex = 0
    private val completedExercisesLog = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_active_break)

        tvExerciseTitle = findViewById(R.id.tvExerciseTitle)
        tvExerciseDesc = findViewById(R.id.tvExerciseDesc)
        imgExercise = findViewById(R.id.imgExercise)
        progressBarCircle = findViewById(R.id.progressBarCircle)
        tvTimerCircle = findViewById(R.id.tvTimerCircle)
        btnSkip = findViewById(R.id.btnSkip)
        btnNext = findViewById(R.id.btnNext)

        updateExerciseUI()

        btnSkip.setOnClickListener { nextExercise() }
        btnNext.setOnClickListener {
            val currentExercise = exercises[currentExerciseIndex]
            completedExercisesLog.append("• ${currentExercise.title}\n")
            nextExercise()
        }
    }

    private fun updateExerciseUI() {
        val exercise = exercises[currentExerciseIndex]
        tvExerciseTitle.text = exercise.title
        tvExerciseDesc.text = exercise.description

        // 🖼️ สั่งเปลี่ยนรูปภาพตามท่าปัจจุบัน
        imgExercise.setImageResource(exercise.imageResId)

        timeLeftInMillis = exerciseDuration
        progressBarCircle.max = 30
        progressBarCircle.progress = 30

        startTimer()
    }

    private fun startTimer() {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                val secondsRemaining = (millisUntilFinished / 1000).toInt()
                tvTimerCircle.text = secondsRemaining.toString()
                progressBarCircle.progress = secondsRemaining
            }

            override fun onFinish() {
                val currentExercise = exercises[currentExerciseIndex]
                completedExercisesLog.append("• ${currentExercise.title}\n")
                nextExercise()
            }
        }.start()
    }

    private fun nextExercise() {
        currentExerciseIndex++
        if (currentExerciseIndex < exercises.size) {
            updateExerciseUI()
        } else {
            finishExerciseSession()
        }
    }

    private fun finishExerciseSession() {
        saveHistory()
        Toast.makeText(this, "สำเร็จ! พลังงานกายภาพของคุณเพิ่มขึ้นแล้ว 🎉", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun saveHistory() {
        if (completedExercisesLog.isEmpty()) return

        val sharedPreferences = getSharedPreferences("BreakTimePrefs", MODE_PRIVATE)
        val currentHistory = sharedPreferences.getString("history_log", "") ?: ""
        val sdf = SimpleDateFormat("dd MMM yyyy - HH:mm:ss", Locale.getDefault())
        val currentDate = sdf.format(Date())

        val newEntry = "✅ ยืดเส้นเสร็จสิ้น: $currentDate\n$completedExercisesLog-------------------------\n"
        sharedPreferences.edit { putString("history_log", newEntry + currentHistory) }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }

    // 🛠️ เพิ่ม imageResId เข้าไปใน data class เพื่อให้เรียกใช้รูปได้ครับ
    data class Exercise(val title: String, val description: String, val imageResId: Int)
}