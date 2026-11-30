package com.example.toomanystrays.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.toomanystrays.MainScreen
import com.example.toomanystrays.R
import com.example.toomanystrays.models.Pin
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

class MyPinsListActivity : AppCompatActivity() {

    private lateinit var myPinList: ListView
    private var myPinID: ArrayList<Int> = ArrayList()
    private var myPinName: ArrayList<String> = ArrayList()
    private var myPinsObj: ArrayList<Pin> = ArrayList()
    private var acct: GoogleSignInAccount? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mypin_list)

        myPinList = findViewById(R.id.listPin)
        acct = GoogleSignIn.getLastSignedInAccount(this)

        val buttonBack = findViewById<FloatingActionButton>(R.id.button_mypinBack)
        buttonBack.setOnClickListener { fetchData(2, 0) }

        myPinList.setOnItemClickListener { _, _, position, _ ->
            Log.d(
                "debug",
                "position : $position | id : ${myPinID[position]} | pin_name :${myPinName[position]}"
            )
            fetchData(1, myPinID[position])
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                fetchData(2, 0)
            }
        })
    }

    override fun onResume() {
        super.onResume()
        myPinsObj = PinRepository.getMyPin()
        initialData()
    }

    private fun initialData() {
        myPinID = ArrayList()
        myPinName = ArrayList()
        setMyPinArrayList()

        val arrayAdapter = ArrayAdapter(
            this@MyPinsListActivity,
            R.layout.pin_list_item,
            R.id.pinItem,
            myPinName
        )
        myPinList.adapter = arrayAdapter
    }

    private fun setMyPinArrayList() {
        for (pin in myPinsObj) {
            myPinID.add(pin.id)
            myPinName.add(pin.pin_name)
        }
    }

    private fun fetchData(c: Int, pinId: Int) {
        Log.d("debug", "MyPinsListActivity : Fetch Data Case : $c is Started")
        lifecycleScope.launch {
            when (c) {
                1 -> {
                    val catJob = async { CategoryRepository.fetchCategories() }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val strayJob = async { StrayRepository.fetchStraysByPin(pinId) }
                    val commentJob = async { CommentRepository.fetchCommentsByPin(pinId) }
                    awaitAll(catJob, allPinsJob, strayJob, commentJob)
                }
                2 -> {
                    val userId = UserRepository.getUser().id
                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    awaitAll(userJob, allPinsJob, userPinsJob)
                }
            }

            Log.d("debug", "MyPinsListActivity : Fetch Data Case : $c is Finished")
            if (isFinishing || isDestroyed) return@launch

            when (c) {
                1 -> {
                    val intentCase1 = Intent(this@MyPinsListActivity, PinDetailsActivity::class.java).apply {
                        putExtra("pinID", pinId)
                        putExtra("access_from", "MyPinsListActivity")
                    }
                    startActivity(intentCase1)
                }
                2 -> {
                    startActivity(Intent(this@MyPinsListActivity, MainScreen::class.java))
                    finish()
                }
            }
        }
    }
}
