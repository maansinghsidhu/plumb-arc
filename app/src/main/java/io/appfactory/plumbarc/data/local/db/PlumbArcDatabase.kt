package io.appfactory.plumbarc.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SurfaceLogEntity::class], version = 1, exportSchema = true)
abstract class PlumbArcDatabase : RoomDatabase() {
    abstract fun surfaceLogDao(): SurfaceLogDao

    companion object {
        fun create(context: Context): PlumbArcDatabase =
            Room
                .databaseBuilder(
                    context.applicationContext,
                    PlumbArcDatabase::class.java,
                    "plumb_arc.db",
                ).build()
    }
}
