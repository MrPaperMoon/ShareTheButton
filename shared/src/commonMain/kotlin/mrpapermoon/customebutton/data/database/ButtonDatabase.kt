package mrpapermoon.customebutton.data.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** Removes the obsolete invitation token from version 1. */
@DeleteColumn(tableName = "buttons", columnName = "shareToken")
class RemoveInvitationColumn : AutoMigrationSpec

/** Local buttons. Rows created before version 3 use the neutral message icon. */
@Database(
    entities = [ButtonEntity::class],
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = RemoveInvitationColumn::class),
        AutoMigration(from = 2, to = 3),
    ],
)
@ConstructedBy(ButtonDatabaseConstructor::class)
abstract class ButtonDatabase : RoomDatabase() {
    /** Returns the DAO for the local buttons table. */
    abstract fun buttons(): ButtonDao
}

/** Room-generated constructor for each supported target. */
expect object ButtonDatabaseConstructor : RoomDatabaseConstructor<ButtonDatabase> {
    /** Creates the generated [ButtonDatabase] implementation for the current target. */
    override fun initialize(): ButtonDatabase
}

/**
 * Builds a local Room database with bundled SQLite and the I/O dispatcher.
 *
 * @param builder Platform-configured Room builder with the database location.
 * @return The configured database instance.
 * @throws IllegalArgumentException If the Room builder is misconfigured.
 * @throws IllegalStateException If the generated Room implementation cannot be constructed or required builder
 *     configuration is missing.
 */
@Throws(IllegalArgumentException::class, IllegalStateException::class)
fun buildButtonDatabase(builder: RoomDatabase.Builder<ButtonDatabase>): ButtonDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
