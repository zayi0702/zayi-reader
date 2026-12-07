package id.zayi.reader.data

/**
 * The usual books server. It is set inside the app so sign-in asks
 * for an ID and password only. The address is public. It is not a
 * secret. A different address can be set under Advanced on the
 * sign-in screen or in Settings. A saved different address wins.
 */
const val DEFAULT_SERVER_URL = "https://books.zayi.my.id"

/** Saved address if there is one, else the usual address. */
fun resolveServerUrl(stored: String?): String {
    val clean = stored?.trim()?.trimEnd('/') ?: ""
    return clean.ifBlank { DEFAULT_SERVER_URL }
}

/**
 * What the Advanced address field shows: empty when the usual
 * address is in use, so it is never on screen. Only a saved
 * different address shows.
 */
fun advancedServerField(saved: String?): String {
    val clean = saved?.trim()?.trimEnd('/') ?: ""
    return if (clean.isBlank() || clean == DEFAULT_SERVER_URL) "" else clean
}

/**
 * Clean an address typed under Advanced. Empty means the usual
 * address. A missing scheme means https.
 */
fun cleanServerInput(raw: String): String {
    val clean = raw.trim().trimEnd('/')
    return when {
        clean.isEmpty() -> DEFAULT_SERVER_URL
        clean.startsWith("https://") || clean.startsWith("http://") -> clean
        else -> "https://$clean"
    }
}
