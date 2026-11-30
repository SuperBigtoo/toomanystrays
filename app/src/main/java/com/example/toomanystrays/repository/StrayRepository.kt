package com.example.toomanystrays.repository

import android.util.Log
import com.example.toomanystrays.models.StrayAnimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException

object StrayRepository {

    @Volatile
    private var strayObj: List<StrayAnimal> = emptyList()

    suspend fun fetchStraysByPin(pinId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/stray_animal?_where=(pin_id,eq,$pinId)")
            .build()
        Log.d("debug", "GETTING Stray Data at pin_id : $pinId")

        val response = NetworkClient.executeRequest(request, "GET Stray Data at pin_id : $pinId") ?: return
        val parsed = withContext(Dispatchers.Default) {
            try {
                val list = ArrayList<StrayAnimal>()
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val data = jsonArray.getJSONObject(i)
                    list.add(
                        StrayAnimal(
                            data.getInt("id"),
                            data.getString("stray_name"),
                            data.getString("details"),
                            data.getString("image_url"),
                            data.getInt("pin_id"),
                            data.getInt("category_id")
                        )
                    )
                }
                list
            } catch (e: JSONException) {
                Log.e("debug", "Failed to parse stray JSON", e)
                null
            }
        }
        if (parsed != null) {
            strayObj = parsed
        }
    }

    suspend fun postStray(postBody: String, pinId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/stray_animal")
            .post(NetworkClient.jsonBody(postBody))
            .build()
        Log.d("debug", "POSTING STRAY at Pin ID : $pinId")
        NetworkClient.executeRequest(request, "POSTING STRAY at Pin ID : $pinId")
    }

    suspend fun deleteStrayById(strayId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/stray_animal/$strayId")
            .delete()
            .build()
        Log.d("debug", "DELETING Stray Data at ID : $strayId")
        NetworkClient.executeRequest(request, "DELETE Stray Data at ID : $strayId")
    }

    @JvmStatic
    fun getStrayObj(): ArrayList<StrayAnimal> = ArrayList(strayObj)
}
