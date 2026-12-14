package mrpapermoon.customebutton.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InvitationLinksTest {
    private val id = "123e4567-e89b-42d3-a456-426614174000"

    @Test
    fun generatedLinksRoundTripWithReservedCharactersAndUnicode() {
        val name = "Я &+?#=%20"
        val join = InvitationLinks.join(id, name)
        val connect = InvitationLinks.connect("uid+1", name)
        assertEquals(InvitationLink.Join(id, name), InvitationLinks.parse(join))
        assertEquals(InvitationLink.Connect("uid+1", name), InvitationLinks.parse(connect))
    }

    @Test
    fun decodesExistingInvitationsOnceAndIgnoresFragment() {
        assertEquals(
            InvitationLink.Join(id, "Я &+?#"),
            InvitationLinks.parse("customebutton://join/$id?name=%D0%AF%20%26%2B%3F%23"),
        )
        assertEquals(
            InvitationLink.Connect("uid", "A B"),
            InvitationLinks.parse("customebutton://connect/uid?extra=1&name=A%20B#part"),
        )
    }

    @Test
    fun rejectsMissingOrAmbiguousFieldsAndMalformedEscapes() {
        for (path in listOf(
            "uid", "uid?name=", "uid?name=%20", "uid?name=A&name=B", "uid?name=A&%6Eame=B",
            "uid?name=%", "uid?name=%GG", "?name=A", "%20?name=A", ".?name=A", "%2E%2E?name=A",
            "a/b?name=A", "a%2Fb?name=A",
        )) {
            assertEquals(InvitationLink.Invalid.Contact, InvitationLinks.parse("customebutton://connect/$path"), path)
        }
        for (path in listOf("bad-id?name=A", "${id.uppercase()}?name=A", "$id?name=A&name=B", "$id?name=%")) {
            assertEquals(InvitationLink.Invalid.Button, InvitationLinks.parse("customebutton://join/$path"), path)
        }
    }

    @Test
    fun ignoresUnrelatedLinks() {
        assertNull(InvitationLinks.parse("https://connect/id?name=A"))
        assertNull(InvitationLinks.parse("customebutton://other/id?name=A"))
        assertNull(InvitationLinks.parse("customebutton://connect.example/id?name=A"))
    }
}
