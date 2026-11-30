package com.example.toomanystrays.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.toomanystrays.MainScreen
import com.example.toomanystrays.R
import com.example.toomanystrays.repository.PinRepository
import com.example.toomanystrays.repository.UserRepository
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
class SignIn_Activity : AppCompatActivity() {

    private lateinit var gso: GoogleSignInOptions
    private lateinit var gsc: GoogleSignInClient
    private var acct: GoogleSignInAccount? = null

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val signedInAcct = task.getResult(ApiException::class.java)
            if (signedInAcct == null) {
                Toast.makeText(applicationContext, "Sign-in failed. Please try again.", Toast.LENGTH_LONG).show()
                return@registerForActivityResult
            }
            acct = signedInAcct
            lifecycleScope.launch {
                UserRepository.checkSignIn(signedInAcct)
                navigateToMainScreen()
            }
        } catch (e: ApiException) {
            Toast.makeText(applicationContext, "Sign-in failed. Please try again.", Toast.LENGTH_LONG).show()
            Log.d("debug", "StatusCode: ${e.statusCode}")
            Log.d("debug", "Message: ${e.message}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signin)

        val logo = findViewById<ShapeableImageView>(R.id.imageLogo)
        logo.setBackgroundResource(R.drawable.logo_wakeup)

        val googleSignin = findViewById<FloatingActionButton>(R.id.buttonSignin)

        gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        gsc = GoogleSignIn.getClient(this, gso)
        acct = GoogleSignIn.getLastSignedInAccount(this)
        if (acct != null) {
            navigateToMainScreen()
        }

        googleSignin.setOnClickListener { signIn() }
    }

    private fun signIn() {
        signInLauncher.launch(gsc.signInIntent)
    }

    private fun navigateToMainScreen() {
        val currentAcct = acct ?: return
        Log.d("debug", "SignInActivity : Fetch Data At UserID : ${currentAcct.id} is Started")

        lifecycleScope.launch {
            val userDeferred = async { UserRepository.fetchDataUser(currentAcct) }
            val pinsDeferred = async { PinRepository.fetchAllPins() }
            awaitAll(userDeferred, pinsDeferred)

            Log.d("debug", "SignInActivity : Fetch Data At UserID : ${currentAcct.id} is Finished")
            if (!isFinishing && !isDestroyed) {
                startActivity(Intent(this@SignIn_Activity, MainScreen::class.java))
                finish()
            }
        }
    }
}
