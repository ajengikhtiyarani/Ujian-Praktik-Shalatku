package com.example.shalatku.data

import android.content.Context
import androidx.room.Room
object DatabaseProvider {
    @Volatile private var INSTANCE: ShalatkuDatabase? = null
    fun getDatabase(context: Context): ShalatkuDatabase =
        INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                ShalatkuDatabase::class.java,
                "shalatku-db"
            ).build().also { INSTANCE = it }
        }
}
