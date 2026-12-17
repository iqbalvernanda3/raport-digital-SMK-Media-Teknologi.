package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.*

@Database(
    entities = [
        UserEntity::class,
        JurusanEntity::class,
        TahunAjaranEntity::class,
        SemesterEntity::class,
        KelasEntity::class,
        SiswaEntity::class,
        MataPelajaranEntity::class,
        GuruPengampuEntity::class,
        NilaiEntity::class,
        SesiClusteringEntity::class,
        HasilClusteringEntity::class,
        CentroidClusteringEntity::class,
        AktivitasEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RaportDatabase : RoomDatabase() {
    abstract fun raportDao(): RaportDao

    companion object {
        @Volatile
        private var INSTANCE: RaportDatabase? = null

        fun getInstance(context: Context): RaportDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RaportDatabase::class.java,
                    "raport_digital_smk_mt.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
