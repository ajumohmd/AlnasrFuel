//================================================================================
// File: app/src/main/java/com/example/alnasrfuel/MainActivity.kt
// Description: The main activity for the app, hosting the navigation graph.
//================================================================================
package com.example.alnasrfuel

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * The main activity of the Alnasr Fuel app.
 * This activity acts as the host for the Navigation Component, managing all fragments.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sets the content view to the main layout which contains the NavHostFragment.
        // The NavHostFragment will then handle the display of the correct fragment (LoginFragment).
        setContentView(R.layout.activity_main)
    }
}
