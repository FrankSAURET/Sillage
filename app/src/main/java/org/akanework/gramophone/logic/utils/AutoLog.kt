/*
 *     Copyright (C) 2026 Frank SAURET
 *
 *     Sillage is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Sillage is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.akanework.gramophone.logic.utils

import android.content.Context
import android.os.Bundle
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sillage : journal persistant des connexions à la session (Android Auto, voiture, notification…).
 * Logcat ne garde qu'une heure environ : ce fichier privé survit, et il est joint à l'export du
 * journal (Réglages > Expérimental). Taille bornée : au-delà de [MAX_BYTES], seule la seconde
 * moitié est gardée.
 */
object AutoLog {
    private const val TAG = "SillageAuto"
    private const val FILE_NAME = "auto_log.txt"
    private const val MAX_BYTES = 128 * 1024
    private val lock = Any()
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT)

    fun file(context: Context) = File(context.applicationContext.filesDir, FILE_NAME)

    fun log(context: Context, message: String, error: Throwable? = null) {
        if (error != null) Log.w(TAG, message, error) else Log.i(TAG, message)
        try {
            synchronized(lock) {
                val f = file(context)
                if (f.length() > MAX_BYTES) {
                    val text = f.readText()
                    val cut = text.indexOf('\n', text.length / 2).let { if (it < 0) 0 else it + 1 }
                    f.writeText(text.substring(cut))
                }
                val line = buildString {
                    append(format.format(Date())).append(' ').append(message)
                    if (error != null) append(" | ").append(error.javaClass.simpleName)
                        .append(": ").append(error.message)
                    append('\n')
                }
                f.appendText(line)
            }
        } catch (e: Exception) {
            Log.w(TAG, "écriture du journal impossible", e)
        }
    }

    /** Contenu du journal, vide s'il n'existe pas. */
    fun read(context: Context): String = try {
        synchronized(lock) { file(context).takeIf { it.exists() }?.readText() ?: "" }
    } catch (e: Exception) {
        "lecture impossible : $e"
    }

    /** Résumé lisible d'un Bundle d'indices (rootHints, connectionHints). */
    fun describe(extras: Bundle?): String {
        if (extras == null || extras.isEmpty) return "{}"
        return extras.keySet().sorted().joinToString(", ", "{", "}") { key ->
            @Suppress("DEPRECATION")
            "${key.substringAfterLast('.')}=${extras.get(key)}"
        }
    }
}
