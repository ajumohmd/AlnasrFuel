package com.example.alnasrfuel.userinterface

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.alnasrfuel.R
import com.example.alnasrfuel.data.FuelingDatabase
import com.example.alnasrfuel.data.StockRecord
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.button.MaterialButton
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

class ClosingStockFragment : Fragment() {

    private lateinit var closingStockInput: EditText
    private lateinit var saveButton: MaterialButton
    private lateinit var photoButton: MaterialButton
    private lateinit var ocrPreviewText: TextView
    private var currentPhotoPath: String? = null
    private var isVerified = false

    // ------------------ Utility: Start of Day ------------------
    private fun getStartOfDayMillis(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    // ------------------ Camera & Permission ------------------
    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) handleCapturedPhoto()
            else {
                currentPhotoPath = null
                Toast.makeText(requireContext(), "Photo capture cancelled or failed.", Toast.LENGTH_SHORT).show()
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
        val view = inflater.inflate(R.layout.closing_stock_fragment, container, false)
        closingStockInput = view.findViewById(R.id.closing_stock_input)
        saveButton = view.findViewById(R.id.closing_stock_save_button)
        photoButton = view.findViewById(R.id.button_take_photoclosing)
        ocrPreviewText = view.findViewById(R.id.closing_stock_ocr_preview)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val inputLayout = view.findViewById<TextInputLayout>(R.id.closing_stock_input_layout)
        closingStockInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                inputLayout.isHintEnabled = s.isNullOrEmpty()
                isVerified = false
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        photoButton.setOnClickListener { checkCameraPermissionAndLaunchCamera() }
        saveButton.setOnClickListener { validateAndSaveStock() }
    }

    private fun checkCameraPermissionAndLaunchCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) dispatchTakePictureIntent()
        else requestPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun dispatchTakePictureIntent() {
        val photoFile = try {
            createImageFile()
        } catch (ex: IOException) {
            Log.e("ClosingStockFragment", "Error creating image file", ex)
            Toast.makeText(requireContext(), "Error saving photo file.", Toast.LENGTH_SHORT).show()
            null
        }

        photoFile?.let {
            val photoUri: Uri = FileProvider.getUriForFile(
                requireContext(),
                "com.example.alnasrfuel.fileprovider",
                it
            )
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
            takePictureLauncher.launch(intent)
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir).apply {
            currentPhotoPath = absolutePath
        }
    }

    // ------------------ OCR ------------------
    private fun handleCapturedPhoto() {
        currentPhotoPath?.let { path ->
            extractTextFromImage(path) { extractedText ->
                if (extractedText.isNullOrBlank()) {
                    Toast.makeText(requireContext(), "No text detected in image.", Toast.LENGTH_SHORT).show()
                    isVerified = false
                    return@extractTextFromImage
                }

                val detectedNumbers = Regex("""\d+(\.\d+)?""")
                    .findAll(extractedText)
                    .mapNotNull { it.value.toDoubleOrNull() }
                    .toList()

                val userValue = closingStockInput.text.toString().trim().toDoubleOrNull()
                if (userValue == null) {
                    Toast.makeText(requireContext(), "Enter a valid number first.", Toast.LENGTH_SHORT).show()
                    isVerified = false
                    return@extractTextFromImage
                }

                isVerified = detectedNumbers.any { Math.abs(it - userValue) < 0.1 }

                if (isVerified) {
                    Toast.makeText(requireContext(), "Verified: Image matches input!", Toast.LENGTH_SHORT).show()
                    ocrPreviewText.text = userValue.toString()
                } else {
                    closingStockInput.setText("")
                    currentPhotoPath = null
                    ocrPreviewText.text = "Detected value does not match input"
                    Toast.makeText(
                        requireContext(),
                        "Captured image does not match your input.\nDetected: ${detectedNumbers.joinToString(", ")}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun extractTextFromImage(imagePath: String, callback: (String?) -> Unit) {
        try {
            val imageFile = File(imagePath)
            val image = InputImage.fromFilePath(requireContext(), Uri.fromFile(imageFile))
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { callback(it.text) }
                .addOnFailureListener {
                    Log.e("ClosingStockFragment", "OCR failed", it)
                    Toast.makeText(requireContext(), "Failed to read text from image.", Toast.LENGTH_SHORT).show()
                    callback(null)
                }
        } catch (e: Exception) {
            Log.e("ClosingStockFragment", "Error preparing image for OCR", e)
            callback(null)
        }
    }

    // ------------------ Validate & Save ------------------
    private fun validateAndSaveStock() {
        val inputText = closingStockInput.text.toString().trim()
        if (inputText.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter closing stock", Toast.LENGTH_SHORT).show()
            return
        }
        /*
if (currentPhotoPath == null || !isVerified) {
           Toast.makeText(requireContext(), "Please verify the photo before saving.", Toast.LENGTH_SHORT).show()
            return
        }

         */

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Closing Stock")
            .setMessage("You entered $inputText L. Confirm saving?")
            .setPositiveButton("Confirm") { _, _ ->
                saveToDatabase(inputText.toDouble())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveToDatabase(closingStock: Double) {
        val currentDate = getStartOfDayMillis()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val dao = FuelingDatabase.getDatabase(requireContext()).fuelingDao()
                val existingRecord: StockRecord? = dao.getStockRecord(currentDate)

                val recordToSave = existingRecord?.copy(closingStockLiters = closingStock)
                    ?: StockRecord(date = currentDate, closingStockLiters = closingStock)

                dao.insertStockRecord(recordToSave)

                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Closing stock saved successfully!", Toast.LENGTH_SHORT).show()
                    closingStockInput.setText("")
                    ocrPreviewText.text = "Detected value will appear here"
                    currentPhotoPath = null
                    isVerified = false
                }
            } catch (e: Exception) {
                Log.e("ClosingStockFragment", "Error saving closing stock", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to save stock. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
