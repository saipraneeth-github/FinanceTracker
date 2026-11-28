// Shared cursor helpers for androidMain repositories (A5-003). Owner: A5.
package fintrack.data

import android.database.Cursor
import net.zetetic.database.sqlcipher.SQLiteDatabase

/** Read the current cursor row into a [Row] map (used by contract mappers). */
internal fun Cursor.readRow(): Row {
    val map = LinkedHashMap<String, Any?>(columnCount)
    for (i in 0 until columnCount) {
        map[getColumnName(i)] = when (getType(i)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> getLong(i)
            Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
            Cursor.FIELD_TYPE_STRING -> getString(i)
            Cursor.FIELD_TYPE_BLOB -> getBlob(i)
            else -> null
        }
    }
    return map
}

internal fun <T> queryRows(db: SQLiteDatabase, sql: String, vararg bind: Any?, map: (Cursor) -> T): List<T> =
    db.rawQuery(sql, *bind).use { cursor ->
        val out = ArrayList<T>(cursor.count.coerceAtLeast(0))
        while (cursor.moveToNext()) out.add(map(cursor))
        out
    }
