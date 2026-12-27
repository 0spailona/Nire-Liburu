package com.nireliburu.data.local

import com.nireliburu.data.repo.BookRepository
import com.nireliburu.data.repo.DeviceRepository
import com.nireliburu.data.repo.ProgressRepository
import com.nireliburu.data.repo.SyncQueueRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Room-backed implementations of the repository interfaces (roadmap T1.2:
 * "DAOs behind repository interfaces"). Each class delegates 1:1 to its
 * DAO — no business logic, no Android framework types beyond Room, and no
 * Drive/network dependency anywhere (the boundary the roadmap AC pins).
 * The one addition beyond delegation: [RoomProgressRepository.save] checks
 * the kind⇔columns invariant via [requireValidKindColumns] (Room has no
 * declarative CHECK).
 */

class RoomBookRepository @Inject constructor(
    private val dao: BookDao,
) : BookRepository {

    override fun observeLibrary(): Flow<List<BookEntity>> = dao.observeLibrary()

    override suspend fun byId(bookId: String): BookEntity? = dao.byId(bookId)

    override suspend fun needingDownload(): List<BookEntity> = dao.needingDownload()

    override suspend fun upsert(book: BookEntity) = dao.upsert(book)

    override suspend fun setDriveFileId(bookId: String, driveFileId: String?) =
        dao.setDriveFileId(bookId, driveFileId)

    override suspend fun setLastReadAt(bookId: String, lastReadAt: Long) =
        dao.setLastReadAt(bookId, lastReadAt)

    override suspend fun delete(bookId: String) = dao.delete(bookId)
}

class RoomSyncQueueRepository @Inject constructor(
    private val dao: PendingOpDao,
) : SyncQueueRepository {

    override suspend fun enqueue(op: PendingOpEntity) = dao.enqueue(op)

    override suspend fun pendingFor(bookId: String): PendingOpEntity? =
        dao.byBookId(bookId)

    override suspend fun allPending(): List<PendingOpEntity> = dao.all()

    override suspend fun clear(bookId: String) = dao.clear(bookId)
}

/**
 * The kind⇔columns invariant of the flat progress row (sync-domain Core
 * Types: `charOffset` set ⇔ kind == "charOffset", `page` set ⇔ kind ==
 * "page", exactly one set). Enforced on the write path because Room has no
 * declarative CHECK constraint (verified for Room 2.8.x) — the schema
 * cannot express it, so the only production writer does.
 *
 * `internal` so the unit tests can exercise it directly, without a DAO or
 * Robolectric.
 */
internal fun requireValidKindColumns(progress: ProgressEntity) {
    require(progress.positionKind == KIND_CHAR_OFFSET || progress.positionKind == KIND_PAGE) {
        "unknown positionKind: ${progress.positionKind}"
    }
    val isPage = progress.positionKind == KIND_PAGE
    require(isPage == (progress.charOffset == null) && isPage == (progress.page != null)) {
        "positionKind/columns mismatch: kind=${progress.positionKind}, " +
            "charOffset=${progress.charOffset}, page=${progress.page}"
    }
}

/** The @SerialName discriminator strings of [ReadingPosition] — file-private
 *  literals so data/ does not grow core API. */
private const val KIND_CHAR_OFFSET = "charOffset"
private const val KIND_PAGE = "page"

class RoomProgressRepository @Inject constructor(
    private val dao: ProgressDao,
) : ProgressRepository {

    override suspend fun save(progress: ProgressEntity) {
        requireValidKindColumns(progress)
        dao.save(progress)
    }

    override suspend fun cachedFor(bookId: String): ProgressEntity? =
        dao.byBookId(bookId)

    override fun observe(bookId: String): Flow<ProgressEntity?> = dao.observe(bookId)

    override suspend fun delete(bookId: String) = dao.delete(bookId)
}

class RoomDeviceRepository @Inject constructor(
    private val dao: DeviceDao,
    private val newDeviceId: () -> String,
) : DeviceRepository {

    /**
     * First access generates via [newDeviceId] (injected supplier, default
     * [com.nireliburu.core.identity.DeviceId.newDeviceId]) and persists;
     * every later call returns the persisted value unchanged.
     *
     * Concurrent first calls are safe: [DeviceDao.insert] is IGNORE, so a
     * single row wins, and the value is read back afterwards — the id
     * returned always equals the persisted one, whoever loses the race.
     */
    override suspend fun getOrCreate(): String {
        dao.get()?.deviceId?.let { return it }
        dao.insert(DeviceEntity(deviceId = newDeviceId()))
        return requireNotNull(dao.get()).deviceId
    }
}
