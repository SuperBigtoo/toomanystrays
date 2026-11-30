package com.example.toomanystrays.activities

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.toomanystrays.R
import com.example.toomanystrays.activities.CreatePinActivity.Companion.newStrayObj
import com.example.toomanystrays.models.StrayAnimal
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

class NewStrayActivity : AppCompatActivity() {

    private var radioButton: RadioButton? = null
    private lateinit var editNewStrayName: EditText
    private lateinit var editNewStrayDetails: EditText
    private lateinit var imageView: ShapeableImageView
    private var bitmap: Bitmap? = null
    private var newStrayAnimal = StrayAnimal(0, null, null, null, 0, 0)

    private val selectImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                try {
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        bitmap = BitmapFactory.decodeStream(inputStream)
                        imageView.setImageBitmap(bitmap)
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_stray)

        newStrayAnimal = StrayAnimal(0, null, null, null, 0, 0)

        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            radioButton = findViewById(checkedId)
            if (checkedId == R.id.radio_button_1) {
                newStrayAnimal.category_id = 1
            } else if (checkedId == R.id.radio_button_2) {
                newStrayAnimal.category_id = 2
            }
        }

        editNewStrayName = findViewById(R.id.editNewStrayName)
        editNewStrayDetails = findViewById(R.id.editNewStrayDetails)

        imageView = findViewById(R.id.imageNewStray)
        imageView.setBackgroundResource(R.drawable.insert_pic)

        val buttonInsertStrayBack = findViewById<FloatingActionButton>(R.id.buttonInsertStrayBack)
        val buttonInsertNewStray = findViewById<FloatingActionButton>(R.id.buttonInsertNewStray)

        buttonInsertStrayBack.setOnClickListener { finish() }
        buttonInsertNewStray.setOnClickListener { insertStray() }

        imageView.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }
    }

    private fun insertStray() {
        if (newStrayAnimal.category_id != 0) {
            val newStrayName = editNewStrayName.text.toString()
            val newStrayDetails = editNewStrayDetails.text.toString()

            newStrayAnimal.stray_name = newStrayName
            newStrayAnimal.details = newStrayDetails

            val currentBitmap = bitmap
            if (currentBitmap != null) {
                lifecycleScope.launch {
                    val base64Image = withContext(Dispatchers.IO) {
                        val byteArrayOutputStream = ByteArrayOutputStream()
                        currentBitmap.compress(Bitmap.CompressFormat.JPEG, 60, byteArrayOutputStream)
                        val bytes = byteArrayOutputStream.toByteArray()
                        Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                    Log.d("Bytes Image", " Bytes : \n$base64Image")
                    newStrayAnimal.image_url = base64Image
                    newStrayObj.add(newStrayAnimal)
                    finish()
                }
            } else {
                newStrayObj.add(newStrayAnimal)
                finish()
            }
        } else {
            Toast.makeText(
                this@NewStrayActivity,
                "Please Select Category Stray Tag Before Ya Press Insert",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
