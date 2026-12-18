package io.legado.app.domain.model

/**
 * 领域层的轻量阅读进度。
 *
 * 与 `io.legado.app.data.entities.BookProgress` 字段一一对应，只描述进度，
 * 不携带书籍本体；[bookUrl] 缺省为空串，兼容旧版云端文件与旧调用方。
 */
data class ReadingProgress(
    val name: String,
    val author: String,
    val durChapterIndex: Int,
    val durChapterPos: Int,
    val durChapterTime: Long,
    val durChapterTitle: String?,
    val bookUrl: String = ""
)
