package com.example.training

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class HistoryActivity : AppCompatActivity() {

    private lateinit var allSessions: MutableList<WorkoutSession>
    private lateinit var historyAdapter: HistoryAdapter
    private val HISTORY_KEY = "workout_history"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val searchEditText: EditText = findViewById(R.id.searchEditText)
        val historyRecyclerView: RecyclerView = findViewById(R.id.historyRecyclerView)

        allSessions = loadWorkoutHistory().sortedByDescending { it.timestamp }.toMutableList()

        historyAdapter = HistoryAdapter(allSessions,
            onItemClick = { selectedSession ->
                val intent = Intent(this, SessionDetailActivity::class.java)
                intent.putExtra("SESSION_ID", selectedSession.sessionId)
                startActivity(intent)
            },
            onDeleteClick = { selectedSession ->
                showDeleteHistoryConfirmation(selectedSession)
            }
        )

        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyRecyclerView.adapter = historyAdapter

        searchEditText.addTextChangedListener { text ->
            val query = text.toString().lowercase()
            val filteredList = allSessions.filter { session ->
                session.workoutDayName.lowercase().contains(query) ||
                        session.exercises.any { it.exerciseName.lowercase().contains(query) }
            }
            historyAdapter.updateData(filteredList)
        }
    }

    private fun showDeleteHistoryConfirmation(session: WorkoutSession) {
        AlertDialog.Builder(this)
            .setTitle("Delete History")
            .setMessage("Are you sure you want to delete this workout session from ${session.workoutDayName}?")
            .setPositiveButton("Delete") { _, _ ->
                deleteHistorySession(session)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteHistorySession(sessionToDelete: WorkoutSession) {
        val position = allSessions.indexOf(sessionToDelete)
        if (position != -1) {
            allSessions.removeAt(position)
            saveWorkoutHistory(allSessions)
            historyAdapter.updateData(allSessions) // Refresh the list
            Toast.makeText(this, "Workout history deleted.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveWorkoutHistory(sessions: List<WorkoutSession>) {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val gson = Gson()
        val updatedHistoryJson = gson.toJson(sessions)
        editor.putString(HISTORY_KEY, updatedHistoryJson)
        editor.apply()
    }

    private fun loadWorkoutHistory(): MutableList<WorkoutSession> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString(HISTORY_KEY, "[]")
        val historyType = object : TypeToken<MutableList<WorkoutSession>>() {}.type
        return gson.fromJson(historyJson, historyType)
    }
}