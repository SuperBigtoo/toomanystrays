package com.example.toomanystrays.repository

import android.util.Log
import com.example.toomanystrays.models.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException

object CategoryRepository {

    @Volatile
    private var categories: List<Category> = emptyList()

    suspend fun fetchCategories() {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/category")
            .build()

        val response = NetworkClient.executeRequest(request, "GET Category Data") ?: return
        val parsed = withContext(Dispatchers.Default) {
            try {
                val list = ArrayList<Category>()
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val data = jsonArray.getJSONObject(i)
                    val category = Category().apply {
                        id = data.getInt("id")
                        category_name = data.getString("category_name")
                    }
                    list.add(category)
                }
                list
            } catch (e: JSONException) {
                Log.e("debug", "Failed to parse category JSON", e)
                null
            }
        }
        if (parsed != null) {
            categories = parsed
        }
    }

    @JvmStatic
    fun getCategory(): ArrayList<Category> = ArrayList(categories)
}
