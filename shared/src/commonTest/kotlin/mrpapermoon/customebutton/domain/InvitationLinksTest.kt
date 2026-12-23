package mrpapermoon.customebutton.domain

import kotlin.test.Test
import kotlin.test.assertEquals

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
}
