package mrpapermoon.customebutton.data.backend

import mrpapermoon.customebutton.data.RemoteDataException

/** Only the HTTP status and a short machine code belong in diagnostics. */
internal class ApiFailure(val status: Int, val code: String? = null) : RemoteDataException(
    if (code == null) "API returned HTTP $status" else "API returned HTTP $status ($code)"
)
