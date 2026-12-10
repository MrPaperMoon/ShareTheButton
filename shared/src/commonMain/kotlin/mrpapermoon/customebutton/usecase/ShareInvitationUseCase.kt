package mrpapermoon.customebutton.usecase

/** Opens the platform share sheet with the invitation URI as plain text. */
fun interface ShareInvitationUseCase {
    suspend operator fun invoke(link: String)
}
