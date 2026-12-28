package mrpapermoon.customebutton.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mrpapermoon.customebutton.data.database.ButtonDao
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.ButtonRepository

/** Stores created buttons in Room before publication and caches joined buttons with their ownership. */
class ButtonRepositoryImpl(
    private val dao: ButtonDao,
    private val remote: ButtonRemoteDataSource,
) : ButtonRepository {
    private val writes = Mutex()
    override val buttons = dao.observeAll().map { rows -> rows.map { it.toButton() } }

    override suspend fun get(id: String): SharedButton? = dao.find(id)?.toButton()

    override suspend fun add(button: SharedButton): SharedButton = writes.withLock {
        val row = button.toEntity(isOwned = true)
        val existing = dao.find(button.id)
        if (existing == null) {
            dao.insert(row)
        } else if (existing != row) {
            throw ButtonRepository.ButtonAlreadyExistException(button)
        }
        remote.save(button)
        button
    }

    override suspend fun join(buttonId: String, buttonName: String): SharedButton = writes.withLock {
        val row = requireNotNull(remote.fetch(buttonId)) { "Button not found" }
        require(row.id == buttonId && row.title == buttonName) { "Button name does not match" }
        remote.addToMyButtons(buttonId)
        dao.upsert(row)
        row.toButton()
    }

    override suspend fun load() = writes.withLock {
        val indexed = remote.myButtonIds().toSet()
        val local = dao.observeAll().first().associateBy { it.id }
        for (id in indexed - local.keys) remote.fetch(id)?.let { dao.upsert(it) }
        // Older installations have local buttons but no per-user index yet.
        for (row in local.values.filter { it.isOwned && it.id !in indexed }) {
            val existing = remote.fetch(row.id)
            if (existing == null) remote.save(row.toButton())
            else if (existing.isOwned) remote.addToMyButtons(row.id)
        }
    }
}
