package ir.vinor.app

import android.widget.TextView
import androidx.core.view.isVisible
import org.json.JSONArray
import org.json.JSONObject

/** نوع سند آگهی و پیام‌های خطای انتشار/معامله — هم‌ارز وب. */
object DeedType {
    const val SINGLE = "single_deed"
    const val QOLNAMEH = "qolnameh"
    const val MOSHA = "mosha"
    const val OTHER = "other"
    const val PLACEHOLDER = "انتخاب کنید"

    data class Option(val value: String, val label: String)

    val options: List<Option> = listOf(
        Option(SINGLE, "تک‌برگ"),
        Option(QOLNAMEH, "قولنامه‌ای"),
        Option(MOSHA, "مشاع"),
        Option(OTHER, "سایر"),
    )

    val publishErrors: Map<String, String> = mapOf(
        "deed_type_required" to "نوع سند را انتخاب کنید.",
        "deed_share_required" to "برای سند مشاع، درصد سهم را وارد کنید.",
        "deed_share_invalid" to "درصد سهم مشاع باید بیشتر از صفر و حداکثر ۱۰۰ باشد.",
        "photos_required" to "برای انتشار، حداقل یک عکس از ملک لازم است.",
    )

    val dealErrors: Map<String, String> = mapOf(
        "deed_docs_required" to "برای ثبت معامله، ابتدا مدارک ملک را در ویرایش آگهی بارگذاری کنید.",
        "deed_docs_pending" to "مدارک این آگهی هنوز توسط پشتیبانی وینور بررسی نشده است.",
        "deed_docs_rejected" to "مدارک این آگهی رد شده است. پس از بارگذاری مجدد، منتظر بررسی پشتیبانی بمانید.",
    )

    private val reviewLabels: Map<String, String> = mapOf(
        "pending" to "مدارک در انتظار بررسی",
        "approved" to "مدارک تأیید شد",
        "rejected" to "مدارک رد شد",
    )

    fun labelOf(code: String?): String =
        options.firstOrNull { it.value == (code ?: "") }?.label.orEmpty()

    fun normalize(value: String?): String? {
        val raw = value?.trim().orEmpty()
        return if (options.any { it.value == raw }) raw else null
    }

    fun optionsFrom(meta: JSONArray?): List<Option> {
        if (meta == null || meta.length() == 0) return options
        val out = mutableListOf<Option>()
        for (i in 0 until meta.length()) {
            val row = meta.optJSONObject(i) ?: continue
            val value = row.optString("value").trim()
            val label = row.optString("label").trim().ifBlank { labelOf(value) }
            if (normalize(value) != null && label.isNotBlank()) out.add(Option(value, label))
        }
        return out.ifEmpty { options }
    }

    fun labels(rows: List<Option> = options): List<String> =
        listOf(PLACEHOLDER) + rows.map { it.label }

    fun valueAt(rows: List<Option>, position: Int): String {
        val index = position - 1
        return rows.getOrNull(index)?.value.orEmpty()
    }

    fun positionOf(rows: List<Option>, value: String?): Int {
        val code = normalize(value) ?: return 0
        val index = rows.indexOfFirst { it.value == code }
        return if (index >= 0) index + 1 else 0
    }

    fun labelFrom(land: JSONObject?): String {
        if (land == null) return ""
        val given = land.optString("deed_type_label").trim()
        if (given.isNotBlank() && given != "null") return given
        return labelOf(normalize(land.optString("deed_type")))
    }

    fun bindBadge(view: TextView?, land: JSONObject?) {
        if (view == null) return
        val label = labelFrom(land)
        view.isVisible = label.isNotBlank()
        if (label.isNotBlank()) view.text = label
    }

    fun parseShare(raw: String?): Double? {
        val text = foldDigits(raw.orEmpty())
            .replace(",", ".")
            .replace("٪", "")
            .replace("%", "")
            .trim()
        if (text.isBlank()) return null
        return text.toDoubleOrNull()
    }

    fun validatePublish(deedType: String?, shareRaw: String?, photoCount: Int): String? {
        val code = normalize(deedType)
        if (code == null) return publishErrors.getValue("deed_type_required")
        if (code == MOSHA) {
            val share = parseShare(shareRaw)
            if (share == null) return publishErrors.getValue("deed_share_required")
            if (share <= 0.0 || share > 100.0) return publishErrors.getValue("deed_share_invalid")
        }
        if (photoCount < 1) return publishErrors.getValue("photos_required")
        return null
    }

    fun messageFor(errorCode: String?): String? {
        val key = errorCode?.trim().orEmpty()
        if (key.isBlank()) return null
        return publishErrors[key] ?: dealErrors[key]
    }

    fun userMessage(payload: JSONObject?, fallback: String): String {
        messageFor(payload?.optString("error_code"))?.let { return it }
        val err = payload?.optString("error")?.trim().orEmpty()
        if (err.isNotBlank() && err != "null") return err
        val msg = payload?.optString("message")?.trim().orEmpty()
        if (msg.isNotBlank() && msg != "null") return msg
        return fallback
    }

    fun reviewLabel(item: JSONObject?): String {
        if (item == null) return ""
        val given = item.optString("deed_docs_review_label").trim()
        if (given.isNotBlank() && given != "null") return given
        return reviewLabels[item.optString("deed_docs_review").trim().lowercase()].orEmpty()
    }

    fun choiceFrom(land: JSONObject?): String {
        if (land == null) return ""
        if (land.has("deed_type_choice") && !land.isNull("deed_type_choice")) {
            return normalize(land.optString("deed_type_choice")).orEmpty()
        }
        val source = land.optString("deed_type_source").trim().lowercase()
        if (source == "default") return ""
        return normalize(land.optString("deed_type")).orEmpty()
    }

    private fun foldDigits(raw: String): String {
        val fa = "۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩"
        val en = "01234567890123456789"
        val chars = raw.toCharArray()
        for (i in chars.indices) {
            val idx = fa.indexOf(chars[i])
            if (idx >= 0) chars[i] = en[idx]
        }
        return String(chars)
    }
}
