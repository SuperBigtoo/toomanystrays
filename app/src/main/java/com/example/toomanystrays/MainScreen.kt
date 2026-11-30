package com.example.toomanystrays

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.toomanystrays.activities.CreatePinActivity
import com.example.toomanystrays.activities.MyPinsListActivity
import com.example.toomanystrays.activities.PinDetailsActivity
import com.example.toomanystrays.activities.SignIn_Activity
import com.example.toomanystrays.models.Pin
import com.example.toomanystrays.repository.CategoryRepository
import com.example.toomanystrays.repository.CommentRepository
import com.example.toomanystrays.repository.NetworkClient
import com.example.toomanystrays.repository.PinRepository
import com.example.toomanystrays.repository.StrayRepository
import com.example.toomanystrays.repository.UserRepository
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
class MainScreen : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 44
    }

    private lateinit var gso: GoogleSignInOptions
    private lateinit var gsc: GoogleSignInClient
    private var acct: GoogleSignInAccount? = null
    private var mMap: GoogleMap? = null
    private var lastSelectedMarker: Marker? = null
    private lateinit var markersAndPins: HashMap<String, Pin>

    private lateinit var mapFragment: SupportMapFragment
    private lateinit var client: FusedLocationProviderClient
    private var locationCancellationTokenSource: CancellationTokenSource? = null
    private lateinit var textUsername: TextView
    private lateinit var layoutProfile: LinearLayout
    private var gotoLatitude: Double = 0.0
    private var gotoLongitude: Double = 0.0
    private var lastLatitude: Double = 0.0
    private var lastLongitude: Double = 0.0
    private var mapLayerOpt: Int = 0
    private var initial: Boolean = false
    private var isGotoLocation: Boolean = false
    private var addingMarker: Boolean = true
    private var allPinsObj: ArrayList<Pin> = ArrayList()
    private var pinAt: Pin? = null

    lateinit var buttonSignout: FloatingActionButton
    lateinit var buttonCreatePin: FloatingActionButton
    lateinit var buttonCancelPin: FloatingActionButton
    lateinit var buttonListPin: FloatingActionButton
    lateinit var buttonChangeLayer: FloatingActionButton
    lateinit var buttonViewPinDetails: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("debug", "On Create")
        setContentView(R.layout.activity_main_screen)

        gotoLatitude = intent.getDoubleExtra("pin_latitude", 0.0)
        gotoLongitude = intent.getDoubleExtra("pin_longitude", 0.0)
        isGotoLocation = intent.getBooleanExtra("Go_to_Location_Pin", false)

        textUsername = findViewById(R.id.textUsername)
        layoutProfile = findViewById(R.id.layoutProfile)

        buttonSignout = findViewById(R.id.buttonSignOut)
        buttonChangeLayer = findViewById(R.id.buttonChangeLayer)
        buttonCreatePin = findViewById(R.id.buttonCreate_Pin)
        buttonCancelPin = findViewById(R.id.buttonCancel_Pin)
        buttonListPin = findViewById(R.id.buttonListPin)
        buttonViewPinDetails = findViewById(R.id.buttonViewPinDetails)

        gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        gsc = GoogleSignIn.getClient(this, gso)
        acct = GoogleSignIn.getLastSignedInAccount(this)

        initial = true
        setImageProfile()
        textUsername.text = UserRepository.getUser().username
        allPinsObj = PinRepository.getPinAll()
        markersAndPins = HashMap()

        client = LocationServices.getFusedLocationProviderClient(this)
        mapFragment = supportFragmentManager.findFragmentById(R.id.map_View) as SupportMapFragment
        mapFragment.getMapAsync(this)

        layoutProfile.setOnClickListener {
            Log.d("debug", "Profile Cilcked")
        }

        buttonSignout.setOnClickListener { signOut() }

        buttonCreatePin.setOnClickListener {
            val marker = lastSelectedMarker ?: return@setOnClickListener
            lastLatitude = marker.position.latitude
            lastLongitude = marker.position.longitude
            fetchData(1)
        }

        buttonCancelPin.setOnClickListener {
            addingMarker = true
            lastSelectedMarker = null
            displayAllPins(markersAndPins)
            buttonCreatePin.hide()
            buttonCancelPin.hide()
            buttonListPin.show()
            buttonSignout.show()
        }

        buttonChangeLayer.setOnClickListener {
            mapFragment.getMapAsync { googleMap ->
                when (mapLayerOpt) {
                    0 -> {
                        mapLayerOpt = 1
                        googleMap.mapType = GoogleMap.MAP_TYPE_SATELLITE
                    }
                    1 -> {
                        mapLayerOpt = 2
                        googleMap.mapType = GoogleMap.MAP_TYPE_HYBRID
                    }
                    2 -> {
                        mapLayerOpt = 0
                        googleMap.mapType = GoogleMap.MAP_TYPE_NORMAL
                    }
                }
            }
        }

        buttonListPin.setOnClickListener { fetchData(2) }

        buttonViewPinDetails.setOnClickListener {
            if (pinAt != null) {
                fetchData(4)
            }
        }

        buttonCreatePin.show()
        buttonCancelPin.show()
        buttonListPin.show()
        buttonSignout.show()
        buttonViewPinDetails.show()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    override fun onStart() {
        super.onStart()
        Log.d("debug", "On Start")
    }

    override fun onResume() {
        super.onResume()
        Log.d("debug", "On Resume")
    }

    override fun onPause() {
        super.onPause()
        Log.d("debug", "On Pause")
        if (!initial && !isFinishing) {
            fetchData(5)
        } else {
            initial = false
        }
    }

    override fun onStop() {
        super.onStop()
        Log.d("debug", "On Stop")
        locationCancellationTokenSource?.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        locationCancellationTokenSource?.cancel()
    }

    private fun fetchData(c: Int) {
        Log.d("debug", "MainScreen : Fetch Data Case : $c is Started")
        lifecycleScope.launch {
            when (c) {
                0 -> {
                    finish()
                    return@launch
                }
                1, 5 -> {
                    val userId = UserRepository.getUser().id
                    val userJob = async { UserRepository.fetchDataUser(acct) }
                    val catJob = async { CategoryRepository.fetchCategories() }
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    awaitAll(userJob, catJob, userPinsJob, allPinsJob)
                    if (c == 5) {
                        markersAndPins.clear()
                    }
                }
                2 -> {
                    val userId = UserRepository.getUser().id
                    val userPinsJob = async { if (userId != null) PinRepository.fetchUserPins(userId) }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    awaitAll(userPinsJob, allPinsJob)
                }
                3 -> {
                    PinRepository.fetchAllPins()
                    markersAndPins.clear()
                }
                4 -> {
                    val targetPin = pinAt ?: return@launch
                    val catJob = async { CategoryRepository.fetchCategories() }
                    val allPinsJob = async { PinRepository.fetchAllPins() }
                    val strayJob = async { StrayRepository.fetchStraysByPin(targetPin.id) }
                    val commentJob = async { CommentRepository.fetchCommentsByPin(targetPin.id) }
                    awaitAll(catJob, allPinsJob, strayJob, commentJob)
                }
            }

            if (isFinishing || isDestroyed) return@launch

            setImageProfile()
            textUsername.text = UserRepository.getUser().username
            allPinsObj = PinRepository.getPinAll()
            Log.d("debug", "MainScreen : Fetch Data Case : $c is Finished")

            when (c) {
                1 -> {
                    val intentCase1 = Intent(this@MainScreen, CreatePinActivity::class.java).apply {
                        putExtra("last_latitude", lastLatitude)
                        putExtra("last_longitude", lastLongitude)
                    }
                    lastSelectedMarker = null
                    startActivity(intentCase1)
                    finish()
                }
                2 -> {
                    startActivity(Intent(this@MainScreen, MyPinsListActivity::class.java))
                    finish()
                }
                4 -> {
                    val targetPin = pinAt ?: return@launch
                    val intentCase4 = Intent(this@MainScreen, PinDetailsActivity::class.java).apply {
                        Log.d("debug", "putExtra pin_id : ${targetPin.id}")
                        putExtra("pinID", targetPin.id)
                        putExtra("access_from", "MainScreen")
                    }
                    startActivity(intentCase4)
                    finish()
                }
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        buttonCreatePin.hide()
        buttonCancelPin.hide()
        buttonViewPinDetails.hide()

        displayAllPins(markersAndPins)

        googleMap.setOnMarkerClickListener { marker ->
            if (lastSelectedMarker == null) {
                val clickedPin = markersAndPins[marker.id]
                if (clickedPin != null) {
                    pinAt = clickedPin
                    Log.d("debug marker", "Marker at : ${clickedPin.pin_name} | ID : ${clickedPin.id}")
                    buttonViewPinDetails.show()
                }
            } else {
                buttonCreatePin.show()
                buttonCancelPin.show()
                buttonViewPinDetails.hide()
                Log.d("debug marker", "Marker at : ${marker.title}")
            }
            false
        }

        googleMap.setOnMapClickListener { point ->
            if (addingMarker) {
                addingMarker = false
                googleMap.clear()
                lastSelectedMarker = googleMap.addMarker(MarkerOptions().position(point).title("Selected Point"))

                fetchData(3)

                buttonCreatePin.show()
                buttonCancelPin.show()
                buttonListPin.hide()
                buttonSignout.hide()
                buttonViewPinDetails.hide()
            } else {
                addingMarker = true
                lastSelectedMarker = null

                displayAllPins(markersAndPins)

                buttonCreatePin.hide()
                buttonCancelPin.hide()
                buttonViewPinDetails.hide()
                buttonListPin.show()
                buttonSignout.show()
            }
        }

        if (isGotoLocation) {
            val target = LatLng(gotoLatitude, gotoLongitude)
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(target, 15f))
        }
        initialPermission()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && hasLocationPermission()) {
            enableUserLocation()
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun initialPermission() {
        if (hasLocationPermission()) {
            enableUserLocation()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun enableUserLocation() {
        val map = mMap ?: return
        if (!hasLocationPermission()) return

        try {
            map.isMyLocationEnabled = true
        } catch (e: SecurityException) {
            Log.e("debug", "Location permission missing when enabling myLocation", e)
            return
        }

        if (isGotoLocation) return

        try {
            client.lastLocation.addOnSuccessListener(this) { location ->
                if (location != null) {
                    centerCameraOnLocation(location)
                } else {
                    requestCurrentLocation()
                }
            }
        } catch (e: SecurityException) {
            Log.e("debug", "Location permission missing when getting last location", e)
        }
    }

    private fun requestCurrentLocation() {
        if (!hasLocationPermission()) return
        locationCancellationTokenSource?.cancel()
        val tokenSource = CancellationTokenSource().also { locationCancellationTokenSource = it }

        val priority = if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        try {
            client.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener(this) { location ->
                    if (location != null) {
                        centerCameraOnLocation(location)
                    }
                }
        } catch (e: SecurityException) {
            Log.e("debug", "Location permission missing when fetching current location", e)
        }
    }

    private fun centerCameraOnLocation(location: Location) {
        val map = mMap ?: return
        if (isGotoLocation || lastSelectedMarker != null || pinAt != null) return
        val latLng = LatLng(location.latitude, location.longitude)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
    }

    private fun setImageProfile() {
        val profile = findViewById<ShapeableImageView>(R.id.imageProfile)
        val imageUrl = acct?.photoUrl?.toString() ?: return
        lifecycleScope.launch {
            val bmp = async(Dispatchers.IO) { NetworkClient.fetchBitmap(imageUrl) }.await()
            if (bmp != null && !isFinishing && !isDestroyed) {
                profile.setImageBitmap(bmp)
            }
        }
    }

    private fun signOut() {
        gsc.signOut().addOnCompleteListener {
            if (!isFinishing && !isDestroyed) {
                startActivity(Intent(this@MainScreen, SignIn_Activity::class.java))
                finish()
            }
        }
    }

    private fun displayAllPins(markersMap: HashMap<String, Pin>) {
        mapFragment.getMapAsync { googleMap ->
            googleMap.clear()
            if (allPinsObj.isNotEmpty() && markersMap.isEmpty()) {
                for (pin in allPinsObj) {
                    val latLng = LatLng(pin.latitude, pin.longitude)
                    val marker = googleMap.addMarker(
                        MarkerOptions()
                            .position(latLng)
                            .title(pin.pin_name)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_MAGENTA))
                    )
                    if (marker != null) {
                        markersMap[marker.id] = pin
                    }
                }
            }
        }
    }
}
