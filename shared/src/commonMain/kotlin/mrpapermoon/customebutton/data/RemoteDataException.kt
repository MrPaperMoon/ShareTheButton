package mrpapermoon.customebutton.data

/** A remote provider, transport or response failure. */
open class RemoteDataException(message: String, cause: Throwable? = null) : Exception(message, cause)
