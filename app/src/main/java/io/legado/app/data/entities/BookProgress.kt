package io.legado.app.data.entities

/**
 * 同步到 WebDAV `bookProgress/` 的轻量进度载荷。
 *
 * 只携带阅读进度，不包含书籍本体或书籍元数据。
 * [bookUrl] 为新增字段：本机存在同一部作品的多个副本（换源/共存）时用于确定进度归属；
 * 旧版本客户端上传的文件没有该字段，Gson 反序列化后为 null，调用方按「作品级进度」兼容处理。
 */
data class BookProgress(
    val name: String,
    val author: String,
    val durChapterIndex: Int,
    val durChapterPos: Int,
    val durChapterTime: Long,
    val durChapterTitle: String?,
    val bookUrl: String? = null
) {

    constructor(book: Book) : this(
        name = book.name,
        author = book.author,
        durChapterIndex = book.durChapterIndex,
        durChapterPos = book.durChapterPos,
        durChapterTime = book.durChapterTime,
        durChapterTitle = book.durChapterTitle,
        bookUrl = book.bookUrl
    )

}
