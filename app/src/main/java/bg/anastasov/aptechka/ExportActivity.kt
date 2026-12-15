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
        if (caller != "bg.anastasov.izsledvaniya") { setResult(RESULT_CANCELED); finish(); return }
        try { send() } catch (e: Throwable) {
            // Never crash: tell „Изследвания“ what went wrong instead.
            setResult(RESULT_OK, Intent().putExtra("error", e.javaClass.simpleName + ": " + (e.message ?: "")))
        }
        finish()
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
}
