package com.example.training // Your package name

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat // This is the missing import
import androidx.core.view.updatePadding

/**
 * Adds padding to the top of a view to account for the system status bar.
 */
fun View.applyStatusBarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val statusBarInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.updatePadding(top = statusBarInsets.top)
        insets
    }
}