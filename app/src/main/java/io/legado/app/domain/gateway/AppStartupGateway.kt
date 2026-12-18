package io.legado.app.domain.gateway

interface AppStartupGateway {
    suspend fun deleteNotShelfBooks()

    /** 合并多端同步/备份恢复遗留的同作品重复书副本，保留最新阅读进度。 */
    suspend fun convergeDuplicateShelfBooks()
}
