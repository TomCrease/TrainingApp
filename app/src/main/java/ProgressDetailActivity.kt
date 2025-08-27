package com.example.training

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProgressDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress_detail)

        val rootView: LinearLayout = findViewById(R.id.rootLayout)
        rootView.applyStatusBarInsets()

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        val progressContainer: LinearLayout = findViewById(R.id.progressContainer)
        val repsPicker: NumberPicker = findViewById(R.id.repsPicker)
        val buttonShowChart: Button = findViewById(R.id.buttonShowChart)

        val exerciseName = intent.getStringExtra("EXERCISE_NAME") ?: "Unknown Exercise"
        supportActionBar?.title = "History for $exerciseName"

        repsPicker.minValue = 1
        repsPicker.maxValue = 100
        repsPicker.value = 5

        val history = loadWorkoutHistory()
        val exerciseHistory = findExerciseInHistory(exerciseName, history)

        if (exerciseHistory.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = "No history found for this exercise.\n\nComplete a workout to see your progress here!"
                textSize = 18f
                gravity = Gravity.CENTER
                setPadding(32, 128, 32, 0)
                setTextColor(ContextCompat.getColor(this@ProgressDetailActivity, R.color.white))
            }
            progressContainer.addView(emptyView)
        } else {
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            exerciseHistory.forEach { (session, exerciseLog) ->
                val date = dateFormat.format(Date(session.timestamp))
                val title = TextView(this).apply {
                    text = "${session.workoutDayName} - $date"
                    textSize = 18f
                    setPadding(0, 24, 0, 8)
                    setTextColor(ContextCompat.getColor(this@ProgressDetailActivity, R.color.white))
                }
                progressContainer.addView(title)

                val setsText = StringBuilder()
                exerciseLog.sets.forEachIndexed { index, set ->
                    setsText.append("  Set ${index + 1}: ${set.reps} reps at ${set.weight} kg\n")
                }
                val setsView = TextView(this).apply {
                    text = setsText.toString()
                    setTextColor(ContextCompat.getColor(this@ProgressDetailActivity, R.color.white))
                }
                progressContainer.addView(setsView)
            }
        }

        buttonShowChart.setOnClickListener {
            val intent = Intent(this, ProgressChartActivity::class.java).apply {
                putExtra("EXERCISE_NAME", exerciseName)
                putExtra("REP_COUNT", repsPicker.value)
            }
            startActivity(intent)
        }
    }

    private fun loadWorkoutHistory(): List<WorkoutSession> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString("workout_history", "[]")
        val historyType = object : TypeToken<List<WorkoutSession>>() {}.type
        return gson.fromJson(historyJson, historyType)
    }

    private fun findExerciseInHistory(exerciseName: String, history: List<WorkoutSession>): List<Pair<WorkoutSession, ExerciseLog>> {
        val results = mutableListOf<Pair<WorkoutSession, ExerciseLog>>()
        val trimmedExerciseName = exerciseName.trim()

        history.sortedBy { it.timestamp }.forEach { session ->
            session.exercises.find { it.exerciseName.trim().equals(trimmedExerciseName, ignoreCase = true) }?.let { exerciseLog ->
                results.add(session to exerciseLog)
            }
        }
        return results
    }
}