package id.zayi.reader.data

import android.os.Build

/**
 * E-ink device check for the first-run theme (1.12.1). A fresh install
 * on an e-ink reader must start light, not dark: large black areas
 * ghost on e-ink, and the home screen is the first thing seen.
 *
 * The check is maker and brand first. Model names are only used when
 * the model word is specific to an e-ink line (HiBreak, BOOX). Plain
 * words like "Note" are never used: phones share them.
 */
private val EINK_MAKERS = listOf(
    "bigme", "onyx", "boox", "remarkable", "supernote", "ratta",
    "pocketbook", "kobo", "tolino", "meebook", "dasung", "eink",
    "e-ink", "inkbook", "boyue", "likebook",
)

private val EINK_MODELS = listOf(
    "hibreak", "boox", "bigme", "remarkable", "supernote",
    "pocketbook", "meebook",
)

fun isEinkDevice(
    manufacturer: String?, brand: String?, model: String?,
    device: String? = null, product: String? = null,
): Boolean {
    val makers = listOfNotNull(manufacturer, brand)
        .map { it.lowercase().trim() }
    if (makers.any { maker -> EINK_MAKERS.any { maker.contains(it) } }) {
        return true
    }
    val models = listOfNotNull(model, device, product)
        .map { it.lowercase().trim() }
    return models.any { name -> EINK_MODELS.any { name.contains(it) } }
}

/** This device, from the system build facts. */
fun isEinkDevice(): Boolean = isEinkDevice(
    Build.MANUFACTURER, Build.BRAND, Build.MODEL,
    Build.DEVICE, Build.PRODUCT,
)
