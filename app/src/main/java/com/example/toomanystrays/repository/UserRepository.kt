package com.example.toomanystrays.repository

import android.util.Log
import com.example.toomanystrays.models.User
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object UserRepository {

    private val user = User()

    suspend fun checkSignIn(acct: GoogleSignInAccount?) {
        if (acct == null) return
        val id = acct.id ?: return
        val username = acct.displayName ?: ""
        val email = acct.email ?: ""

        user.id = id
        user.username = username
        user.email = email

        val postBody = JSONObject().apply {
            put("id", id)
            put("username", username)
            put("email", email)
        }.toString()

        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/users?_where=(id,eq,$id)")
            .build()
        Log.d("debug", "Checking AccID")

        val response = NetworkClient.executeRequest(request, "Check AccID") ?: return
        var foundAccId = false
        try {
            val jsonArray = JSONArray(response)
            for (i in 0 until jsonArray.length()) {
                val data = jsonArray.optJSONObject(i)
                if (data != null && data.optString("id") == id) {
                    foundAccId = true
                    Log.d("debug", "Found AccID : $id")
                    break
                }
            }
        } catch (e: JSONException) {
            Log.e("debug", "Failed to parse user JSON", e)
            return
        }

        if (!foundAccId) {
            Log.d("debug", "AccID Not Found")
            signUp(postBody)
        }
    }

    suspend fun fetchDataUser(acct: GoogleSignInAccount?) {
        if (acct == null) return
        val id = acct.id ?: return
        val username = acct.displayName ?: ""
        val email = acct.email ?: ""

        user.id = id
        user.username = username
        user.email = email

        val patchBody = JSONObject().apply {
            put("username", username)
            put("email", email)
        }.toString()

        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/users/$id")
            .patch(NetworkClient.jsonBody(patchBody))
            .build()
        Log.d("debug", "UPDATING User Data")
        NetworkClient.executeRequest(request, "UPDATE User Data")
    }

    private suspend fun signUp(postBody: String) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/users")
            .post(NetworkClient.jsonBody(postBody))
            .build()
        Log.d("debug", "Signing Up")
        NetworkClient.executeRequest(request, "Sign Up")
    }

    @JvmStatic
    fun getUser(): User = user
}
