package com.example.training

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class WorkoutSessionActivity : AppCompatActivity() {

    private lateinit var workoutExerciseContainer: LinearLayout
    private lateinit var workoutDayName: String
    private val allInputViews = mutableListOf<View>()
    private lateinit var notesEditText: TextInputEditText

    companion object {
        private const val WORKOUT_HISTORY_KEY = "workout_history"
        private const val WORKOUT_DAY_NAME_KEY = "WORKOUT_DAY_NAME"
        private const val WORKOUT_PREFS = "WorkoutPrefs"
        private const val WORKOUTS_DATA_KEY = "workouts_data"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.activity_workout_session)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        toolbar.applyStatusBarInsets()
        setSupportActionBar(toolbar)

        workoutExerciseContainer = findViewById(R.id.workoutExerciseContainer)
        notesEditText = findViewById(R.id.notesEditText)
        val buttonSaveWorkoutSession: Button = findViewById(R.id.buttonSaveWorkoutSession)
        val buttonShowHistory: Button = findViewById(R.id.buttonShowHistory)
        val buttonCopyLast: Button = findViewById(R.id.buttonCopyLast)

        workoutDayName = intent.getStringExtra(WORKOUT_DAY_NAME_KEY) ?: "Unknown Workout"
        supportActionBar?.title = workoutDayName

        val workoutPlan = loadWorkoutPlan(workoutDayName)
        if (workoutPlan != null) {
            try {
                buildWorkoutForm(workoutPlan, null)
            } catch (e: Exception) {
                Log.e("WorkoutSession", "Failed to build workout form", e)
                Toast.makeText(this, "Error: Corrupted workout data. Please re-create this workout.", Toast.LENGTH_LONG).show()
                finish()
            }
        } else {
            Toast.makeText(this, "Error: Could not load workout plan.", Toast.LENGTH_LONG).show()
            finish()
        }

        buttonSaveWorkoutSession.setOnClickListener {
            showSaveConfirmationDialog()
        }
        buttonShowHistory.setOnClickListener {
            showPreviousWorkoutHistory()
        }
        buttonCopyLast.setOnClickListener {
            val lastSession = findLastSession()
            if (lastSession != null) {
                buildWorkoutForm(workoutPlan!!, lastSession)
                Toast.makeText(this, "Copied data from last workout.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No previous workout found to copy.", Toast.LENGTH_SHORT).show()
            }
        }
    }





    // --- THIS IS THE CORRECTED FUNCTION ---
    private fun showPreviousWorkoutHistory() {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString(WORKOUT_HISTORY_KEY, "[]")
        val historyType = object : TypeToken<List<WorkoutSession>>() {}.type
        val history: List<WorkoutSession> = gson.fromJson(historyJson, historyType)

        val relevantSessions = history
            .filter { it.workoutDayName == workoutDayName }
            .sortedByDescending { it.timestamp }

        val dialogMessage = if (relevantSessions.isEmpty()) {
            "No previous data for this workout."
        } else {
            val historyText = StringBuilder()
            val dateFormat = SimpleDateFormat("dd MMM yyyy 'at' HH:mm", Locale.getDefault())

            relevantSessions.forEach { session ->
                val date = dateFormat.format(Date(session.timestamp))
                historyText.append("--- $date ---\n")
                // Add a null-check before trying to access the notes
                if (!session.notes.isNullOrBlank()) {
                    historyText.append("Notes: ${session.notes}\n\n")
                }
                session.exercises.forEach { exercise ->
                    historyText.append("${exercise.exerciseName}:\n")
                    exercise.sets.forEachIndexed { index, set ->
                        historyText.append("  Set ${index + 1}: ${set.reps} reps")
                        if (set.weight > 0.0) {
                            historyText.append(" at ${set.weight} kg")
                        }
                        historyText.append("\n")
                    }
                }
                historyText.append("\n\n")
            }
            historyText.toString()
        }

        AlertDialog.Builder(this)
            .setTitle("History for '$workoutDayName'")
            .setMessage(dialogMessage)
            .setPositiveButton("Close", null)
            .show()
    }

    // --- The rest of your file remains the same ---
    private fun showSaveConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Save Workout Session")
            .setMessage("Are you sure you want to save this session?")
            .setPositiveButton("Yes") { _, _ ->
                saveSession()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadWorkoutPlan(dayName: String): List<ExerciseEntry>? {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val gson = Gson()
        val workoutsJson = sharedPreferences.getString(WORKOUTS_DATA_KEY, "{}")
        val type = object : TypeToken<Map<String, List<ExerciseEntry>>>() {}.type
        val allWorkouts: Map<String, List<ExerciseEntry>> = gson.fromJson(workoutsJson, type)
        return allWorkouts[dayName]
    }

    private fun buildWorkoutForm(plan: List<ExerciseEntry>, lastSession: WorkoutSession?) {
        workoutExerciseContainer.removeAllViews()
        allInputViews.clear()
        val inflater = LayoutInflater.from(this)

        plan.forEach { exerciseEntry ->
            val setDetailView = inflater.inflate(R.layout.item_set_detail, workoutExerciseContainer, false)
            val exerciseTitle = setDetailView.findViewById<TextView>(R.id.exerciseTitle)
            val setsContainer = setDetailView.findViewById<LinearLayout>(R.id.setsContainer)
            exerciseTitle.text = exerciseEntry.exerciseName

            val lastExerciseLog = lastSession?.exercises?.find { it.exerciseName == exerciseEntry.exerciseName }
            val parsedReps = parseRepsString(exerciseEntry.reps, exerciseEntry.sets.toIntOrNull() ?: 0)
            val setCount = exerciseEntry.sets.toIntOrNull() ?: 0

            for (i in 0 until setCount) {
                val setView = inflater.inflate(R.layout.item_set_input, setsContainer, false)
                val setNumberTextView = setView.findViewById<TextView>(R.id.setNumberTextView)
                val repsInput = setView.findViewById<TextInputEditText>(R.id.repsInput)
                val weightInput = setView.findViewById<TextInputEditText>(R.id.weightInput)

                setNumberTextView.text = "Set ${i + 1}"
                val lastSet = lastExerciseLog?.sets?.getOrNull(i)

                repsInput.setText(lastSet?.reps?.toString() ?: parsedReps.getOrElse(i) { 0 }.toString())
                weightInput.setText(lastSet?.weight?.takeIf { it > 0 }?.toString() ?: "")

                allInputViews.add(repsInput)
                allInputViews.add(weightInput)
                setsContainer.addView(setView)
            }
            workoutExerciseContainer.addView(setDetailView)
        }
    }

    private fun parseRepsString(repsString: String, expectedSets: Int): List<Int> {
        val parsed = mutableListOf<Int>()
        val parts = repsString.split(",").map { it.trim() }
        for (i in 0 until expectedSets) {
            if (i < parts.size) {
                parsed.add(parts[i].toIntOrNull() ?: 0)
            } else {
                parsed.add(parsed.lastOrNull() ?: 0)
            }
        }
        return parsed
    }

    private fun findLastSession(): WorkoutSession? {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString(WORKOUT_HISTORY_KEY, "[]")
        val historyType = object : TypeToken<MutableList<WorkoutSession>>() {}.type
        val history: MutableList<WorkoutSession> = gson.fromJson(historyJson, historyType)
        return history
            .filter { it.workoutDayName == workoutDayName }
            .maxByOrNull { it.timestamp }
    }

    // --- THIS FUNCTION IS NOW UPDATED WITH PB LOGIC ---
    private fun saveSession() {
        val loggedExercises = mutableListOf<ExerciseLog>()
        val workoutPlan = loadWorkoutPlan(workoutDayName) ?: return

        var inputIndex = 0
        workoutPlan.forEach { plannedExercise ->
            val exerciseName = plannedExercise.exerciseName
            val setCount = plannedExercise.sets.toIntOrNull() ?: 0
            val loggedSets = mutableListOf<SetLog>()

            for (i in 0 until setCount) {
                if (inputIndex + 1 < allInputViews.size) {
                    val repsInput = allInputViews[inputIndex++] as TextInputEditText
                    val weightInput = allInputViews[inputIndex++] as TextInputEditText
                    val reps = repsInput.text.toString().toIntOrNull() ?: 0
                    val weight = weightInput.text.toString().toDoubleOrNull() ?: 0.0
                    if (reps > 0 || weight > 0.0) {
                        loggedSets.add(SetLog(reps, weight))
                    }
                } else {
                    break
                }
            }
            if (loggedSets.isNotEmpty()) {
                loggedExercises.add(ExerciseLog(exerciseName, loggedSets))
            }
        }

        if (loggedExercises.isEmpty()) {
            Toast.makeText(this, "No exercises with data to save.", Toast.LENGTH_SHORT).show()
            return
        }

        val workoutNotes = notesEditText.text.toString().trim()

        // --- NEW: Check for PBs before saving ---
        val history = loadWorkoutHistory()
        val newPBs = checkForPBs(loggedExercises, history)

        val newSession = WorkoutSession(
            sessionId = UUID.randomUUID().toString(),
            workoutDayName = workoutDayName,
            timestamp = System.currentTimeMillis(),
            exercises = loggedExercises,
            notes = workoutNotes
        )

        // Add new session to history and save
        history.add(newSession)
        saveWorkoutHistory(history)

        Toast.makeText(this, "Workout session saved!", Toast.LENGTH_SHORT).show()

        // --- NEW: Show PB dialog if any were found ---
        if (newPBs.isNotEmpty()) {
            showPBDialog(newPBs)
        } else {
            finish() // If no PBs, just close the screen
        }
    }

    // --- NEW HELPER FUNCTIONS FOR PB CHECKING ---
    private fun checkForPBs(newExercises: List<ExerciseLog>, history: List<WorkoutSession>): List<String> {
        val pbMessages = mutableListOf<String>()

        newExercises.forEach { newExercise ->
            newExercise.sets.forEach { newSet ->
                if (newSet.reps > 0 && newSet.weight > 0) {
                    val oldMaxWeight = findMaxWeightForReps(newExercise.exerciseName, newSet.reps, history)
                    if (newSet.weight > oldMaxWeight) {
                        pbMessages.add("${newExercise.exerciseName} for ${newSet.reps} reps at ${newSet.weight}kg!")
                    }
                }
            }
        }
        return pbMessages
    }

    private fun findMaxWeightForReps(exerciseName: String, repCount: Int, history: List<WorkoutSession>): Double {
        var maxWeight = 0.0
        history.forEach { session ->
            session.exercises.find { it.exerciseName.equals(exerciseName, ignoreCase = true) }?.let { exerciseLog ->
                exerciseLog.sets.forEach { set ->
                    if (set.reps == repCount && set.weight > maxWeight) {
                        maxWeight = set.weight
                    }
                }
            }
        }
        return maxWeight
    }

    private fun showPBDialog(pbs: List<String>) {
        val message = "Congratulations on your new personal best(s):\n\n" + pbs.joinToString("\n")
        AlertDialog.Builder(this)
            .setTitle("New Personal Best!")
            .setMessage(message)
            .setPositiveButton("Awesome!") { _, _ ->
                finish() // Close the screen after user acknowledges
            }
            .setCancelable(false)
            .show()
    }

    private fun saveWorkoutHistory(sessions: List<WorkoutSession>) {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val gson = Gson()
        val updatedHistoryJson = gson.toJson(sessions)
        editor.putString(WORKOUT_HISTORY_KEY, updatedHistoryJson)
        editor.apply()
    }

    private fun loadWorkoutHistory(): MutableList<WorkoutSession> {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString(WORKOUT_HISTORY_KEY, "[]")
        val historyType = object : TypeToken<MutableList<WorkoutSession>>() {}.type
        return gson.fromJson(historyJson, historyType)
    }
}