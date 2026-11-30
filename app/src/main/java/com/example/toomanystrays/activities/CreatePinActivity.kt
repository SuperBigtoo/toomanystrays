package com.example.toomanystrays.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.toomanystrays.MainScreen
import com.example.toomanystrays.R
import com.example.toomanystrays.adapter.StrayAdapter
import com.example.toomanystrays.models.StrayAnimal
import com.example.toomanystrays.repository.PinRepository
import com.example.toomanystrays.repository.UserRepository
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CreatePinActivity : AppCompatActivity() {

    companion object {
        @JvmField
        var newStrayObj: ArrayList<StrayAnimal> = ArrayList()
    }

    private lateinit var editNewPinName: EditText
    private lateinit var editNewPinDetails: EditText
    private lateinit var buttonCreatePinBack: FloatingActionButton
    private lateinit var buttonInsertStray: FloatingActionButton
    private lateinit var buttonInsertNewPin: FloatingActionButton
    private lateinit var listNewStray: RecyclerView

    private var acct: GoogleSignInAccount? = null
    private var body: String = ""
    private var lastLatitude: Double = 0.0
    private var lastLongitude: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_pin)
        Log.d("debug", "on Create")

        lastLatitude = intent.getDoubleExtra("last_latitude", 0.0)
        lastLongitude = intent.getDoubleExtra("last_longitude", 0.0)

        acct = GoogleSignIn.getLastSignedInAccount(this)
        listNewStray = findViewById(R.id.listInsertNewStray)

        editNewPinName = findViewById(R.id.editNewPinName)
        editNewPinDetails = findViewById(R.id.editNewPinDetails)

        buttonCreatePinBack = findViewById(R.id.buttonCreatePinBack)
        buttonInsertStray = findViewById(R.id.buttonInsertStray)
        buttonInsertNewPin = findViewById(R.id.buttonInsertNewPin)

        buttonCreatePinBack.setOnClickListener { fetchData(1) }

        buttonInsertStray.setOnClickListener {
            startActivity(Intent(this@CreatePinActivity, NewStrayActivity::class.java))
        }

        buttonInsertNewPin.setOnClickListener {
            if (newStrayObj.isEmpty()) {
                Toast.makeText(
                    this@CreatePinActivity,
                    "Please insert new Stray before putting the pin",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val calendar = Calendar.getInstance()
                val datetimeFormat = SimpleDateFormat("yyyy-MM-dd | HH:mm:ss", Locale.US)
                val formattedDateTime = datetimeFormat.format(calendar.time)

                body = JSONObject().apply {
                    put("pin_name", editNewPinName.text.toString())
                    put("details", editNewPinDetails.text.toString())
                    put("latitude", lastLatitude.toString())
                    put("longitude", lastLongitude.toString())
                    put("created_time", formattedDateTime)
                    put("user_id", UserRepository.getUser().id ?: "")
                }.toString()
                fetchData(2)
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                fetchData(1)
            }
        })
    }

    override fun onStart() {
        super.onStart()
        Log.d("debug", "on Start")
    }

    override fun onResume() {
        super.onResume()
        Log.d("debug", "on Resume")
        setArrayAdapter()
    }

    private fun setArrayAdapter() {
        listNewStray.layoutManager = LinearLayoutManager(this)
        listNewStray.adapter = StrayAdapter(applicationContext, newStrayObj)
    }

    private fun fetchData(c: Int) {
        Log.d("debug", "CreatePinActivity : Fetch Data Case : $c is Started")
        lifecycleScope.launch {
            val userId = UserRepository.getUser().id
            when (c) {
                1 -> {
                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    awaitAll(userJob, allPinsJob, userPinsJob)
                }
                2 -> {
                    val straysSnapshot = newStrayObj.toList()
                    PinRepository.postPin(body, userId ?: "", straysSnapshot)
                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    awaitAll(userJob, allPinsJob, userPinsJob)
                }
            }

            newStrayObj.clear()
            Log.d("debug", "CreatePinActivity : Fetch Data Case : $c is Finished")

            if (!isFinishing && !isDestroyed) {
                startActivity(Intent(this@CreatePinActivity, MainScreen::class.java))
                finish()
            }
        }
    }
}
