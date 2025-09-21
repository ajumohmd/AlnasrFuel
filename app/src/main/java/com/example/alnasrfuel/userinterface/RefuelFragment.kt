package com.example.alnasrfuel.userinterface

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.alnasrfuel.R
import com.example.alnasrfuel.data.FuelingDatabase
import com.example.alnasrfuel.data.FuelingRecord
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class RefuelFragment : Fragment() {

    private lateinit var fuelTypeInput: MaterialAutoCompleteTextView
    private lateinit var vehicleIdInput: MaterialAutoCompleteTextView
    private lateinit var driverInput: MaterialAutoCompleteTextView
    private lateinit var vehicleTypeInput: MaterialAutoCompleteTextView
    private lateinit var litersInput: TextInputEditText
    private lateinit var destinationInput: MaterialAutoCompleteTextView
    private lateinit var odometerInput: TextInputEditText
    private lateinit var ocrButton: MaterialButton
    private lateinit var saveButton: MaterialButton
    private lateinit var ocrPreviewText: TextView

    private var currentPhotoPath: String? = null
    private var isVerified = false

    private val ocrViewModel: OcrViewmodel by viewModels()


    private val fuelTypes = listOf("Diesel", "Petrol")
    private val vehicleIds = listOf("TRUCK_01", "TRUCK_02", "EXCAVATOR_01")
    private val drivers = listOf("John Doe", "Jane Smith")
    private val destinations = listOf("Site A", "Site B", "Site C")
    private val vehicleTypes = listOf("Truck", "Excavator", "Bulldozer")

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) handleCapturedPhoto()
            else {
                currentPhotoPath = null
                Toast.makeText(requireContext(), "Photo capture cancelled.", Toast.LENGTH_SHORT).show()
            }
        }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) dispatchTakePictureIntent()
            else Toast.makeText(requireContext(), "Camera permission is required.", Toast.LENGTH_SHORT).show()
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.refuel_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fuelTypeInput = view.findViewById(R.id.fuel_type_dropdown)
        vehicleIdInput = view.findViewById(R.id.vehicle_id_dropdown)
        driverInput = view.findViewById(R.id.driver_dropdown)
        vehicleTypeInput = view.findViewById(R.id.vehicle_type_dropdown)
        litersInput = view.findViewById(R.id.liters_fueled_input)
        destinationInput = view.findViewById(R.id.destination_dropdown)
        odometerInput = view.findViewById(R.id.odometer_input)
        ocrButton = view.findViewById(R.id.ocr_button)
        saveButton = view.findViewById(R.id.refuel_save_button)
        ocrPreviewText = view.findViewById(R.id.ocr_preview_text)


        setupDropdowns()
        setupOCR()
        setupSaveButton()
    }

    private fun setupDropdowns() {
        fun setupAdapter(input: MaterialAutoCompleteTextView, list: List<String>) {
            val adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                list
            )
            input.setAdapter(adapter)
            input.setOnClickListener { input.showDropDown() }
            input.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) input.showDropDown() }
        }

        setupAdapter(fuelTypeInput, fuelTypes)
        setupAdapter(vehicleIdInput, vehicleIds)
        setupAdapter(driverInput, drivers)
        setupAdapter(vehicleTypeInput, vehicleTypes)
        setupAdapter(destinationInput, destinations)
    }

    private fun setupOCR() {
        ocrButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) dispatchTakePictureIntent()
            else requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun dispatchTakePictureIntent() {
        val photoFile = createImageFile() ?: return
        val photoUri = FileProvider.getUriForFile(
            requireContext(),
            "com.example.alnasrfuel.fileprovider",
            photoFile
        )
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
        takePictureLauncher.launch(intent)
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir).apply {
            currentPhotoPath = absolutePath
        }
    }

    private fun handleCapturedPhoto() {
        val userInput = litersInput.text?.toString()?.trim()

        if (userInput.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Please enter liters before capturing image", Toast.LENGTH_SHORT).show()
            return
        }

        currentPhotoPath?.let { path ->
            val image = InputImage.fromFilePath(requireContext(), Uri.fromFile(File(path)))
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val rawText = visionText.text
                    // Only numbers with dot as decimal
                    val detectedNumbers = Regex("""\d+(\.\d+)?""")
                        .findAll(rawText)
                        .map { it.value }
                        .toList()

                    // Find exact match with typed input
                    val matched = detectedNumbers.find { it == userInput }

                    if (matched != null) {
                        litersInput.setText(matched)
                        ocrPreviewText.text = "Detected: $matched ✔ Verified"
                        isVerified = true
                    } else {
                        // Show only "Not matching" instead of full OCR text
                        ocrPreviewText.text = "Not matching ❌"
                        isVerified = false
                        Toast.makeText(
                            requireContext(),
                            "Captured value does not match your input.\nDetected numbers: ${detectedNumbers.joinToString(", ")}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .addOnFailureListener { e ->
                    ocrPreviewText.text = "OCR failed"
                    isVerified = false
                    Toast.makeText(requireContext(), "OCR  4.17    failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }


    private fun setupSaveButton() {
        saveButton.setOnClickListener {
            val fuelType = fuelTypeInput.text.toString().trim()
            val vehicleId = vehicleIdInput.text.toString().trim()
            val driver = driverInput.text.toString().trim()
            val vehicleType = vehicleTypeInput.text.toString().trim()
            val liters = litersInput.text?.toString()?.trim()?.toDoubleOrNull()
            val destination = destinationInput.text.toString().trim()
            val odometer = odometerInput.text?.toString()?.trim()?.toDoubleOrNull()
            val ocrVerified = isVerified



            if (fuelType.isEmpty() || !fuelTypes.contains(fuelType)) {
                Toast.makeText(requireContext(), "Please select a valid fuel type", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (vehicleId.isEmpty() || !vehicleIds.contains(vehicleId)) {
                Toast.makeText(requireContext(), "Please select a valid Vehicle / Machine", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (driver.isEmpty() || !drivers.contains(driver)) {
                Toast.makeText(requireContext(), "Please select a valid driver", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (vehicleType.isEmpty() || !vehicleTypes.contains(vehicleType)) {
                Toast.makeText(requireContext(), "Please select a valid vehicle type", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (liters == null || liters <= 0.0) {
                Toast.makeText(requireContext(), "Enter valid liters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (destination.isEmpty()) {
                Toast.makeText(requireContext(), "Select a destination", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (odometer == null || odometer < 0) {
                Toast.makeText(requireContext(), "Enter valid odometer reading", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
           if (!ocrVerified) {
                Toast.makeText(requireContext(), "Please verify the fuel liters with OCR image first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val record = FuelingRecord(
                vehicleId = vehicleId,
                fuelType = fuelType,
                litersFueled = liters,
                odometerReading = odometer,
                destination = destination,
                vehicleType = vehicleType,
                driverName = driver,
                efficiencyKmPerLitre = null,
                timestamp = timestamp
            )

            lifecycleScope.launch(Dispatchers.IO) {
                FuelingDatabase.getDatabase(requireContext())
                    .fuelingDao()
                    .insertFuelingRecord(record)

                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Refuel record saved!", Toast.LENGTH_SHORT).show()
                    fuelTypeInput.setText("")
                    vehicleIdInput.setText("")
                    driverInput.setText("")
                    vehicleTypeInput.setText("")
                    litersInput.setText("")
                    destinationInput.setText("")
                    odometerInput.setText("")
                    ocrPreviewText.text = "Detected value will appear here"
                    currentPhotoPath = null
                    isVerified = false
                }
            }
        }
    }
}
