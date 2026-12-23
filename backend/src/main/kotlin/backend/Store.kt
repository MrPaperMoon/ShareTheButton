package backend

import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.util.UUID

private const val BUTTON_COLUMNS = "b.id, b.color, b.title, b.action_text, b.notification_text"
internal const val RELEASE_PACKAGE = "mrpapermoon.customebutton"
private const val DEBUG_PACKAGE = "$RELEASE_PACKAGE.debug"

/** Single-node transactional store. Its blocking methods run on the server's I/O dispatcher. */
class Store(path: String) : AutoCloseable {
    private val db: Connection

    init {
        require(path.isNotBlank())
        val filename = if (path == ":memory:") path else {
            val file = Path.of(path).toAbsolutePath().normalize()
            Files.createDirectories(file.parent)
            file.toString()
        }
        db = DriverManager.getConnection("jdbc:sqlite:$filename")
        try {
            db.createStatement().use { sql ->
                sql.execute("PRAGMA busy_timeout = 5000")
                sql.execute("PRAGMA foreign_keys = ON")
                sql.execute("PRAGMA journal_mode = WAL")
            }
            write {
                val version = checkNotNull(one("PRAGMA user_version") { getInt(1) })
                check(version in 0..3) { "Unsupported database schema version" }
                if (version == 0) createSchema()
                if (version < 3) addDevicePackage()
            }
        } catch (failure: Throwable) {
            db.close()
            throw failure
        }
    }

    // Both earlier schemas restricted all deliveries to the release package.
    private fun addDevicePackage() {
        db.createStatement().use { sql ->
            sql.execute(
                """ALTER TABLE devices ADD COLUMN package_name TEXT NOT NULL DEFAULT '$RELEASE_PACKAGE'
                   CHECK(package_name IN ('$RELEASE_PACKAGE', '$DEBUG_PACKAGE'))"""
            )
            sql.execute("PRAGMA user_version = 3")
        }
    }

    private fun createSchema() {
        val schema = listOf(
            """CREATE TABLE users (
                   id TEXT PRIMARY KEY NOT NULL, subject TEXT NOT NULL UNIQUE,
                   name TEXT NOT NULL CHECK(length(name) BETWEEN 1 AND 80)
               )""",
            // A single canonical row describes the relationship for both people.
            """CREATE TABLE contacts (
                   first TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                   second TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                   PRIMARY KEY(first, second), CHECK(first < second)
               )""",
            "CREATE INDEX contacts_by_second ON contacts(second, first)",
            """CREATE TABLE buttons (
                   id TEXT PRIMARY KEY NOT NULL,
                   owner TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                   color INTEGER NOT NULL,
                   title TEXT NOT NULL CHECK(length(title) BETWEEN 1 AND 40),
                   action_text TEXT NOT NULL CHECK(length(action_text) BETWEEN 1 AND 24),
                   notification_text TEXT NOT NULL CHECK(length(notification_text) BETWEEN 1 AND 200)
               )""",
            """CREATE TABLE memberships (
                   uid TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                   button_id TEXT NOT NULL REFERENCES buttons(id) ON DELETE CASCADE,
                   PRIMARY KEY(uid, button_id)
               )""",
            "CREATE INDEX members_by_button ON memberships(button_id, uid)",
            """CREATE TABLE devices (
                   token TEXT PRIMARY KEY NOT NULL,
                   uid TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE
               )""",
            "CREATE INDEX devices_by_user ON devices(uid)",
            """CREATE TABLE request_budgets (
                   uid TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                   operation TEXT NOT NULL, window_start INTEGER NOT NULL, used INTEGER NOT NULL,
                   PRIMARY KEY(uid, operation)
               )""",
            "PRAGMA user_version = 1",
        )
        db.createStatement().use { statement -> schema.forEach(statement::execute) }
    }

    /** Subject comes exclusively from the verified identity provider. */
    fun register(subject: String, name: String?): Person = write {
        if (subject.isBlank() || subject.length > 512) throw ApiError(400)
        findUser(subject)?.let { return@write it }
        // Generate the fallback name independently from both the public and provider IDs.
        val label = name ?: "Guest ${UUID.randomUUID().toString().takeLast(12)}"
        checkText(label, 80)
        val person = Person(UUID.randomUUID().toString(), label)
        update("INSERT INTO users(id, subject, name) VALUES (?, ?, ?)", person.userId, subject, label)
        person
    }

    fun userForSubject(subject: String): Person = synchronized(db) {
        findUser(subject) ?: throw ApiError(401)
    }

    private fun findUser(subject: String) =
        one("SELECT id, name FROM users WHERE subject = ?", subject) { Person(getString(1), getString(2)) }

