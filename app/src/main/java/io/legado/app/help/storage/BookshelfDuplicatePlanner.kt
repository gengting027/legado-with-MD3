package io.legado.app.help.storage

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.BookMatchKey
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isType

internal data class BookshelfDuplicateMergePlan(
    val booksToUpdate: List<Book>,
    val booksToDelete: List<Book>,
)

private data class DuplicateWorkKey(
    val nameKey: String,
    val authorKey: String,
    val categoryBits: Int,
)

private fun duplicateWorkKeyOf(book: Book): DuplicateWorkKey? {
    if (book.isLocal || book.isType(BookType.notShelf)) return null
    val nameKey = BookMatchKey.of(book.name)
    val authorKey = BookMatchKey.of(book.author)
    if (nameKey.isBlank() || authorKey.isBlank()) return null
    return DuplicateWorkKey(
        nameKey = nameKey,
        authorKey = authorKey,
        categoryBits = book.type and (BookType.allBookType or BookType.video),
    )
}

private val newerProgressComparator = compareBy<Book> { it.durChapterTime }
    .thenBy { it.durChapterIndex }
    .thenBy { it.durChapterPos }

/**
 * 规划书架中同一作品重复副本的合并。
 *
 * 只处理「多端同步/备份恢复留下的重复」，不碰用户明确选择「共存」的不同书源副本：
 * 1. 同一书源（origin 相同）出现多个 bookUrl：书源地址变化/重定向留下的重复，直接合并；
 * 2. 不同书源：仅当本机确实还存在可用书源，且其中一些副本的书源已不存在时，
 *    才把失效副本的进度并入可用副本并删除（这正是打开时触发自动换源才会合并的那类）。
 *    双方书源都存在的副本保持不动。
 *
 * 合并时保留阅读时间最新的进度，syncTime 取组内最大值；本地书、临时下架记录、
 * 作者为空（无法确认是同一作品）的书不参与。
 */
internal fun planBookshelfDuplicateMerge(
    books: List<Book>,
    existingSourceUrls: Set<String>,
): BookshelfDuplicateMergePlan {
    val updated = linkedMapOf<String, Book>()
    val deleted = linkedMapOf<String, Book>()

    fun current(book: Book) = updated[book.bookUrl] ?: book

    fun mergeInto(canonicalInput: Book, duplicates: List<Book>) {
        if (duplicates.isEmpty()) return
        val canonical = current(canonicalInput)
        val members = listOf(canonical) + duplicates.map(::current)
        val bestProgress = members.maxWithOrNull(newerProgressComparator) ?: canonical
        val merged = canonical.copy(
            durChapterIndex = bestProgress.durChapterIndex,
            durChapterPos = bestProgress.durChapterPos,
            durChapterTitle = bestProgress.durChapterTitle,
            durChapterTime = bestProgress.durChapterTime,
            syncTime = members.maxOf { it.syncTime },
        )
        if (merged != canonical) updated[canonical.bookUrl] = merged
        duplicates.forEach { duplicate ->
            deleted[duplicate.bookUrl] = duplicate
            updated.remove(duplicate.bookUrl)
        }
    }

    books.asSequence()
        .mapNotNull { book -> duplicateWorkKeyOf(book)?.let { it to book } }
        .groupBy({ it.first }, { it.second })
        .values
        .filter { it.size > 1 }
        .forEach { group ->
            val remaining = mutableListOf<Book>()
            // 1. 同一书源的多个 URL 视为同一副本的失效地址，合并到进度最新的那条。
            group.groupBy { it.origin }.values.forEach { sameOrigin ->
                if (sameOrigin.size == 1) {
                    remaining += sameOrigin.first()
                } else {
                    val canonical = sameOrigin.maxWithOrNull(newerProgressComparator)!!
                    mergeInto(canonical, sameOrigin.filter { it.bookUrl != canonical.bookUrl })
                    remaining += canonical
                }
            }
            if (remaining.size < 2) return@forEach
            // 2. 不同书源：本机仍有可用书源时，把书源已失效的副本并入可用副本。
            val live = remaining.filter { it.origin in existingSourceUrls }
            val orphans = remaining.filter { it.origin !in existingSourceUrls }
            if (live.isEmpty() || orphans.isEmpty()) return@forEach
            val target = live.maxWithOrNull(newerProgressComparator)!!
            mergeInto(target, orphans)
        }

    return BookshelfDuplicateMergePlan(
        booksToUpdate = updated.values.toList(),
        booksToDelete = deleted.values.toList(),
    )
}
