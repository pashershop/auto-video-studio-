package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.content.SeedContentProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        IslamicContentEntity::class,
        VideoTemplateEntity::class,
        GeneratedVideoEntity::class,
        AutomationJobLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun islamicContentDao(): IslamicContentDao
    abstract fun videoTemplateDao(): VideoTemplateDao
    abstract fun generatedVideoDao(): GeneratedVideoDao
    abstract fun automationJobLogDao(): AutomationJobLogDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null
        private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "islamic_video_studio.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            dbScope.launch {
                                val database = getInstance(context)
                                database.islamicContentDao().insertAll(SeedContentProvider.defaultContents())
                                database.videoTemplateDao().insertAll(SeedContentProvider.defaultTemplates())
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
