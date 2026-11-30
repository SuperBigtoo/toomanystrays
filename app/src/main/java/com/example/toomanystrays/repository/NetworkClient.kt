package com.example.toomanystrays.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume

object NetworkClient {
    const val BASE_URL = "http://192.168.1.47:8000/api"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient()

    fun jsonBody(json: String): RequestBody = json.toRequestBody(JSON_MEDIA_TYPE)

    suspend fun executeRequest(request: Request, tag: String): String? =
        suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }

            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        Log.e("debug", "$tag failed", e)
                        continuation.resume(null)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val body = res.body?.string()
                        if (res.isSuccessful) {
                            Log.d("debug", "$tag is Successful :\n$body")
                            if (continuation.isActive) {
                                continuation.resume(body)
                            }
                        } else {
                            Log.d("debug", "$tag is not Daijoubu :\n$body")
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                    }
                }
            })
        }

    suspend fun fetchBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(imageUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.byteStream()?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (e: IOException) {
            Log.e("debug", "Failed to load profile image", e)
            null
        }
    }
}
