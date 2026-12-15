package app.aaps

import app.aaps.core.interfaces.resources.LanguageTag

/**
 * The language Android should show AAPS in, as a BCP 47 tag, or null for the phone's language.
 *
 * [stored] is the effective AAPS language setting (`StringKey.GeneralLanguage`), with its old values
 * fixed up by [LanguageTag]. Preferences resolves simple-mode defaults before this is called. The
 * caller applies the tag through AppCompat so it works on Android versions before per-app languages
 * were added to the platform.
 */
internal fun appLanguageTag(stored: String): String? = LanguageTag.of(stored)
