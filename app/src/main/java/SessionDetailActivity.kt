package com.example.training

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_session_detail)

        // --- THIS IS THE CORRECTED PART ---
        val rootView: ScrollView = findViewById(R.id.rootScrollView)
        rootView.applyStatusBarInsets()

        val workoutNameTextView: TextView = findViewById(R.id.detailWorkoutName)
        val workoutDateTextView: TextView = findViewById(R.id.detailWorkoutDate)
        val exerciseContainer: LinearLayout = findViewById(R.id.detailExerciseContainer)
        val notesTitleTextView: TextView = findViewById(R.id.detailNotesTitle)
        val notesContentTextView: TextView = findViewById(R.id.detailNotesContent)

        val sessionId = intent.getStringExtra("SESSION_ID")

        if (sessionId == null) {
            finish()
            return
        }

        val session = findSessionById(sessionId)

        if (session != null) {
            val dateFormat = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())
            workoutNameTextView.text = session.workoutDayName
            workoutDateTextView.text = dateFormat.format(Date(session.timestamp))

            if (session.notes.isNotBlank()) {
                notesTitleTextView.visibility = View.VISIBLE
                notesContentTextView.visibility = View.VISIBLE
                notesContentTextView.text = session.notes
            }

            session.exercises.forEach { exercise ->
                val exerciseTitle = TextView(this).apply {
                    text = exercise.exerciseName
                    textSize = 20f
                    setTextColor(ContextCompat.getColor(this@SessionDetailActivity, R.color.white))
                    setPadding(0, 24, 0, 8)
                }
                exerciseContainer.addView(exerciseTitle)

                val setsText = StringBuilder()
                exercise.sets.forEachIndexed { index, set ->
                    setsText.append("  Set ${index + 1}: ${set.reps} reps at ${set.weight} kg\n")
                }
                val exerciseSets = TextView(this).apply {
                    text = setsText.toString()
                    textSize = 16f
                    setTextColor(ContextCompat.getColor(this@SessionDetailActivity, R.color.white))
                }
                exerciseContainer.addView(exerciseSets)
            }
        }
    }

    private fun findSessionById(sessionId: String): WorkoutSession? {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString("workout_history", "[]")
        val historyType = object : TypeToken<List<WorkoutSession>>() {}.type
        val history: List<WorkoutSession> = gson.fromJson(historyJson, historyType)
        return history.find { it.sessionId == sessionId }
    }
}