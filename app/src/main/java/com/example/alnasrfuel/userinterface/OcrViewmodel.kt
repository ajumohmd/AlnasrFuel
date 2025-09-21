package com.example.alnasrfuel.userinterface

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.math.abs

class OcrViewmodel : ViewModel() {

    private val _ocrDetectedLiters = MutableLiveData<String>()
    val ocrDetectedLiters: LiveData<String> get() = _ocrDetectedLiters
    private val _isVerified = MutableLiveData<Boolean>()
    val isVerified: LiveData<Boolean> get() = _isVerified


    private val _ocrError = MutableLiveData<String>()
    val ocrError: LiveData<String> get() = _ocrError

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Process OCR from image file path and verify against user input
     */
    fun processOcrFromFile(context: Context, imagePath: String, userInput: Double?) {
        val file = File(imagePath)
        if (!file.exists() || userInput == null) {
            _ocrError.value = "Invalid file or user input"
            _ocrDetectedLiters.value = ""
            _isVerified.value = false
            return
        }

        try {
            val image = InputImage.fromFilePath(context, Uri.fromFile(file))
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val detectedText = visionText.text
                    // Extract all numbers
                    val detectedNumbers = Regex("""\d+(\.\d+)?""")
                        .findAll(detectedText)
                        .mapNotNull { it.value.toDoubleOrNull() }
                        .toList()

                    _ocrDetectedLiters.value = detectedNumbers.joinToString(", ")

                    // Verification against user input
                    _isVerified.value = detectedNumbers.any { abs(it - userInput) < 0.1 }
                }
                .addOnFailureListener { e ->
                    _ocrError.value = e.message ?: "OCR failed"
                    _ocrDetectedLiters.value = ""
                    _isVerified.value = false
                }
        } catch (e: Exception) {
            _ocrError.value = e.message ?: "Error reading image"
            _ocrDetectedLiters.value = ""
            _isVerified.value = false
        }
    }
}
