package bg.anastasov.aptechka

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import bg.anastasov.aptechka.data.Store
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

/**
 * Gives the medicines to the app „Изследвания“ (and only to it), so they do not have to be typed twice there.
 * Sends the ones with an intake plan and the vitamins: name, form, dose, times, for whom, since when.
 */
class ExportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val caller = callingActivity?.packageName
        if (caller != CALLER) { setResult(RESULT_CANCELED); finish(); return }
        try { if (intent?.action == ACTION_ALL) sendAll() else send() } catch (e: Throwable) {
            // Never crash: tell „Изследвания“ what went wrong instead.
            setResult(RESULT_OK, Intent().putExtra("error", e.javaClass.simpleName + ": " + (e.message ?: "")))
        }
        finish()
    }

    /** Всичко наведнъж (за пренасяне в „Изследвания“): aptechka.json и снимките в един .zip. */
    private fun sendAll() {
        val dir = java.io.File(cacheDir, "export").apply { deleteRecursively(); mkdirs() }
        val zip = java.io.File(dir, "aptechka.zip")
        java.util.zip.ZipOutputStream(zip.outputStream().buffered()).use { z ->
            val data = java.io.File(filesDir, "aptechka.json")
            z.putNextEntry(java.util.zip.ZipEntry("aptechka.json"))
            if (data.exists()) data.inputStream().use { it.copyTo(z) } else z.write("{}".toByteArray())
            z.closeEntry()
            Store.photoDir(this).listFiles()?.filter { it.isFile }?.forEach { f ->
                z.putNextEntry(java.util.zip.ZipEntry("photos/" + f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "bg.anastasov.aptechka.files", zip)
        grantUriPermission(CALLER, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        setResult(RESULT_OK, Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    private fun send() {
        val db = Store.load(this)
        val names = db.members.associate { it.id to it.name }
        val out = JSONArray()
        db.meds.filter { it.plan != null || it.cat == "Витамини" }.forEach { m ->
            out.put(JSONObject().apply {
                put("name", m.name)
                put("form", m.form.title)
                put("cat", m.cat)
                put("member", names[m.owner] ?: "")
                m.plan?.let { p ->
                    put("amount", p.amount); put("unit", m.form.unit)
                    put("times", JSONArray(p.times.map { "%02d:%02d".format(it / 60, it % 60) }))
                }
                put("since", Instant.ofEpochMilli(m.added).atZone(ZoneId.systemDefault()).toLocalDate().toString())
                put("note", m.note)
            })
        }
        setResult(RESULT_OK, Intent().putExtra("meds", out.toString()))
    }

    companion object {
        const val CALLER = "bg.anastasov.izsledvaniya"
        const val ACTION_ALL = "bg.anastasov.aptechka.EXPORT_ALL"
    }
}
