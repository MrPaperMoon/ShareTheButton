package mrpapermoon.customebutton.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import mrpapermoon.customebutton.data.database.ButtonEntity
import kotlinx.coroutines.CancellationException
import mrpapermoon.customebutton.entity.SharedButton

/**
 * Opens the standalone Room database for debug invitations.
 *
 * @param context Context used to locate the database on the device.
 * @return A local invitation source for the debug variant.
 */
internal fun createButtonRemoteDataSource(context: Context): ButtonRemoteDataSource {
    return StubButtonRemoteDataSource(openRemoteDatabase(context).buttons())
}

internal fun openRemoteDatabase(context: Context): StubButtonDatabase =
    Room.databaseBuilder<StubButtonDatabase>(context.applicationContext, "button_remote_stub.db")
        .addMigrations(object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE new_buttons (id TEXT NOT NULL PRIMARY KEY, color INTEGER NOT NULL, title TEXT NOT NULL, actionText TEXT NOT NULL, notificationText TEXT NOT NULL, isOwned INTEGER NOT NULL)")
                db.execSQL("INSERT OR REPLACE INTO new_buttons SELECT id, color, title, actionText, notificationText, 1 FROM remote_buttons ORDER BY rowid")
                db.execSQL("CREATE TABLE remote_user_buttons (id TEXT NOT NULL PRIMARY KEY)")
                db.execSQL("INSERT INTO remote_user_buttons SELECT id FROM new_buttons")
                db.execSQL("DROP TABLE remote_buttons")
                db.execSQL("ALTER TABLE new_buttons RENAME TO remote_buttons")
            }
        }).build()

/** Standalone backend for the single simulated debug user. */
internal class StubButtonRemoteDataSource(private val dao: RemoteButtonDao) : ButtonRemoteDataSource {
    override suspend fun save(button: SharedButton) = dao.saveOwned(
        RemoteButtonEntity(button.id, button.color.toLong(), button.title, button.actionText, button.notificationText)
    )
    override suspend fun fetch(buttonId: String): ButtonEntity? = dao.find(buttonId)?.let {
        ButtonEntity(it.id, it.color.toInt(), it.title, it.actionText, it.notificationText, isOwned = it.isOwned)
    }
    override suspend fun addToMyButtons(buttonId: String) {
        requireNotNull(dao.find(buttonId))
        dao.addMembership(DebugMembership(buttonId))
    }
    override suspend fun myButtonIds() = dao.ids()
}

@Entity(tableName = "remote_buttons")
internal data class RemoteButtonEntity(
    @PrimaryKey val id: String,
    val color: Long,
    val title: String,
    val actionText: String,
    val notificationText: String,
    val isOwned: Boolean = true,
)

@Entity(tableName = "remote_user_buttons")
internal data class DebugMembership(@PrimaryKey val id: String)

@Dao
internal interface RemoteButtonDao {
    @Transaction
    suspend fun saveOwned(button: RemoteButtonEntity) {
        upsert(button)
        addMembership(DebugMembership(button.id))
    }
    @Upsert suspend fun addMembership(row: DebugMembership)
    @Upsert suspend fun upsert(button: RemoteButtonEntity)
    @Query("SELECT * FROM remote_buttons WHERE id = :id") suspend fun find(id: String): RemoteButtonEntity?
    @Query("SELECT id FROM remote_user_buttons") suspend fun ids(): List<String>
}

@Database(entities = [RemoteButtonEntity::class, DebugMembership::class], version = 2, exportSchema = false)
internal abstract class StubButtonDatabase : RoomDatabase() {
    abstract fun buttons(): RemoteButtonDao
}
