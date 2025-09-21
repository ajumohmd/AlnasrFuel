//================================================================================
// File: app/src/main/java/com/alnasrfuel/userinterface/MainFragment.kt
// Description: The fragment for the main menu, handling navigation and back button behavior.
//================================================================================

package com.example.alnasrfuel.userinterface

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.alnasrfuel.R

/**
 * The MainFragment serves as the central hub for the application,
 * providing navigation to the different functional areas.
 *
 * This version also handles the back button press to prevent the user
 * from accidentally returning to the login page without logging out.
 */
class MainFragment : Fragment() {

    private val TAG = "MainFragment"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.main_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ---- Set up button navigation ----
        view.findViewById<Button>(R.id.button_opening_stock).setOnClickListener {
            findNavController().navigate(R.id.action_mainFragment_to_openingStockFragment)
        }
        view.findViewById<Button>(R.id.button_refuel).setOnClickListener {
            findNavController().navigate(R.id.action_mainFragment_to_refuelFragment)
        }
        view.findViewById<Button>(R.id.button_daily_data).setOnClickListener {
            findNavController().navigate(R.id.action_mainFragment_to_dailyDataFragment)
        }
        view.findViewById<Button>(R.id.button_closing_stock).setOnClickListener {
            findNavController().navigate(R.id.action_mainFragment_to_closingStockFragment)
        }

        // ---- Back Button Logic ----
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val navController = findNavController()

                Log.i(TAG, "Navigating back to login and clearing the stack...")

                // Clear the full back stack and navigate to login screen
                val navOptions = NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true) // clears all fragments including Main
                    .build()
                navController.navigate(R.id.loginFragment, null, navOptions)
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }
}
