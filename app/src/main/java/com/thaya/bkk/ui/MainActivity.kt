package com.thaya.bkk.ui

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.thaya.bkk.R
import com.thaya.bkk.data.ApiClient
import com.thaya.bkk.util.ApiError
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        lifecycleScope.launch {
            try {
                val hasil = ApiClient.api.jobs(perPage = 5)
                Log.d("BKK", "Total lowongan: ${hasil.meta?.total}")
                hasil.data.orEmpty().forEach {
                    Log.d("BKK", "${it.title} - ${it.company?.name}")
                }
            } catch (e: Exception) {
                Log.e("BKK", ApiError.message(e))
            }
        }
    }
}
