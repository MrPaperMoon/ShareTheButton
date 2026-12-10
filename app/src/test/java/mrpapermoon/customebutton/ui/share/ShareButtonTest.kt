package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mrpapermoon.customebutton.data.ButtonRemoteDataSource
import mrpapermoon.customebutton.data.ButtonRepositoryImpl
import mrpapermoon.customebutton.data.database.ButtonDao
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShareButtonTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun qrClipboardAndShareSheetUseTheSameEncodedLink() = runTest(dispatcher) {
        val dao = MemoryDao()
        val remote = Remote()
        val repository = ButtonRepositoryImpl(dao, remote)
        repository.add(button.toEntity())
        val sharedLinks = mutableListOf<String>()
        val copiedLinks = mutableListOf<String>()
        val encodedLinks = mutableListOf<String>()
        val vm = ShareButtonViewModel(
            repository,
            button.id,
            shareInvitation = { sharedLinks += it },
            clipboard = { copiedLinks += it },
            qrGenerator = {
                encodedLinks += it
                testQr
            }
        ).also { store.put("share", it) }
        runCurrent()
        val link = "customebutton://join/owner-id?name=%D0%AF%20%26%2B%3F%23"
        assertEquals(link, vm.viewState.value.linkState.link)
        vm.onEvent(ShareButtonEvent.OnShareClick(link))
        vm.onEvent(ShareButtonEvent.OnCopyClick(link))
        runCurrent()
        assertEquals(listOf(link), sharedLinks)
        assertEquals(listOf(link), copiedLinks)
        assertEquals(listOf(link), encodedLinks)
        assertNotNull(vm.viewState.value.qr)
        assertEquals(1, dao.observeAll().first().size)
    }

    private val testQr = QrImage(width = 1, height = 1, pixels = intArrayOf(0))

    private val button = SharedButton("owner-id", 0xFF9DE0C3.toInt(), "Я &+?#", "SOS", "Notice")

    private class Remote : ButtonRemoteDataSource {
        override suspend fun save(button: SharedButton) = Unit
        override suspend fun fetch(buttonId: String): ButtonEntity? = null
        override suspend fun myButtonIds() = emptyList<String>()
        override suspend fun addToMyButtons(buttonId: String) = Unit
    }

    private class MemoryDao : ButtonDao {
        private val rows = MutableStateFlow<List<ButtonEntity>>(emptyList())
        override fun observeAll() = rows
        override suspend fun find(id: String) = rows.value.find { it.id == id }
        override suspend fun insert(button: ButtonEntity) { rows.value += button }
        override suspend fun upsert(button: ButtonEntity) {
            rows.value = rows.value.filterNot { it.id == button.id } + button
        }
    }
}
