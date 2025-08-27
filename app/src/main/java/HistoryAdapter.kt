package com.example.training

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private var sessions: MutableList<WorkoutSession>,
    private val onItemClick: (WorkoutSession) -> Unit,
    private val onDeleteClick: (WorkoutSession) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.SessionViewHolder>() {

    class SessionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val workoutName: TextView = view.findViewById(R.id.textViewWorkoutName)
        val workoutDate: TextView = view.findViewById(R.id.textViewWorkoutDate)
        val deleteButton: ImageView = view.findViewById(R.id.buttonDeleteSession)
        val container: ConstraintLayout = view.findViewById(R.id.historyItemContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        val session = sessions[position]
        val dateFormat = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())

        holder.workoutName.text = session.workoutDayName
        holder.workoutDate.text = dateFormat.format(Date(session.timestamp))

        holder.container.setOnClickListener {
            onItemClick(session)
        }

        holder.deleteButton.setOnClickListener {
            onDeleteClick(session)
        }
    }

    override fun getItemCount() = sessions.size

    fun updateData(newSessions: List<WorkoutSession>) {
        val diffCallback = HistoryDiffCallback(this.sessions, newSessions)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        this.sessions.clear()
        this.sessions.addAll(newSessions)
        diffResult.dispatchUpdatesTo(this)
    }
}

class HistoryDiffCallback(
    private val oldList: List<WorkoutSession>,
    private val newList: List<WorkoutSession>
) : DiffUtil.Callback() {

    override fun getOldListSize(): Int = oldList.size
    override fun getNewListSize(): Int = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition].sessionId == newList[newItemPosition].sessionId
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }
}