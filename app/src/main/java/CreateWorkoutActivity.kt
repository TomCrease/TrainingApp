package com.example.training

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID // This is the new import statement

class CreateWorkoutActivity : AppCompatActivity() {

    private lateinit var exercisesAdapter: CreateWorkoutAdapter
    private lateinit var workoutNameEditText: TextInputEditText
    private val exerciseEntries = mutableListOf<ExerciseEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_workout)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        toolbar.applyStatusBarInsets()
        setSupportActionBar(toolbar)

        workoutNameEditText = findViewById(R.id.workoutNameEditText)
        val exercisesRecyclerView: RecyclerView = findViewById(R.id.exercisesRecyclerView)
        val buttonAddExercise: Button = findViewById(R.id.buttonAddExercise)
        val buttonSaveWorkout: Button = findViewById(R.id.buttonSaveWorkout)

        val allExercises = loadExerciseList()
        exercisesAdapter = CreateWorkoutAdapter(exerciseEntries, allExercises) { position ->
            exerciseEntries.removeAt(position)
            exercisesAdapter.notifyItemRemoved(position)
        }

        exercisesRecyclerView.layoutManager = LinearLayoutManager(this)
        exercisesRecyclerView.adapter = exercisesAdapter

        buttonAddExercise.setOnClickListener {
            exerciseEntries.add(ExerciseEntry(id = UUID.randomUUID().toString(), exerciseName = "", sets = "", reps = ""))
            exercisesAdapter.notifyItemInserted(exerciseEntries.size - 1)
        }

        buttonSaveWorkout.setOnClickListener {
            saveWorkoutData()
        }

        if (exerciseEntries.isEmpty()) {
            buttonAddExercise.performClick()
        }
    }

    private fun saveWorkoutData() {
        val workoutName = workoutNameEditText.text.toString().trim()
        if (workoutName.isEmpty()) {
            Toast.makeText(this, "Please enter a workout name.", Toast.LENGTH_SHORT).show()
            return
        }

        val validExercises = exerciseEntries.filter {
            it.exerciseName.isNotBlank() && it.sets.isNotBlank() && it.reps.isNotBlank()
        }

        if (validExercises.isEmpty()) {
            Toast.makeText(this, "Please add at least one complete exercise.", Toast.LENGTH_SHORT).show()
            return
        }

        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val workoutsJson = sharedPreferences.getString("workouts_data", "{}")
        val type = object : TypeToken<MutableMap<String, List<ExerciseEntry>>>() {}.type
        val allWorkouts: MutableMap<String, List<ExerciseEntry>> = gson.fromJson(workoutsJson, type)

        allWorkouts[workoutName] = validExercises

        val editor = sharedPreferences.edit()
        val updatedWorkoutsJson = gson.toJson(allWorkouts)
        editor.putString("workouts_data", updatedWorkoutsJson)
        editor.apply()

        Toast.makeText(this, "Workout '$workoutName' saved!", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun loadExerciseList(): List<String> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val json = sharedPreferences.getString("exercise_list", "[]")
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(json, type)
    }
}

class CreateWorkoutAdapter(
    private val exercises: MutableList<ExerciseEntry>,
    private val allExercises: List<String>,
    private val onDeleteClick: (position: Int) -> Unit
) : RecyclerView.Adapter<CreateWorkoutAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val exerciseName: AutoCompleteTextView = view.findViewById(R.id.exerciseNameAutoComplete)
        val sets: TextInputEditText = view.findViewById(R.id.setsEditText)
        val reps: TextInputEditText = view.findViewById(R.id.repsEditText)
        val deleteButton: ImageView = view.findViewById(R.id.buttonDeleteExercise)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise_entry, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = exercises[position]

        val adapter = ArrayAdapter(holder.itemView.context, android.R.layout.simple_dropdown_item_1line, allExercises)
        holder.exerciseName.setAdapter(adapter)

        holder.exerciseName.setText(entry.exerciseName, false)
        holder.sets.setText(entry.sets)
        holder.reps.setText(entry.reps)

        holder.exerciseName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                    exercises[holder.adapterPosition].exerciseName = s.toString()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        holder.sets.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                    exercises[holder.adapterPosition].sets = s.toString()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        holder.reps.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                    exercises[holder.adapterPosition].reps = s.toString()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        holder.deleteButton.setOnClickListener {
            onDeleteClick(holder.adapterPosition)
        }
    }

    override fun getItemCount() = exercises.size
}