package com.nafady.azkarmuslim

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Portable backup of the dhikr database, preferences, folders and images. */
internal object AppBackup {
    private const val DATABASE_NAME = "azkar_library.db"
    private const val PREFS_NAME = "azkar_muslim_v1"

    fun create(context: Context, destination: Uri) {
        val dbFile = context.getDatabasePath(DATABASE_NAME)
        require(dbFile.exists()) { "لا توجد قاعدة بيانات لحفظها" }
        context.contentResolver.openOutputStream(destination, "wt")?.use { raw ->
            ZipOutputStream(raw).use { zip ->
                zip.putNextEntry(ZipEntry("database/$DATABASE_NAME"))
                dbFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()

                val prefsJson = JSONObject()
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                    when (value) {
                        is String, is Boolean, is Int, is Long, is Float -> prefsJson.put(key, value)
                        is Set<*> -> prefsJson.put(key, value.filterIsInstance<String>().toTypedArray())
                    }
                }
                zip.putNextEntry(ZipEntry("preferences.json"))
                zip.write(prefsJson.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
                try {
                    db.rawQuery("SELECT id, path FROM photo_dhikr", null).use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(0)
                            val photo = File(cursor.getString(1))
                            if (photo.isFile && photo.length() > 0) {
                                zip.putNextEntry(ZipEntry("photos/$id.bin"))
                                photo.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                    }
                } finally { db.close() }
            }
        } ?: throw IllegalStateException("تعذر إنشاء ملف النسخة الاحتياطية")
    }

    fun restore(context: Context, source: Uri) {
        val staging = File(context.cacheDir, "azkar_restore_" + System.currentTimeMillis()).apply { mkdirs() }
        try {
            var databaseFound = false
            var preferencesJson: JSONObject? = null
            val photoFiles = mutableMapOf<String, File>()
            context.contentResolver.openInputStream(source)?.use { raw ->
                ZipInputStream(raw).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        when {
                            entry.name == "database/$DATABASE_NAME" -> {
                                val target = File(staging, DATABASE_NAME)
                                target.outputStream().use { zip.copyTo(it) }
                                databaseFound = target.length() > 0
                            }
                            entry.name == "preferences.json" -> preferencesJson = JSONObject(String(zip.readBytes(), Charsets.UTF_8))
                            entry.name.startsWith("photos/") && entry.name.endsWith(".bin") -> {
                                val id = entry.name.removePrefix("photos/").removeSuffix(".bin")
                                if (id.isNotBlank() && !id.contains("/") && !id.contains("\\") && id != "." && id != "..") {
                                    val target = File(staging, "photo_" + id + ".img")
                                    target.outputStream().use { zip.copyTo(it) }
                                    if (target.length() > 0) photoFiles[id] = target
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            } ?: throw IllegalStateException("تعذر قراءة ملف النسخة الاحتياطية")

            require(databaseFound) { "ملف النسخة الاحتياطية غير مكتمل أو غير صالح" }
            val stagedDb = File(staging, DATABASE_NAME)
            val checkDb = SQLiteDatabase.openDatabase(stagedDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            try {
                val photoCount = checkDb.rawQuery("SELECT COUNT(*) FROM photo_dhikr", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }
                checkDb.rawQuery("SELECT id FROM text_dhikr", null).use { }
                checkDb.rawQuery("SELECT id FROM photo_categories", null).use { }
                require(photoCount == photoFiles.size) { "النسخة الاحتياطية لا تحتوي على جميع الصور" }
            } finally { checkDb.close() }

            val liveDb = context.getDatabasePath(DATABASE_NAME)
            liveDb.parentFile?.mkdirs()
            File(liveDb.absolutePath + "-wal").delete()
            File(liveDb.absolutePath + "-shm").delete()
            liveDb.delete()
            stagedDb.copyTo(liveDb, overwrite = true)

            val writableDb = SQLiteDatabase.openDatabase(liveDb.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
            try {
                writableDb.beginTransaction()
                try {
                    photoFiles.forEach { (id, stagedPhoto) ->
                        val restored = File(context.filesDir, "dhikr_restore_" + id + ".img")
                        stagedPhoto.copyTo(restored, overwrite = true)
                        writableDb.execSQL("UPDATE photo_dhikr SET path = ? WHERE id = ?", arrayOf(restored.absolutePath, id))
                    }
                    writableDb.setTransactionSuccessful()
                } finally { writableDb.endTransaction() }
            } finally { writableDb.close() }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit().clear()
            preferencesJson?.let { json ->
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    when (val value = json.get(key)) {
                        is Boolean -> editor.putBoolean(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Double -> editor.putFloat(key, value.toFloat())
                        is org.json.JSONArray -> {
                            val values = mutableSetOf<String>()
                            for (i in 0 until value.length()) values.add(value.getString(i))
                            editor.putStringSet(key, values)
                        }
                        JSONObject.NULL -> Unit
                        else -> editor.putString(key, value.toString())
                    }
                }
            }
            check(editor.commit()) { "تعذر استعادة إعدادات البرنامج" }
        } finally { staging.deleteRecursively() }
    }
}
