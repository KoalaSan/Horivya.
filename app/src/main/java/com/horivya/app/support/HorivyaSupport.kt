package com.horivya.app.support

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Optional donations ("Apoya Horivya"). Everything in Horivya stays free and
 * unlocked either way; this is only an external link for whoever wants to help.
 */
object HorivyaSupport {
    // TODO(Koala): pega aquí tu URL de Ko-fi, p. ej. "https://ko-fi.com/tunombre".
    // Mientras esté vacía, la app muestra «pronto» y no abre ningún enlace.
    const val KOFI_URL: String = ""

    val isConfigured: Boolean get() = KOFI_URL.isNotBlank()

    /** Opens the Ko-fi page in the browser. False if not configured or no browser. */
    fun open(context: Context): Boolean {
        if (!isConfigured) return false
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(KOFI_URL)))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
