package com.example.training

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView

class WorkoutDayAdapter(
    private val workoutDays: List<String>,
    private val onItemClick: (String) -> Unit,
    private val onDeleteClick: (String) -> Unit // Changed from onItemLongClick
) : RecyclerView.Adapter<WorkoutDayAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTextView: TextView = view.findViewById(R.id.textViewWorkoutDayName)
        val deleteButton: ImageView = view.findViewById(R.id.buttonDeleteWorkout)
        val container: ConstraintLayout = view.findViewById(R.id.workoutDayContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout_day, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val dayName = workoutDays[position]
        holder.nameTextView.text = dayName

        // Handle normal click on the whole item
        holder.container.setOnClickListener {
            onItemClick(dayName)
        }

        // Handle click on the bin icon
        holder.deleteButton.setOnClickListener {
            onDeleteClick(dayName)
        }
    }

    override fun getItemCount() = workoutDays.size
}