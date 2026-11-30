package com.example.toomanystrays.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.toomanystrays.MainScreen
import com.example.toomanystrays.R
import com.example.toomanystrays.adapter.CommentAdapter
import com.example.toomanystrays.adapter.StrayAdapter
import com.example.toomanystrays.models.Comment
import com.example.toomanystrays.models.Pin
import com.example.toomanystrays.models.StrayAnimal
import com.example.toomanystrays.repository.CategoryRepository
import com.example.toomanystrays.repository.CommentRepository
import com.example.toomanystrays.repository.PinRepository
import com.example.toomanystrays.repository.StrayRepository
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

class PinDetailsActivity : AppCompatActivity() {

    private var pinObj: Pin = Pin()
    private var strayObj: ArrayList<StrayAnimal> = ArrayList()
    private var commentObj: ArrayList<Comment> = ArrayList()
    private var body: String = ""

    private var acct: GoogleSignInAccount? = null

    lateinit var buttonDeletePin: FloatingActionButton
    lateinit var buttonGotoPin: FloatingActionButton
    lateinit var buttonBack: FloatingActionButton
    lateinit var buttonSendComment: FloatingActionButton
    lateinit var buttonSaveDetails: FloatingActionButton
    private lateinit var tagStrayList: RecyclerView
    private lateinit var commentList: RecyclerView
    private lateinit var textPinName: EditText
    private lateinit var editTextPinDetails: EditText
    private lateinit var editTextComment: EditText