    fun contacts(uid: String): List<Person> = synchronized(db) {
        rows(
            """SELECT u.id, u.name FROM users u WHERE u.id IN (
                   SELECT second FROM contacts WHERE first = ?
                   UNION ALL SELECT first FROM contacts WHERE second = ?
               ) ORDER BY u.name COLLATE NOCASE, u.id""", uid, uid
        ) { Person(getString(1), getString(2)) }
    }

    fun connect(uid: String, peer: Person) {
        // Commit the attempt independently so a mismatch still consumes quota.
        write { consumeBudget(uid, "connect", 20) }
        write {
            if (uid == peer.userId) throw ApiError(400)
            if (!exists("SELECT 1 FROM users WHERE id = ? AND name = ?", peer.userId, peer.name)) {
                throw ApiError(404)
            }
            val first = minOf(uid, peer.userId)
            val second = maxOf(uid, peer.userId)
            if (exists("SELECT 1 FROM contacts WHERE first = ? AND second = ?", first, second)) return@write
            checkContactCapacity(uid)
            checkContactCapacity(peer.userId)
            update("INSERT INTO contacts(first, second) VALUES (?, ?)", first, second)
        }
    }

    private fun checkContactCapacity(uid: String) {
        val count = one("SELECT count(*) FROM contacts WHERE first = ? OR second = ?", uid, uid) { getInt(1) }!!
        if (count >= 500) throw ApiError(409)
    }

    fun buttons(uid: String): List<Button> = synchronized(db) {
        rows(
            """SELECT $BUTTON_COLUMNS FROM buttons b JOIN memberships m ON m.button_id = b.id
               WHERE m.uid = ? ORDER BY b.title COLLATE NOCASE, b.id""", uid
        ) { asButton() }
    }

    fun button(uid: String, id: String): Button = synchronized(db) {
        memberButton(uid, id)
    }

    private fun memberButton(uid: String, id: String): Button =
        one(
            """SELECT $BUTTON_COLUMNS FROM buttons b JOIN memberships m ON m.button_id = b.id
               WHERE m.uid = ? AND b.id = ?""", uid, id
        ) { asButton() } ?: throw ApiError(404)

    /**
     * Create a button and its owner's membership, or replace the owner's existing button.
     * Edits keep all memberships. Invalid fields leave the stored button unchanged.
     *
     * @throws ApiError for invalid fields (400), a different owner (404) or a full button list (409).
     */
    fun putButton(uid: String, button: Button): Button = write {
        if (runCatching { UUID.fromString(button.id).toString() }.getOrNull() != button.id) throw ApiError(400)
        checkText(button.title, 40)
        checkText(button.actionText, 24)
        checkText(button.notificationText, 200)
        val owner = one("SELECT owner FROM buttons WHERE id = ?", button.id) { getString(1) }
        if (owner == null) {
            checkButtonCapacity(uid)
            update(
                """INSERT INTO buttons(id, owner, color, title, action_text, notification_text)
                   VALUES (?, ?, ?, ?, ?, ?)""",
                button.id, uid, button.color, button.title, button.actionText, button.notificationText
            )
            update("INSERT INTO memberships(uid, button_id) VALUES (?, ?)", uid, button.id)
        } else {
            if (owner != uid) throw ApiError(404)
            update(
                """UPDATE buttons SET color = ?, title = ?, action_text = ?, notification_text = ?
                   WHERE id = ? AND owner = ?""",
                button.color, button.title, button.actionText, button.notificationText, button.id, uid
            )
        }
        button
    }

    fun joinButton(uid: String, id: String, name: String): Button {
        write { consumeBudget(uid, "join", 20) }
        return write {
            val button = one(
                "SELECT $BUTTON_COLUMNS FROM buttons b WHERE b.id = ? AND b.title = ?", id, name
            ) { asButton() } ?: throw ApiError(404)
            if (!exists("SELECT 1 FROM memberships WHERE uid = ? AND button_id = ?", uid, id)) {
                checkButtonCapacity(uid)
                update("INSERT INTO memberships(uid, button_id) VALUES (?, ?)", uid, id)
            }
            button
        }
    }

    private fun checkButtonCapacity(uid: String) {
        val count = one("SELECT count(*) FROM memberships WHERE uid = ?", uid) { getInt(1) }!!
        if (count >= 200) throw ApiError(409)
    }

    fun deleteButton(uid: String, id: String) = write {
        if (update("DELETE FROM buttons WHERE id = ? AND owner = ?", id, uid) == 0) throw ApiError(404)
    }

