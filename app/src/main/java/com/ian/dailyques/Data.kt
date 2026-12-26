package com.ian.dailyques

import android.content.Context
import androidx.room.*

@Entity
data class Log(@PrimaryKey(autoGenerate = true) val id: Int = 0, val tanggal: String, val stat: String, val poin: Int)

@Dao
interface LogDao {
    @Query("SELECT * FROM Log") fun semua(): List<Log>
    @Insert fun tambah(log: Log)
    @Query("DELETE FROM Log") fun hapus()
}

@Database(entities = [Log::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() { abstract fun dao(): LogDao }

private var instance: AppDb? = null

// Data sangat kecil, jadi query di main thread masih cukup untuk versi awal.
fun db(c: Context): AppDb = instance ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "questku.db")
    .allowMainThreadQueries().build().also { instance = it }
