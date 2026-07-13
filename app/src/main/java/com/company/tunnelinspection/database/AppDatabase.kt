package com.company.tunnelinspection.database

import android.content.Context
import androidx.room.*

@Database(
    entities = [
        InspectionRecord::class,
        InspectionTask::class,
        User::class,
        InspectionPhoto::class,
        Section::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
    abstract fun taskDao(): TaskDao
    abstract fun userDao(): UserDao
    abstract fun photoDao(): PhotoDao
    abstract fun sectionDao(): SectionDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tunnel_inspection_db"
                ).fallbackToDestructiveMigration() // 升版本后自动重建表，配合首启种子逻辑
                .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * 关闭并重置单例：用于数据库恢复后强制下次访问重新打开，
         * 从而加载恢复进来的数据文件。
         */
        fun resetInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}