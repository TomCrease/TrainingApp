package com.example.training

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*

class MainActivity : AppCompatActivity() {

    private val EXERCISE_LIST_KEY = "exercise_list"
    private val WORKOUTS_DATA_KEY = "workouts_data"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val buttonLoad: Button = findViewById(R.id.buttonLoad)
        val buttonCreate: Button = findViewById(R.id.buttonCreate)
        val buttonStartRandom: Button = findViewById(R.id.buttonStartRandom)
        val buttonManageExercises: Button = findViewById(R.id.buttonManageExercises)
        val buttonProgress: Button = findViewById(R.id.buttonProgress)
        val buttonHistory: Button = findViewById(R.id.buttonHistory)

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
}