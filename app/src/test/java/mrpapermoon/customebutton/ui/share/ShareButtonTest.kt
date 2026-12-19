package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModelStore
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.CompletableDeferred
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
import mrpapermoon.customebutton.qr.ZxingQrGenerator
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.DeliveryReport
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.contacts.ContactInviteActor
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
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
        val actor = ShareButtonActor(
            repository = repository,
            buttonId = button.id,
            pressButton = { error("Unexpected press") },
            invitation = InvitationActor(clipboard = { copiedLinks += it }, shareInvitation = { sharedLinks += it }),
            qrGenerator = {
                encodedLinks += it
                testQr
            },
        )
        val vm = ShareButtonViewModel(actor)
        store.put("share", vm)
        runCurrent()
        val link = "customebutton://join/owner-id?name=%D0%AF%20%26%2B%3F%23"
        assertEquals(link, vm.viewState.value.linkState.link)
        vm.onEvent(InvitationEvent.OnShareClick(link))
        vm.onEvent(InvitationEvent.OnCopyClick(link))
        runCurrent()
        assertEquals(listOf(link), sharedLinks)
        assertEquals(listOf(link), copiedLinks)
        assertEquals(listOf(link), encodedLinks)
        assertNotNull(vm.viewState.value.qr)
        assertEquals(1, dao.observeAll().first().size)
    }

    @Test
    fun pressRequiresReadyButtonIgnoresDoubleTapAndAllowsRetryAfterFailure() = runTest(dispatcher) {
        val repository = ButtonRepositoryImpl(MemoryDao(), Remote())
        repository.add(button.toEntity())
        val calls = mutableListOf<String>()
        val firstRequest = CompletableDeferred<DeliveryReport>()
        val actor = ShareButtonActor(
            repository = repository,
            buttonId = button.id,
            invitation = InvitationActor(clipboard = {}, shareInvitation = {}),
            qrGenerator = { testQr },
            pressButton = { id ->
                calls += id
                when (calls.size) {
                    1 -> firstRequest.await()
                    2 -> DeliveryReport(1, 0)
                    3 -> DeliveryReport(0, 0)
                    else -> DeliveryReport(1, 1)
                }
            },
        )
        val vm = ShareButtonViewModel(actor)
        store.put("share", vm)

        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        val ready = vm.viewState.value
        assertEquals(true, ready.canPress)
        assertEquals(emptyList<String>(), calls)

        vm.onEvent(ShareButtonEvent.Press)
        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        assertEquals(ready.copy(isSending = true), vm.viewState.value)
        assertEquals(listOf(button.id), calls)

        firstRequest.completeExceptionally(IllegalStateException("Unavailable"))
        runCurrent()
        assertEquals(UiError.State, (vm.viewState.value.effect as InvitationEffect.Failure).error)
        vm.onEvent(InvitationEvent.MessageShown)
        runCurrent()
        assertEquals(ready, vm.viewState.value)

        repeat(2) {
            vm.onEvent(ShareButtonEvent.Press)
            runCurrent()
            assertEquals(ready, vm.viewState.value)
        }
        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        assertEquals(UiError.Server, (vm.viewState.value.effect as InvitationEffect.Failure).error)
        vm.onEvent(InvitationEvent.MessageShown)
        runCurrent()
        assertEquals(ready, vm.viewState.value)
        assertEquals(List(4) { button.id }, calls)
    }

    @Test
    fun contactInvitationEncodesTheDisplayNameInQrAndSharedText() = runTest(dispatcher) {
        val person = Contact("firebaseUserId", "Я &+?#")
        val contacts = object : ContactRepository {
            override suspend fun contacts() = emptyList<Contact>()
            override suspend fun myContact() = person
            override suspend fun connect(person: Contact) = error("Unused")
        }
        val sharedLinks = mutableListOf<String>()
        val copiedLinks = mutableListOf<String>()
        val actor = ContactInviteActor(
            repository = contacts,
            invitation = InvitationActor(clipboard = { copiedLinks += it }, shareInvitation = { sharedLinks += it }),
            qrGenerator = ZxingQrGenerator(),
        )
        val vm = ContactInviteViewModel(actor)
        store.put("contact", vm)

        val state = vm.viewState.first { it.qr != null || it.linkState == InvitationLinkState.Failed }
        val link = checkNotNull(state.linkState.link)
        val qr = checkNotNull(state.qr)
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(qr.width, qr.height, qr.pixels)))
        assertEquals(person, state.person)
        assertEquals("customebutton://connect/firebaseUserId?name=%D0%AF%20%26%2B%3F%23", link)
        assertEquals(link, QRCodeReader().decode(bitmap).text)

        vm.onEvent(InvitationEvent.OnShareClick(link))
        vm.onEvent(InvitationEvent.OnCopyClick(link))
        runCurrent()
        assertEquals(listOf(link), sharedLinks)
        assertEquals(listOf(link), copiedLinks)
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
