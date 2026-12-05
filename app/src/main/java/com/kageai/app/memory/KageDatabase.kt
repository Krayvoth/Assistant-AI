package com.kageai.app.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Suhbatlar va xabarlar bazasi.
 *
 * Migratsiya yondashuvi: sxema o'zgarsa `version` oshiriladi va [MIGRATIONS]ga
 * `Migration(eski, yangi)` qo'shiladi. Foydalanuvchi tarixini yo'qotmaslik uchun
 * `fallbackToDestructiveMigration()` ISHLATILMAYDI. Sxemalar `app/schemas/` ichida.
 */
@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = true
)
abstract class KageDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao

    companion object {
        const val NAME = "kage.db"

        val MIGRATIONS: Array<Migration> = emptyArray()

        fun create(context: Context): KageDatabase =
            Room.databaseBuilder(context.applicationContext, KageDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
