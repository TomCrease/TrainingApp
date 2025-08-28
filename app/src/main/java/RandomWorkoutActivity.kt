package com.example.training

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*

class RandomWorkoutActivity : AppCompatActivity() {

    private lateinit var randomExerciseAdapter: RandomExerciseAdapter
    private val exerciseList = mutableListOf<RandomExerciseEntry>()
    private lateinit var notesEditText: TextInputEditText
    private val WORKOUT_HISTORY_KEY = "workout_history"
    private val WORKOUT_PREFS = "WorkoutPrefs"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_random_workout)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        toolbar.applyStatusBarInsets()
        setSupportActionBar(toolbar)
        supportActionBar?.title = getString(R.string.random_workout_title)

        val recyclerView: RecyclerView = findViewById(R.id.randomExercisesRecyclerView)
        notesEditText = findViewById(R.id.notesEditText)
        val buttonAddExercise: Button = findViewById(R.id.buttonAddExercise)
        val buttonSaveSession: Button = findViewById(R.id.buttonSaveSession)

        randomExerciseAdapter = RandomExerciseAdapter(exerciseList) { position ->
            exerciseList.removeAt(position)
            randomExerciseAdapter.notifyItemRemoved(position)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = randomExerciseAdapter

        buttonAddExercise.setOnClickListener {
            val newExercise = RandomExerciseEntry(sets = mutableListOf(SetEntry(0, 0.0)))
            exerciseList.add(newExercise)
            randomExerciseAdapter.notifyItemInserted(exerciseList.size - 1)
        }

        buttonSaveSession.setOnClickListener {
            showSaveConfirmationDialog()
        }

        if (exerciseList.isEmpty()) {
            buttonAddExercise.performClick()
        }
    }

    private fun showSaveConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Save Random Workout")
            .setMessage("Are you sure you want to save this session?")
            .setPositiveButton("Yes") { _, _ ->
                saveRandomSession()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveRandomSession() {
        val loggedExercises = mutableListOf<ExerciseLog>()

        exerciseList.forEach { entry ->
            val exerciseName = entry.exerciseName.trim()
            if (exerciseName.isNotEmpty()) {
                val loggedSets = entry.sets
                    .filter { it.reps > 0 || it.weight > 0.0 }
                    .map { SetLog(it.reps, it.weight) }

                if (loggedSets.isNotEmpty()) {
                    loggedExercises.add(ExerciseLog(exerciseName, loggedSets))
                }
            }
        }

        if (loggedExercises.isEmpty()) {
            Toast.makeText(this, "No exercises were entered to save.", Toast.LENGTH_SHORT).show()
            return
        }

        val workoutNotes = notesEditText.text.toString().trim()

        // --- NEW: Check for PBs before saving ---
        val history = loadWorkoutHistory()
        val newPBs = checkForPBs(loggedExercises, history)

        val newSession = WorkoutSession(
            workoutDayName = "Random Day",
            timestamp = System.currentTimeMillis(),
            exercises = loggedExercises,
            notes = workoutNotes
        )

        // Add new session to history and save
        history.add(newSession)
        saveWorkoutHistory(history)

        Toast.makeText(this, "Random Workout Saved!", Toast.LENGTH_SHORT).show()

        // --- NEW: Show PB dialog if any were found ---
        if (newPBs.isNotEmpty()) {
            showPBDialog(newPBs)
        } else {
            finish()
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
                finish()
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

data class SetEntry(
    var reps: Int,
    var weight: Double
)

data class RandomExerciseEntry(
    var exerciseName: String = "",
    val sets: MutableList<SetEntry>
)

class RandomExerciseAdapter(
    private val exercises: MutableList<RandomExerciseEntry>,
    private val onDeleteClick: (position: Int) -> Unit
) : RecyclerView.Adapter<RandomExerciseAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val exerciseNameInput: TextInputEditText = view.findViewById(R.id.exerciseNameInput)
        val setsContainer: LinearLayout = view.findViewById(R.id.setsContainer)
        val deleteButton: ImageView = view.findViewById(R.id.buttonDeleteExercise)
        val addSetButton: Button = view.findViewById(R.id.buttonAddSet)
        val deleteSetButton: Button = view.findViewById(R.id.buttonDeleteSet)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_random_exercise, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = exercises[position]
        holder.exerciseNameInput.setText(entry.exerciseName)

        holder.exerciseNameInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                    exercises[holder.adapterPosition].exerciseName = s.toString()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        holder.deleteButton.setOnClickListener {
            onDeleteClick(holder.adapterPosition)
        }

        fun refreshSetViews() {
            holder.setsContainer.removeAllViews()
            val inflater = LayoutInflater.from(holder.itemView.context)

            entry.sets.forEachIndexed { setIndex, setEntry ->
                val setView = inflater.inflate(R.layout.item_set_input, holder.setsContainer, false)
                val setNumberText = setView.findViewById<TextView>(R.id.setNumberTextView)
                val repsInput = setView.findViewById<TextInputEditText>(R.id.repsInput)
                val weightInput = setView.findViewById<TextInputEditText>(R.id.weightInput)

                setNumberText.text = "Set ${setIndex + 1}"
                repsInput.setText(if (setEntry.reps > 0) setEntry.reps.toString() else "")
                weightInput.setText(if (setEntry.weight > 0) setEntry.weight.toString() else "")

                repsInput.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                            entry.sets[setIndex].reps = s.toString().toIntOrNull() ?: 0
                        }
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })

                weightInput.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                            entry.sets[setIndex].weight = s.toString().toDoubleOrNull() ?: 0.0
                        }
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })
                holder.setsContainer.addView(setView)
            }
        }

        refreshSetViews()

        holder.addSetButton.setOnClickListener {
            if (holder.adapterPosition != RecyclerView.NO_POSITION) {
                entry.sets.add(SetEntry(0, 0.0))
                refreshSetViews()
            }
        }

        holder.deleteSetButton.setOnClickListener {
            if (holder.adapterPosition != RecyclerView.NO_POSITION && entry.sets.isNotEmpty()) {
                entry.sets.removeAt(entry.sets.size - 1)
                refreshSetViews()
            }
        }
    }

    override fun getItemCount() = exercises.size
}