package com.example.training

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ProgressChartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress_chart)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        toolbar.applyStatusBarInsets()
        setSupportActionBar(toolbar)

        val exerciseName = intent.getStringExtra("EXERCISE_NAME") ?: "Exercise"
        val repCount = intent.getIntExtra("REP_COUNT", 5)
        supportActionBar?.title = "Max Weight for $repCount Reps"
        supportActionBar?.subtitle = exerciseName

        val chart: LineChart = findViewById(R.id.progressChart)
        val history = loadWorkoutHistory()
        val chartData = prepareChartData(exerciseName, repCount, history)

        if (chartData.isEmpty()) {
            showNoDataDialog()
            return
        }

        setupChart(chart, chartData)
    }

    private fun prepareChartData(exerciseName: String, repCount: Int, history: List<WorkoutSession>): List<Entry> {
        val dataPoints = mutableMapOf<Long, Float>()
        val oneDayInMillis = TimeUnit.DAYS.toMillis(1)

        history.forEach { session ->
            session.exercises.find { it.exerciseName.equals(exerciseName, ignoreCase = true) }?.let { exerciseLog ->
                val maxWeightForReps = exerciseLog.sets
                    .filter { it.reps == repCount }
                    .maxByOrNull { it.weight }
                    ?.weight

                if (maxWeightForReps != null && maxWeightForReps > 0) {
                    val dayTimestamp = session.timestamp / oneDayInMillis // Group by day
                    val currentMaxWeight = dataPoints[dayTimestamp] ?: 0f
                    if (maxWeightForReps.toFloat() > currentMaxWeight) {
                        dataPoints[dayTimestamp] = maxWeightForReps.toFloat()
                    }
                }
            }
        }
        return dataPoints.entries
            .sortedBy { it.key }
            .map { Entry(it.key.toFloat(), it.value) }
    }

    private fun setupChart(chart: LineChart, entries: List<Entry>) {
        val dataSet = LineDataSet(entries, "Max Weight (kg)").apply {
            color = Color.WHITE
            valueTextColor = Color.WHITE
            valueTextSize = 12f
            setCircleColor(Color.WHITE)
            circleHoleColor = Color.WHITE
            lineWidth = 2f
        }

        chart.data = LineData(dataSet)
        chart.description.isEnabled = false
        chart.legend.textColor = Color.WHITE

        // Format X-axis to show dates
        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            textColor = Color.WHITE
            valueFormatter = object : ValueFormatter() {
                private val format = SimpleDateFormat("dd MMM", Locale.getDefault())
                override fun getFormattedValue(value: Float): String {
                    return format.format(Date(value.toLong() * TimeUnit.DAYS.toMillis(1)))
                }
            }
        }
        chart.axisLeft.textColor = Color.WHITE
        chart.axisRight.isEnabled = false
        chart.invalidate() // Refresh the chart
    }

    private fun showNoDataDialog() {
        AlertDialog.Builder(this)
            .setTitle("No Data Found")
            .setMessage("There is no history of you performing '$intent.getStringExtra(\"EXERCISE_NAME\")' for the selected number of reps.")
            .setPositiveButton("OK") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun loadWorkoutHistory(): List<WorkoutSession> {
        val sharedPreferences = getSharedPreferences("WorkoutPrefs", Context.MODE_PRIVATE)
        val gson = Gson()
        val historyJson = sharedPreferences.getString("workout_history", "[]")
        val historyType = object : TypeToken<List<WorkoutSession>>() {}.type
        return gson.fromJson(historyJson, historyType)
    }
}