package com.example.training // Your package name

import java.util.UUID

/**
 * A data class for creating a workout plan.
 */
data class ExerciseEntry(
    var id: String = UUID.randomUUID().toString(),
    var exerciseName: String,
    var sets: String,
    var reps: String
)

/**
 * Represents a single set performed by the user.
 */
data class SetLog(val reps: Int, val weight: Double)

/**
 * Represents all the sets logged for a single exercise within a session.
 */
data class ExerciseLog(val exerciseName: String, val sets: List<SetLog>)

/**
 * Represents one complete workout session. This is the main object for your history.
 */
data class WorkoutSession(
    val sessionId: String = UUID.randomUUID().toString(),
    val workoutDayName: String,
    val timestamp: Long,
    val exercises: List<ExerciseLog>,
    val notes: String // --- ADDED: The new field for workout notes ---
)