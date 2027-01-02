package io.github.jaswantk917.chitthi.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Scheduled

/**
 * What Chitthi knows on top of the system's SMS store: Gemini Nano's second opinions, the user's
 * own "move to" choices, pins, brand names guessed for unknown headers, and read marks for when
 * Chitthi isn't the default app and so can't write the system's read flag, and messages scheduled to send later.
 */
class LocalStore(context: Context) : SQLiteOpenHelper(context, "chitthi.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE nano_verdict (msg_key TEXT PRIMARY KEY, category INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE sender_override (sender_key TEXT PRIMARY KEY, category INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE pinned (sender_key TEXT PRIMARY KEY, at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE brand_guess (header TEXT PRIMARY KEY, name TEXT, domain TEXT)")
        db.execSQL("CREATE TABLE read_mark (sender_key TEXT PRIMARY KEY, at INTEGER NOT NULL)")
        createScheduled(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createScheduled(db)
        } else if (oldVersion < 3) {
            db.execSQL("ALTER TABLE scheduled ADD COLUMN sub_id INTEGER")
        }
    }

    private fun createScheduled(db: SQLiteDatabase) {
        // addresses are newline-joined; a phone number never holds one
        db.execSQL(
            "CREATE TABLE scheduled (id INTEGER PRIMARY KEY AUTOINCREMENT, sender_key TEXT NOT NULL, " +
                "addresses TEXT NOT NULL, body TEXT NOT NULL, at INTEGER NOT NULL, sub_id INTEGER)"
        )
    }

    fun addScheduled(senderKey: String, addresses: List<String>, body: String, at: Long, subId: Int? = null): Long =
        writableDatabase.insert("scheduled", null, ContentValues().apply {
            put("sender_key", senderKey)
            put("addresses", addresses.joinToString("\n"))
            put("body", body)
            put("at", at)
            if (subId != null) put("sub_id", subId)
        })

    fun setScheduledTime(id: Long, at: Long) {
        writableDatabase.update("scheduled", ContentValues().apply { put("at", at) }, "id = ?", arrayOf(id.toString()))
    }

    /** every pending message, or one conversation's, soonest first */
    fun scheduled(senderKey: String? = null): List<Scheduled> = readableDatabase.rawQuery(
        "SELECT id, sender_key, addresses, body, at, sub_id FROM scheduled" +
            (if (senderKey != null) " WHERE sender_key = ?" else "") + " ORDER BY at",
        senderKey?.let { arrayOf(it) },
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(c.toScheduled())
        }
    }

    /** removes and returns it, so an alarm and a "send now" can't both send it */
    fun takeScheduled(id: Long): Scheduled? {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val found = db.rawQuery("SELECT id, sender_key, addresses, body, at, sub_id FROM scheduled WHERE id = ?", arrayOf(id.toString())).use { c ->
                if (c.moveToFirst()) c.toScheduled() else null
            }
            if (found != null) db.delete("scheduled", "id = ?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
            return found
        } finally {
            db.endTransaction()
        }
    }

    fun nanoVerdicts(): Map<String, Category> = readableDatabase
        .rawQuery("SELECT msg_key, category FROM nano_verdict", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), Category.entries[c.getInt(1)]) }
        }

    fun putNanoVerdict(msgKey: String, category: Category) = upsert(
        "nano_verdict", ContentValues().apply { put("msg_key", msgKey); put("category", category.ordinal) }
    )

    fun overrides(): Map<String, Category> = readableDatabase
        .rawQuery("SELECT sender_key, category FROM sender_override", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), Category.entries[c.getInt(1)]) }
        }

    fun putOverride(senderKey: String, category: Category) = upsert(
        "sender_override", ContentValues().apply { put("sender_key", senderKey); put("category", category.ordinal) }
    )

    fun pinned(): Set<String> = readableDatabase.rawQuery("SELECT sender_key FROM pinned", null).use { c ->
        buildSet { while (c.moveToNext()) add(c.getString(0)) }
    }

    fun setPinned(senderKey: String, pinned: Boolean) {
        if (pinned) {
            upsert("pinned", ContentValues().apply { put("sender_key", senderKey); put("at", System.currentTimeMillis()) })
        } else {
            writableDatabase.delete("pinned", "sender_key = ?", arrayOf(senderKey))
        }
    }

    /** null name and domain = Nano was asked and didn't know; don't ask again */
    fun brandGuesses(): Map<String, Brand?> = readableDatabase
        .rawQuery("SELECT header, name, domain FROM brand_guess", null).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val name = c.getString(1)
                    put(c.getString(0), name?.let { Brand(it, c.getString(2).orEmpty()) })
                }
            }
        }

    fun putBrandGuess(header: String, brand: Brand?) = upsert(
        "brand_guess",
        ContentValues().apply { put("header", header); put("name", brand?.name); put("domain", brand?.domain) },
    )

    fun readMarks(): Map<String, Long> = readableDatabase
        .rawQuery("SELECT sender_key, at FROM read_mark", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getLong(1)) }
        }

    fun putReadMark(senderKey: String, at: Long) = upsert(
        "read_mark", ContentValues().apply { put("sender_key", senderKey); put("at", at) }
    )

    private fun Cursor.toScheduled() = Scheduled(
        id = getLong(0),
        senderKey = getString(1),
        addresses = getString(2).split('\n'),
        body = getString(3),
        at = getLong(4),
        subId = if (isNull(5)) null else getInt(5),
    )

    private fun upsert(table: String, values: ContentValues) {
        writableDatabase.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }
}
