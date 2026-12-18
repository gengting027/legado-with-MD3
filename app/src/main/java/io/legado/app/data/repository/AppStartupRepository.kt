package io.legado.app.data.repository

import androidx.room.withTransaction
import io.legado.app.data.AppDatabase
import io.legado.app.domain.gateway.AppStartupGateway
import io.legado.app.help.storage.planBookshelfDuplicateMerge

class AppStartupRepository(
    private val appDatabase: AppDatabase
) : AppStartupGateway {

    override suspend fun deleteNotShelfBooks() {
        appDatabase.bookDao.deleteNotShelfBook()
    }

    override suspend fun convergeDuplicateShelfBooks() {
        appDatabase.withTransaction {
            val sourceUrls = appDatabase.bookSourceDao.all
                .mapTo(hashSetOf()) { it.bookSourceUrl }
            val plan = planBookshelfDuplicateMerge(
                books = appDatabase.bookDao.all,
                existingSourceUrls = sourceUrls,
            )
            if (plan.booksToDelete.isNotEmpty()) {
                // 章节表对 books 有外键级联，删书会一并清掉重复副本的目录。
                appDatabase.bookDao.delete(*plan.booksToDelete.toTypedArray())
            }
            if (plan.booksToUpdate.isNotEmpty()) {
                appDatabase.bookDao.update(*plan.booksToUpdate.toTypedArray())
            }
        }
    }
}
