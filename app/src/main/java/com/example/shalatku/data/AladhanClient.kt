package com.example.shalatku.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object AladhanClient {
    val api: PrayerScheduleApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(PrayerScheduleApiService::class.java)
}
