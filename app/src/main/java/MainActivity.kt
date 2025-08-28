package com.example.training

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.BufferedReader
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private val EXERCISE_LIST_KEY = "exercise_list"
    private val WORKOUTS_DATA_KEY = "workouts_data"
    private val WORKOUT_HISTORY_KEY = "workout_history"
    private val WORKOUT_PREFS = "WorkoutPrefs"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val buttonLoad: Button = findViewById(R.id.buttonLoad)
        val buttonCreate: Button = findViewById(R.id.buttonCreate)
        val buttonStartRandom: Button = findViewById(R.id.buttonStartRandom)
        val buttonManageExercises: Button = findViewById(R.id.buttonManageExercises)
        val buttonProgress: Button = findViewById(R.id.buttonProgress)
        val buttonHistory: Button = findViewById(R.id.buttonHistory)
        val buttonImportExport: Button = findViewById(R.id.buttonImportExport)

        buttonLoad.setOnClickListener {
            showLoadWorkoutDialog()
        }
        buttonCreate.setOnClickListener {
            val intent = Intent(this, CreateWorkoutActivity::class.java)
            startActivity(intent)
        }
        buttonStartRandom.setOnClickListener {
            val intent = Intent(this, RandomWorkoutActivity::class.java)
            startActivity(intent)
        }
        buttonManageExercises.setOnClickListener {
            showManageExercisesDialog()
        }
        buttonProgress.setOnClickListener {
            val intent = Intent(this, ExerciseSelectionActivity::class.java)
            startActivity(intent)
        }
        buttonHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }
        buttonImportExport.setOnClickListener {
            showImportExportDialog()
        }
    }

    private fun showManageExercisesDialog() {
        val exerciseList = loadExerciseList().toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Manage Exercises (Tap to delete)")
            .setItems(exerciseList) { dialog, which ->
                val selectedExercise = exerciseList[which]
                showDeleteExerciseConfirmation(selectedExercise)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Add New") { _, _ ->
                showAddExerciseDialog()
            }
            .show()
    }

    private fun showDeleteExerciseConfirmation(exercise: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Exercise")
            .setMessage("Are you sure you want to delete '$exercise'? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deleteExercise(exercise)
                Toast.makeText(this, "'$exercise' deleted.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteExercise(exerciseToDelete: String) {
        val exerciseList = loadExerciseList()
        exerciseList.remove(exerciseToDelete)
        saveExerciseList(exerciseList)
    }

    private fun loadExerciseList(): MutableList<String> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val json = sharedPreferences.getString(EXERCISE_LIST_KEY, "[]")
        val type = object : TypeToken<MutableList<String>>() {}.type
        return gson.fromJson(json, type)
    }

    private fun saveExerciseList(list: MutableList<String>) {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val gson = Gson()
        val updatedJson = gson.toJson(list)
        editor.putString(EXERCISE_LIST_KEY, updatedJson)
        editor.apply()
    }

    private fun showAddExerciseDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Add a New Exercise")
        val input = EditText(this)
        input.hint = "e.g., Barbell Squat"
        builder.setView(input)
        builder.setPositiveButton("Save") { _, _ ->
            val exerciseName = input.text.toString().trim()
            if (exerciseName.isNotEmpty()) {
                val currentList = loadExerciseList()
                if (!currentList.contains(exerciseName)) {
                    currentList.add(exerciseName)
                    saveExerciseList(currentList)
                    Toast.makeText(this, "'$exerciseName' added.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "'$exerciseName' already exists.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun showLoadWorkoutDialog() {
        val workoutDays = getSavedWorkoutDays().toList()
        if (workoutDays.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("No Workouts Found")
                .setMessage("You haven't created any workout days yet. Please use the 'Create' button to make one first.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_load_workout, null)
        val toolbar = dialogView.findViewById<Toolbar>(R.id.dialogToolbar)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.dialogRecyclerView)

        toolbar.applyStatusBarInsets()
        toolbar.title = "Tap to Load, Tap Bin to Delete"

        recyclerView.layoutManager = LinearLayoutManager(this)
        lateinit var dialog: AlertDialog

        val adapter = WorkoutDayAdapter(workoutDays,
            onItemClick = { selectedDay ->
                val intent = Intent(this, WorkoutSessionActivity::class.java)
                intent.putExtra("WORKOUT_DAY_NAME", selectedDay)
                startActivity(intent)
                dialog.dismiss()
            },
            onDeleteClick = { selectedDay ->
                dialog.dismiss()
                AlertDialog.Builder(this)
                    .setTitle("Delete Workout Plan")
                    .setMessage("Are you sure you want to delete '$selectedDay'? This will not affect your saved history.")
                    .setPositiveButton("Delete") { _, _ ->
                        deleteWorkoutDay(selectedDay)
                        Toast.makeText(this, "'$selectedDay' deleted.", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        recyclerView.adapter = adapter

        dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
    }

    private fun deleteWorkoutDay(dayNameToDelete: String) {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val workoutsJson = sharedPreferences.getString(WORKOUTS_DATA_KEY, "{}")
        val type = object : TypeToken<MutableMap<String, List<ExerciseEntry>>>() {}.type
        val allWorkouts: MutableMap<String, List<ExerciseEntry>> = gson.fromJson(workoutsJson, type)
        allWorkouts.remove(dayNameToDelete)
        val editor = sharedPreferences.edit()
        val updatedWorkoutsJson = gson.toJson(allWorkouts)
        editor.putString(WORKOUTS_DATA_KEY, updatedWorkoutsJson)
        editor.apply()
    }

    private fun getSavedWorkoutDays(): Array<String> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val workoutsJson = sharedPreferences.getString(WORKOUTS_DATA_KEY, "{}")
        val type = object : TypeToken<Map<String, List<ExerciseEntry>>>() {}.type
        val allWorkouts: Map<String, List<ExerciseEntry>> = gson.fromJson(workoutsJson, type)
        return allWorkouts.keys.toTypedArray()
    }

    private fun showImportExportDialog() {
        val options = arrayOf("Export History to CSV", "Import History from CSV")
        AlertDialog.Builder(this)
            .setTitle("Import / Export")
            .setItems(options) { _, which ->
                if (which == 0) {
                    exportHistory()
                } else {
                    importHistory()
                }
            }
            .show()
    }

    private val exportResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                writeCsvToFile(uri)
            }
        }
    }

    private fun exportHistory() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            putExtra(Intent.EXTRA_TITLE, "workout_history_$timestamp.csv")
        }
        exportResultLauncher.launch(intent)
    }

    private fun writeCsvToFile(uri: Uri) {
        try {
            val history = loadWorkoutHistory()
            if (history.isEmpty()){
                Toast.makeText(this, "No history to export.", Toast.LENGTH_SHORT).show()
                return
            }
            val csvContent = generateCsvContent(history)

            contentResolver.openFileDescriptor(uri, "w")?.use {
                FileOutputStream(it.fileDescriptor).use { stream ->
                    stream.write(csvContent.toByteArray())
                }
            }
            Toast.makeText(this, "History exported successfully!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            Log.e("ExportCSV", "Error writing CSV", e)
        }
    }

    private fun generateCsvContent(history: List<WorkoutSession>): String {
        val header = "Type,Timestamp,WorkoutName,Notes,ExerciseName,Reps,Weight\n"
        val stringBuilder = StringBuilder(header)
        history.forEach { session ->
            stringBuilder.append("SESSION,${session.timestamp},\"${session.workoutDayName.replace("\"", "\"\"")}\",\"${session.notes.replace("\"", "\"\"")}\"\n")
            session.exercises.forEach { exercise ->
                exercise.sets.forEach { set ->
                    stringBuilder.append("SET,,,,${exercise.exerciseName.replace("\"", "\"\"")},${set.reps},${set.weight}\n")
                }
            }
        }
        return stringBuilder.toString()
    }

    private val importResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                readCsvFile(uri)
            }
        }
    }

    private fun importHistory() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
        }
        importResultLauncher.launch(intent)
    }

    private fun readCsvFile(uri: Uri) {
        try {
            val importedSessions = mutableListOf<WorkoutSession>()
            var currentSessionBuilder: WorkoutSessionBuilder? = null

            contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    reader.readLine() // Skip header
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val tokens = line!!.split(",(?=([^\"]*\"[^\"]*\")*[^\"]*$)".toRegex())

                        if (tokens.isEmpty()) continue

                        when (tokens[0].trim()) {
                            "SESSION" -> {
                                currentSessionBuilder?.build()?.let { importedSessions.add(it) }
                                currentSessionBuilder = WorkoutSessionBuilder(
                                    timestamp = tokens[1].toLong(),
                                    workoutDayName = tokens[2].unquote(),
                                    notes = tokens[3].unquote()
                                )
                            }
                            "SET" -> {
                                currentSessionBuilder?.addSet(
                                    exerciseName = tokens[4].unquote(),
                                    reps = tokens[5].toIntOrNull() ?: 0,
                                    weight = tokens[6].toDoubleOrNull() ?: 0.0
                                )
                            }
                        }
                    }
                    currentSessionBuilder?.build()?.let { importedSessions.add(it) }
                }
            }

            mergeAndSaveImportedData(importedSessions)
            Toast.makeText(this, "${importedSessions.size} new sessions imported!", Toast.LENGTH_LONG).show()

        } catch (e: Exception) {
            Toast.makeText(this, "Import failed: Invalid file format or data.", Toast.LENGTH_LONG).show()
            Log.e("ImportCSV", "Error reading CSV", e)
        }
    }

    private fun mergeAndSaveImportedData(importedSessions: List<WorkoutSession>) {
        val existingHistory = loadWorkoutHistory()
        val existingTimestamps = existingHistory.map { it.timestamp }.toSet()
        val newSessions = importedSessions.filter { !existingTimestamps.contains(it.timestamp) }

        if (newSessions.isNotEmpty()) {
            existingHistory.addAll(newSessions)
            saveWorkoutHistory(existingHistory)
        }
    }

    private class WorkoutSessionBuilder(val timestamp: Long, val workoutDayName: String, val notes: String) {
        private val exercises = mutableMapOf<String, MutableList<SetLog>>()

        fun addSet(exerciseName: String, reps: Int, weight: Double) {
            exercises.getOrPut(exerciseName) { mutableListOf() }.add(SetLog(reps, weight))
        }

        fun build(): WorkoutSession {
            val exerciseLogs = exercises.map { (name, sets) -> ExerciseLog(name, sets) }
            return WorkoutSession(
                sessionId = UUID.randomUUID().toString(),
                timestamp = timestamp,
                workoutDayName = workoutDayName,
                notes = notes,
                exercises = exerciseLogs
            )
        }
    }

    private fun String.unquote() = this.removeSurrounding("\"")

    private fun loadWorkoutHistory(): MutableList<WorkoutSession> {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString(WORKOUT_HISTORY_KEY, "[]")
        val type = object : TypeToken<MutableList<WorkoutSession>>() {}.type
        return gson.fromJson(historyJson, type)
    }

    private fun saveWorkoutHistory(sessions: List<WorkoutSession>) {
        val sharedPreferences = getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val gson = Gson()
        val updatedHistoryJson = gson.toJson(sessions)
        editor.putString(WORKOUT_HISTORY_KEY, updatedHistoryJson)
        editor.apply()
    }
}