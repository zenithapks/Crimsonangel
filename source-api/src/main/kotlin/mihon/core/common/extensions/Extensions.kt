package mihon.core.common.extensions

import kotlinx.serialization.json.JsonObject
import okhttp3.Headers

val JsonObject.Companion.EMPTY: JsonObject
    get() = JsonObject(emptyMap())

val Headers.Companion.EMPTY: Headers
    get() = Headers.Builder().build()

val String.Companion.EMPTY: String
    get() = ""
