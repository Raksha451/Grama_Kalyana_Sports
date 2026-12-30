package com.gramakalyana.sports

import android.app.Application
import androidx.room.Room
import com.google.firebase.database.FirebaseDatabase
import com.gramakalyana.sports.data.local.AppDatabase

class GramaKalyanaApplication : Application() {
    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()

        // Enable Firebase Offline Persistence for instant offline data access and 0-lag syncing
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "grama_kalyana_db"
        ).fallbackToDestructiveMigration()
         .build()

        instance = this
    }

    companion object {
        lateinit var instance: GramaKalyanaApplication
            private set
    }
}
