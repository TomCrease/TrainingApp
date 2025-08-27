package com.example.training

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ExerciseSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        toolbar.applyStatusBarInsets()
        setSupportActionBar(toolbar)

        val recyclerView: RecyclerView = findViewById(R.id.exerciseSelectionRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val allExercises = loadUniqueExercises()

        recyclerView.adapter = ExerciseSelectionAdapter(allExercises) { selectedExercise ->
            // The Toast message has been removed from here
            val intent = Intent(this, ProgressDetailActivity::class.java)
            intent.putExtra("EXERCISE_NAME", selectedExercise)
            startActivity(intent)
        }
    }

    private fun loadUniqueExercises(): List<String> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val json = sharedPreferences.getString("exercise_list", "[]")
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(json, type)
    }
}

class ExerciseSelectionAdapter(
    private val exercises: List<String>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<ExerciseSelectionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTextView: TextView = view.findViewById(R.id.textViewWorkoutDayName)
        val container: ConstraintLayout = view.findViewById(R.id.workoutDayContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout_day, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val exerciseName = exercises[position]
        holder.nameTextView.text = exerciseName

        holder.container.setOnClickListener {
            onItemClick(exerciseName)
        }
    }

    override fun getItemCount() = exercises.size
}