    private var pinId: Int = 0
    private var accessFrom: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_details)

        pinId = intent.getIntExtra("pinID", 0)
        accessFrom = intent.getStringExtra("access_from")

        acct = GoogleSignIn.getLastSignedInAccount(this)
        findDataObjAt(pinId)

        tagStrayList = findViewById(R.id.listStray)
        commentList = findViewById(R.id.listComment)

        textPinName = findViewById(R.id.textPinName)
        textPinName.setText(pinObj.pin_name)
        editTextPinDetails = findViewById(R.id.textPinDetails)
        editTextPinDetails.setText(pinObj.details)
        editTextComment = findViewById(R.id.editComment)

        val textPinLatitude = findViewById<TextView>(R.id.textPinLatitude)
        textPinLatitude.text = pinObj.latitude.toString()
        val textPinLongitude = findViewById<TextView>(R.id.textPinLongitude)
        textPinLongitude.text = pinObj.longitude.toString()
        val textPinDateCreated = findViewById<TextView>(R.id.textPinDateCreated)
        textPinDateCreated.text = pinObj.created_time

        buttonDeletePin = findViewById(R.id.buttonDeletePin)
        buttonGotoPin = findViewById(R.id.buttonGotoLocation)
        buttonBack = findViewById(R.id.buttonPinDetailsBack)
        buttonSendComment = findViewById(R.id.buttonSendComment)
        buttonSaveDetails = findViewById(R.id.buttonSaveDetails)

        buttonDeletePin.setOnClickListener { fetchData(1) }

        buttonGotoPin.setOnClickListener {
            val gotoIntent = Intent(this@PinDetailsActivity, MainScreen::class.java).apply {
                putExtra("pin_latitude", pinObj.latitude)
                putExtra("pin_longitude", pinObj.longitude)
                putExtra("Go_to_Location_Pin", true)
            }
            startActivity(gotoIntent)
            finish()
        }

        buttonBack.setOnClickListener { fetchData(2) }

        buttonSendComment.setOnClickListener {
            val commentText = editTextComment.text.toString()
            if (commentText.isNotEmpty()) {
                val calendar = Calendar.getInstance()
                val datetimeFormat = SimpleDateFormat("yyyy-MM-dd | HH:mm:ss", Locale.US)
                val formattedDateTime = datetimeFormat.format(calendar.time)
                body = JSONObject().apply {
                    put("text", commentText)
                    put("created_time", formattedDateTime)
                    put("pin_id", pinObj.id.toString())
                    put("username", UserRepository.getUser().username ?: "")
                    put("user_id", UserRepository.getUser().id ?: "")
                }.toString()
                fetchData(4)
            } else {
                Toast.makeText(this@PinDetailsActivity, "No Text Comment to Send", Toast.LENGTH_SHORT).show()
            }
        }

        buttonSaveDetails.setOnClickListener {
            body = JSONObject().apply {
                put("pin_name", textPinName.text.toString())
                put("details", editTextPinDetails.text.toString())
            }.toString()
            fetchData(3)
        }

        val currentUserId = UserRepository.getUser().id
        if (currentUserId != null && currentUserId == pinObj.user_id) {
            buttonDeletePin.show()
            editTextPinDetails.isEnabled = true
            textPinName.isEnabled = true
            buttonSaveDetails.show()
        } else {
            buttonDeletePin.hide()
            editTextPinDetails.isEnabled = false
            textPinName.isEnabled = false
            buttonSaveDetails.hide()
        }

        setArrayAdapter()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                fetchData(2)
            }
        })
    }

    private fun setArrayAdapter() {
        tagStrayList.layoutManager = LinearLayoutManager(this)
        tagStrayList.adapter = StrayAdapter(applicationContext, strayObj)

        commentList.layoutManager = LinearLayoutManager(this)
        commentList.adapter = CommentAdapter(applicationContext, commentObj)
    }

    private fun findDataObjAt(pinId: Int) {
        for (pin in PinRepository.getPinAll()) {
            if (pin.id == pinId) {
                Log.d("debug", "Found PinObj at Pin ID = $pinId")
                pinObj = pin
                break
            }
        }

        Log.d("debug", "Adding strayObj at Pin ID = $pinId")
        var count = 1
        for (stray in StrayRepository.getStrayObj()) {
            if (stray.pin_id == pinId) {
                strayObj.add(stray)
                Log.d("debug", "Adding $count strayObj")
                count++
            }
        }

        Log.d("debug", "Adding commentObj at Pin ID = $pinId")
        count = 1
        for (comment in CommentRepository.getCommentObj()) {
            if (comment.pin_id == pinId) {
                commentObj.add(comment)
                Log.d("debug", "Adding $count commentObj")
                count++
            }
        }
    }

    private fun fetchData(c: Int) {
        Log.d("debug", "PinDetailsActivity : Fetch Data Case : $c is Started")
        lifecycleScope.launch {
            val userId = UserRepository.getUser().id
            when (c) {
                1 -> {
                    val strayDeletes = strayObj.map { stray ->
                        async { StrayRepository.deleteStrayById(stray.id) }
                    }
                    val commentDeletes = commentObj.map { comment ->
                        async { CommentRepository.deleteCommentById(comment.id) }
                    }
                    (strayDeletes + commentDeletes).awaitAll()
                    PinRepository.deletePinById(pinObj.id)

                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    awaitAll(userJob, allPinsJob, userPinsJob)
                }
                2 -> {
                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    awaitAll(userJob, allPinsJob, userPinsJob)
                }
                3 -> {
                    PinRepository.updatePinById(body, pinObj.id)
                    val catJob = async { CategoryRepository.fetchCategories() }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val strayJob = async { StrayRepository.fetchStraysByPin(pinObj.id) }
                    val commentJob = async { CommentRepository.fetchCommentsByPin(pinObj.id) }
                    awaitAll(catJob, allPinsJob, strayJob, commentJob)
                }
                4 -> {
                    CommentRepository.postComment(body, pinObj.id, userId ?: "")
                    val catJob = async { CategoryRepository.fetchCategories() }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val strayJob = async { StrayRepository.fetchStraysByPin(pinObj.id) }
                    val commentJob = async { CommentRepository.fetchCommentsByPin(pinObj.id) }
                    awaitAll(catJob, allPinsJob, strayJob, commentJob)
                }
            }

            Log.d("debug", "PinDetailsActivity : Fetch Data Case : $c is Finished")
            if (isFinishing || isDestroyed) return@launch

            when (c) {
                1, 2 -> {
                    if (accessFrom == "MainScreen") {
                        Log.d("debug", "PinDetailsActivity ---> MainScreen")
                        startActivity(Intent(this@PinDetailsActivity, MainScreen::class.java))
                    } else {
                        Log.d("debug", "PinDetailsActivity ---> MyPinsListActivity")
                    }
                    finish()
                }
                3, 4 -> {
                    startActivity(intent)
                }
            }
        }
    }
}
