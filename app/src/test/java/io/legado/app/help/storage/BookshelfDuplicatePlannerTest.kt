package io.legado.app.help.storage

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookshelfDuplicatePlannerTest {

    @Test
    fun `same source duplicates merge progress and delete stale url`() {
        val newerProgress = onlineBook(
            bookUrl = "https://source-a/book-new",
            origin = "https://source-a",
            durChapterIndex = 30,
            durChapterTime = 2_000,
            syncTime = 100,
        )
        val stale = onlineBook(
            bookUrl = "https://source-a/book-old",
            origin = "https://source-a",
            durChapterIndex = 10,
            durChapterTime = 1_000,
            syncTime = 500,
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(newerProgress, stale),
            existingSourceUrls = setOf("https://source-a"),
        )

        assertEquals(listOf(newerProgress.bookUrl), plan.booksToUpdate.map { it.bookUrl })
        val merged = plan.booksToUpdate.single()
        assertEquals(30, merged.durChapterIndex)
        assertEquals(2_000L, merged.durChapterTime)
        assertEquals(500L, merged.syncTime)
        assertEquals(listOf(stale.bookUrl), plan.booksToDelete.map { it.bookUrl })
    }

    @Test
    fun `different sources that both still exist are treated as intentional coexist`() {
        val first = onlineBook(
            bookUrl = "https://source-a/book",
            origin = "https://source-a",
            durChapterTime = 1_000,
        )
        val second = onlineBook(
            bookUrl = "https://source-b/book",
            origin = "https://source-b",
            durChapterTime = 2_000,
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(first, second),
            existingSourceUrls = setOf("https://source-a", "https://source-b"),
        )

        assertTrue(plan.booksToUpdate.isEmpty())
        assertTrue(plan.booksToDelete.isEmpty())
    }

    @Test
    fun `orphan source copy is merged into live copy with newest progress`() {
        val live = onlineBook(
            bookUrl = "https://source-a/book",
            origin = "https://source-a",
            durChapterIndex = 10,
            durChapterTime = 1_000,
        )
        val orphan = onlineBook(
            bookUrl = "https://removed-source/book",
            origin = "https://removed-source",
            durChapterIndex = 30,
            durChapterTime = 2_000,
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(live, orphan),
            existingSourceUrls = setOf("https://source-a"),
        )

        assertEquals(listOf(live.bookUrl), plan.booksToUpdate.map { it.bookUrl })
        val merged = plan.booksToUpdate.single()
        assertEquals(30, merged.durChapterIndex)
        assertEquals(2_000L, merged.durChapterTime)
        assertEquals(listOf(orphan.bookUrl), plan.booksToDelete.map { it.bookUrl })
    }

    @Test
    fun `all copies with missing sources are left untouched`() {
        val first = onlineBook(
            bookUrl = "https://removed-a/book",
            origin = "https://removed-a",
        )
        val second = onlineBook(
            bookUrl = "https://removed-b/book",
            origin = "https://removed-b",
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(first, second),
            existingSourceUrls = emptySet(),
        )

        assertTrue(plan.booksToUpdate.isEmpty())
        assertTrue(plan.booksToDelete.isEmpty())
    }

    @Test
    fun `blank author local book and temporary record are not merged`() {
        val blankAuthorA = onlineBook(
            bookUrl = "https://source-a/blank-book",
            origin = "https://source-a",
            name = "无名作品",
            author = "",
        )
        val blankAuthorB = onlineBook(
            bookUrl = "https://source-a/blank-book-2",
            origin = "https://source-a",
            name = "无名作品",
            author = "",
        )
        val local = Book(
            bookUrl = "/storage/book.txt",
            origin = BookType.localTag,
            name = "斗破苍穹",
            author = "天蚕土豆",
            type = BookType.text or BookType.local,
        )
        val temporary = onlineBook(
            bookUrl = "https://source-a/temp",
            origin = "https://source-a",
            type = BookType.text or BookType.notShelf,
        )
        val shelf = onlineBook(
            bookUrl = "https://source-a/book",
            origin = "https://source-a",
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(blankAuthorA, blankAuthorB, local, temporary, shelf),
            existingSourceUrls = setOf("https://source-a"),
        )

        assertTrue(plan.booksToUpdate.isEmpty())
        assertTrue(plan.booksToDelete.isEmpty())
    }

    @Test
    fun `text and audio editions of same work are not merged`() {
        val text = onlineBook(
            bookUrl = "https://source-a/text",
            origin = "https://source-a",
            type = BookType.text,
        )
        val audio = onlineBook(
            bookUrl = "https://source-a/audio",
            origin = "https://source-a",
            type = BookType.audio,
        )

        val plan = planBookshelfDuplicateMerge(
            books = listOf(text, audio),
            existingSourceUrls = setOf("https://source-a"),
        )

        assertTrue(plan.booksToUpdate.isEmpty())
        assertTrue(plan.booksToDelete.isEmpty())
    }

    private fun onlineBook(
        bookUrl: String,
        origin: String,
        name: String = "斗破苍穹",
        author: String = "天蚕土豆",
        type: Int = BookType.text,
        durChapterIndex: Int = 0,
        durChapterTime: Long = 0L,
        syncTime: Long = 0L,
    ) = Book(
        bookUrl = bookUrl,
        origin = origin,
        name = name,
        author = author,
        type = type,
        durChapterIndex = durChapterIndex,
        durChapterTime = durChapterTime,
        syncTime = syncTime,
    )
}