    /**
     * Bind [token] to [uid] and the Android application that obtained it.
     * Repeating a token refreshes its package without using another slot. A rotation releases
     * only this owner's [previousToken] in the same transaction. Failures leave all bindings intact.
     *
     * @param packageName Either `mrpapermoon.customebutton` (default) or `mrpapermoon.customebutton.debug`.
     * @throws ApiError for an invalid token or package (400), a token owned by another user
     * (409, device_token_in_use), or more than eight installations after rotation (409).
     */
    fun registerDevice(
        uid: String,
        token: String,
        previousToken: String? = null,
        packageName: String = RELEASE_PACKAGE,
    ) = write {
        if (packageName != RELEASE_PACKAGE && packageName != DEBUG_PACKAGE) throw ApiError(400)
        checkToken(token)
        val existing = one("SELECT uid FROM devices WHERE token = ?", token) { getString(1) }
        if (existing != null && existing != uid) throw ApiError(409, "device_token_in_use")
        if (previousToken != null && previousToken != token) {
            checkToken(previousToken)
            update("DELETE FROM devices WHERE uid = ? AND token = ?", uid, previousToken)
        }
        if (existing == uid) {
            update("UPDATE devices SET package_name = ? WHERE token = ?", packageName, token)
            return@write
        }
        val count = one("SELECT count(*) FROM devices WHERE uid = ?", uid) { getInt(1) }!!
        if (count >= 8) throw ApiError(409)
        update("INSERT INTO devices(uid, token, package_name) VALUES (?, ?, ?)", uid, token, packageName)
        Unit
    }

    fun unregisterDevice(uid: String, token: String) {
        write { update("DELETE FROM devices WHERE uid = ? AND token = ?", uid, token) }
    }

    private fun checkToken(token: String) {
        if (token.length !in 1..4096 || token.any { it !in '!'..'~' }) throw ApiError(400)
    }

    /**
     * Read the member's button and each eligible contact's token and package in one transaction.
     * Only contacts who also joined the button qualify.
     * Each accepted press spends one unit of the sender's quota, even when no device qualifies.
     * The caller sends the snapshot after this transaction commits.
     *
     * @throws ApiError for a missing membership (404), over 64 target devices (409) or exhausted quota (429).
     */
    fun preparePush(uid: String, id: String): PushDelivery = write {
        val button = memberButton(uid, id)
        consumeBudget(uid, "tap", 10)
        val devices = rows(
            """SELECT d.uid, d.token, d.package_name FROM devices d
               JOIN memberships m ON m.uid = d.uid
               WHERE m.button_id = ? AND d.uid IN (
                   SELECT second FROM contacts WHERE first = ?
                   UNION ALL SELECT first FROM contacts WHERE second = ?
               ) LIMIT 65""", id, uid, uid
        ) { PushDevice(getString(1), getString(2), getString(3)) }
        if (devices.size > 64) throw ApiError(409)
        PushDelivery(button, devices)
    }

    /** Atomic per-account, per-operation 60-second budget, shared by processes and restarts. */
    private fun consumeBudget(uid: String, operation: String, maximum: Int) {
        val accepted = update(
            """INSERT INTO request_budgets(uid, operation, window_start, used)
               VALUES (?, ?, unixepoch(), 1)
               ON CONFLICT(uid, operation) DO UPDATE SET
                   window_start = CASE WHEN window_start <= unixepoch()-60 THEN unixepoch() ELSE window_start END,
                   used = CASE WHEN window_start <= unixepoch()-60 THEN 1 ELSE used+1 END
               WHERE window_start <= unixepoch()-60 OR used < ?""", uid, operation, maximum
        )
        if (accepted == 0) throw ApiError(429)
    }

    private fun checkText(text: String, limit: Int) {
        if (text.isBlank() || text.length > limit || text.any(Char::isISOControl)) throw ApiError(400)
    }

    private fun ResultSet.asButton() = Button(
        id = getString("id"),
        color = getInt("color"),
        title = getString("title"),
        actionText = getString("action_text"),
        notificationText = getString("notification_text"),
    )

    private fun update(sql: String, vararg args: Any) = db.prepareStatement(sql).use { stmt ->
        args.forEachIndexed { index, arg -> stmt.setObject(index + 1, arg) }
        stmt.executeUpdate()
    }

    private fun <T> rows(sql: String, vararg args: Any, row: ResultSet.() -> T): List<T> =
        db.prepareStatement(sql).use { stmt ->
            args.forEachIndexed { index, arg -> stmt.setObject(index + 1, arg) }
            stmt.executeQuery().use { result -> buildList { while (result.next()) add(result.row()) } }
        }

    private fun <T> one(sql: String, vararg args: Any, row: ResultSet.() -> T): T? =
        rows(sql, *args, row = row).singleOrNull()

    private fun exists(sql: String, vararg args: Any) = one(sql, *args) { true } == true

    private fun <T> write(block: () -> T): T = synchronized(db) {
        db.createStatement().use { statement ->
            statement.execute("BEGIN IMMEDIATE")
            try {
                val value = block()
                statement.execute("COMMIT")
                value
            } catch (failure: Throwable) {
                runCatching { statement.execute("ROLLBACK") }.exceptionOrNull()?.let(failure::addSuppressed)
                throw failure
            }
        }
    }

    override fun close() = synchronized(db) { db.close() }
}
