package com.example.toomanystrays.repository

import android.util.Log
import com.example.toomanystrays.models.Comment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException

object CommentRepository {

    @Volatile
    private var commentObj: List<Comment> = emptyList()

    suspend fun fetchCommentsByPin(pinId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/comment?_where=(pin_id,eq,$pinId)")
            .build()
        Log.d("debug", "GETTING Comment Data at pin_id : $pinId")

        val response = NetworkClient.executeRequest(request, "GET Comment Data at pin_id : $pinId") ?: return
        val parsed = withContext(Dispatchers.Default) {
            try {
                val list = ArrayList<Comment>()
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val data = jsonArray.getJSONObject(i)
                    list.add(
                        Comment(
                            data.getInt("id"),
                            data.getInt("pin_id"),
                            data.getString("text"),
                            data.getString("created_time"),
                            data.getString("username"),
                            data.getString("user_id")
                        )
                    )
                }
                list
            } catch (e: JSONException) {
                Log.e("debug", "Failed to parse comment JSON", e)
                null
            }
        }
        if (parsed != null) {
            commentObj = parsed
        }
    }

    suspend fun postComment(postBody: String, pinId: Int, userId: String) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/comment")
            .post(NetworkClient.jsonBody(postBody))
            .build()
        Log.d("debug", "POSTING COMMENT at Pin ID : $pinId | from User ID : $userId")
        NetworkClient.executeRequest(request, "POSTING COMMENT at Pin ID : $pinId | from User ID : $userId")
    }

    suspend fun deleteCommentById(commentId: Int) {
        val request = Request.Builder()
            .url("${NetworkClient.BASE_URL}/comment/$commentId")
            .delete()
            .build()
        Log.d("debug", "DELETING Comment Data at ID : $commentId")
        NetworkClient.executeRequest(request, "DELETE Comment Data at ID : $commentId")
    }

    @JvmStatic
    fun getCommentObj(): ArrayList<Comment> = ArrayList(commentObj)
}
