package com.example.prayerreminder

data class PrayerTimings(
    val Fajr: String,
    val Dhuhr: String,
    val Asr: String,
    val Maghrib: String,
    val Isha: String
)

data class PrayerItem(
    val nameAr: String,
    val key: String,
    val time24: String
)
