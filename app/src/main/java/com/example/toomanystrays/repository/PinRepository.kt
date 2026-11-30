package com.example.toomanystrays.repository

import android.util.Log
import com.example.toomanystrays.models.Pin
import com.example.toomanystrays.models.StrayAnimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object PinRepository {

    @Volatile
    private var pinAll: List<Pin> = emptyList()

    @Volatile
    private var myPin: List<Pin> = emptyList()

    suspend fun fetchAllPins() {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/pin")
            .build()
        Log.d("debug", "GETTING All Pins Data")

        val response = NetworkClient.executeRequest(request, "GET All Pins Data") ?: return
        val parsed = parsePins(response)
        if (parsed != null) {
            pinAll = parsed
        }
    }

    suspend fun fetchUserPins(userId: String) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/pin?_where=(user_id,eq,$userId)")
            .build()
        Log.d("debug", "GETTING User Pins Data at ID : $userId")

        val response = NetworkClient.executeRequest(request, "GET User Pins Data at ID : $userId") ?: return
        val parsed = parsePins(response)
        if (parsed != null) {
            myPin = parsed
        }
    }

    suspend fun deletePinById(pinId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/pin/$pinId")
            .delete()
            .build()
        Log.d("debug", "DELETING Pin Data at ID : $pinId")
        NetworkClient.executeRequest(request, "DELETE Pin Data at ID : $pinId")
    }

    suspend fun updatePinById(patchBody: String, pinId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/pin/$pinId")
            .patch(NetworkClient.jsonBody(patchBody))
            .build()
        Log.d("debug", "UPDATING Pin Data at Pin ID : $pinId")
        NetworkClient.executeRequest(request, "UPDATE Pin Data at Pin ID : $pinId")
    }

    suspend fun postPin(postBodyPin: String, userId: String, strays: List<StrayAnimal>) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/pin")
            .post(NetworkClient.jsonBody(postBodyPin))
            .build()
        Log.d("debug", "POSTING a new Pin Data by User ID : $userId")

        val response = NetworkClient.executeRequest(request, "POST a new Pin Data by User ID : $userId") ?: return
        val pinId = try {
            JSONObject(response).getInt("insertId")
        } catch (e: JSONException) {
            Log.e("debug", "Failed to parse insertId from POST_PIN response", e)
            return
        }

        coroutineScope {
            strays.map { stray ->
                async {
                    val strayPayload = JSONObject().apply {
                        put("stray_name", stray.stray_name ?: "")
                        put("details", stray.details ?: "")
                        put("image_url", stray.image_url ?: JSONObject.NULL)
                        put("pin_id", pinId.toString())
                        put("category_id", stray.category_id.toString())
                    }.toString()
                    StrayRepository.postStray(strayPayload, pinId)
                }
            }.awaitAll()
        }
    }

    private suspend fun parsePins(json: String): List<Pin>? = withContext(Dispatchers.Default) {
        try {
            val list = ArrayList<Pin>()
            val jsonArray = JSONArray(json)
            for (i in 0 until jsonArray.length()) {
                val data = jsonArray.getJSONObject(i)
                val pin = Pin().apply {
                    id = data.getInt("id")
                    pin_name = data.getString("pin_name")
                    details = data.getString("details")
                    latitude = data.getDouble("latitude")
                    longitude = data.getDouble("longitude")
                    created_time = data.getString("created_time")
                    user_id = data.getString("user_id")
                }
                list.add(pin)
            }
            list
        } catch (e: JSONException) {
            Log.e("debug", "Failed to parse pins JSON", e)
            null
        }
    }

    @JvmStatic
    fun getPinAll(): ArrayList<Pin> = ArrayList(pinAll)

    @JvmStatic
    fun getMyPin(): ArrayList<Pin> = ArrayList(myPin)
}
