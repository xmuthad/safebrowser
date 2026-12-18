package com.safechrome.browser.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val title: String,
    val dateAdded: Long = System.currentTimeMillis(),
    val favicon: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as BookmarkEntity
        if (id != other.id) return false
        if (url != other.url) return false
        if (title != other.title) return false
        if (dateAdded != other.dateAdded) return false
        if (favicon != null) {
            if (other.favicon == null) return false
            if (!favicon.contentEquals(other.favicon)) return false
        } else if (other.favicon != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + dateAdded.hashCode()
        result = 31 * result + (favicon?.contentHashCode() ?: 0)
        return result
    }
}
