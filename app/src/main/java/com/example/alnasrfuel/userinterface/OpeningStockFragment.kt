package com.example.alnasrfuel.userinterface

import com.example.alnasrfuel.data.StockRecord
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
import androidx.navigation.fragment.findNavController
import com.example.alnasrfuel.R
import com.example.alnasrfuel.data.DateUtils
import com.example.alnasrfuel.data.FuelingDatabase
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

class OpeningStockFragment : Fragment() {

    private lateinit var openingStockInput: EditText
    private lateinit var saveButton: MaterialButton
    private lateinit var photoButton: MaterialButton
    private lateinit var ocrPreviewText: TextView
    private var currentPhotoPath: String? = null
    private var isVerified = false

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
        val view = inflater.inflate(R.layout.opening_stock_fragment, container, false)
        openingStockInput = view.findViewById(R.id.opening_stock_inputt)
        saveButton = view.findViewById(R.id.opening_stock_save_button)
        photoButton = view.findViewById(R.id.button_take_photoopening)
        ocrPreviewText = view.findViewById(R.id.opening_stock_ocr_preview)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val inputLayout = view.findViewById<TextInputLayout>(R.id.opening_stock_input_layout)
        openingStockInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                inputLayout.isHintEnabled = s.isNullOrEmpty()
                isVerified = false // reset verification if input changes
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
            Log.e("OpeningStockFragment", "Error creating image file", ex)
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
                    .map { it.value.toDoubleOrNull() }
                    .filterNotNull()
                    .toList()

                val userValue = openingStockInput.text.toString().trim().toDoubleOrNull()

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
                    openingStockInput.setText("")
                    currentPhotoPath = null
                    ocrPreviewText.text = "Detected value does not match input"
                    Toast.makeText(requireContext(),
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
                    Log.e("OpeningStockFragment", "OCR failed", it)
                    Toast.makeText(requireContext(), "Failed to read text from image.", Toast.LENGTH_SHORT).show()
                    callback(null)
                }
        } catch (e: Exception) {
            Log.e("OpeningStockFragment", "Error preparing image for OCR", e)
            callback(null)
        }
    }

    private fun validateAndSaveStock() {
        val inputText = openingStockInput.text.toString().trim()
      if (inputText.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter oepning stock", Toast.LENGTH_SHORT).show()
            return
        }

       if (currentPhotoPath == null || !isVerified) {
           Toast.makeText(requireContext(), "Please verify the photo before saving.", Toast.LENGTH_SHORT).show()
            return
       }


        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Opening Stock")
            .setMessage("You entered $inputText L. Confirm saving?")
            .setPositiveButton("Confirm") { _, _ ->
                saveToDatabase(inputText.toDouble())
            }
            .setNegativeButton("Cancel", null)
            .show()


    }

    private fun saveToDatabase(openingingStock: Double) {
        val currentDate = DateUtils.startOfDayMillis()
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val dao = FuelingDatabase.getDatabase(requireContext()).fuelingDao()
                val existingRecord = dao.getStockRecord(currentDate)
                val recordToSave = existingRecord?.copy(openingStockLiters = openingingStock)
                    ?: StockRecord(date = currentDate, openingStockLiters = openingingStock)
                dao.insertStockRecord(recordToSave)

                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Opening stock saved successfully!", Toast.LENGTH_SHORT).show()
                    openingStockInput.setText("")
                    ocrPreviewText.text = "Detected value will appear here"
                    currentPhotoPath = null
                    isVerified = false
                    findNavController().popBackStack()

                }
            } catch (e: Exception) {
                Log.e("OpeningingStockFragment", "Error saving closing stock", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to save stock. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
