package ir.vinor.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeedTypeTest {

    @Test
    fun validatePublishRequiresTypePhotoAndMoshaShare() {
        assertEquals("نوع سند را انتخاب کنید.", DeedType.validatePublish("", null, 1))
        assertEquals("برای انتشار، حداقل یک عکس از ملک لازم است.", DeedType.validatePublish("single_deed", null, 0))
        assertEquals("برای سند مشاع، درصد سهم را وارد کنید.", DeedType.validatePublish("mosha", "", 1))
        assertEquals(
            "درصد سهم مشاع باید بیشتر از صفر و حداکثر ۱۰۰ باشد.",
            DeedType.validatePublish("mosha", "0", 1),
        )
        assertEquals(
            "درصد سهم مشاع باید بیشتر از صفر و حداکثر ۱۰۰ باشد.",
            DeedType.validatePublish("mosha", "120", 1),
        )
        assertNull(DeedType.validatePublish("mosha", "25.5", 1))
        assertNull(DeedType.validatePublish("qolnameh", null, 2))
    }

    @Test
    fun badgeLabelPrefersServerLabel() {
        val land = JSONObject().put("deed_type", "qolnameh").put("deed_type_label", "قولنامه‌ای")
        assertEquals("قولنامه‌ای", DeedType.labelFrom(land))
        assertEquals("تک‌برگ", DeedType.labelFrom(JSONObject().put("deed_type", "single_deed")))
    }

    @Test
    fun migratedDefaultIsNotPreselected() {
        val migrated = JSONObject()
            .put("deed_type", "other")
            .put("deed_type_source", "default")
            .put("deed_type_choice", "")
        assertEquals("", DeedType.choiceFrom(migrated))
        val mapped = JSONObject()
            .put("deed_type", "single_deed")
            .put("deed_type_source", "mapped")
        assertEquals("single_deed", DeedType.choiceFrom(mapped))
    }

    @Test
    fun persianErrorCodesHaveMessages() {
        assertEquals("نوع سند را انتخاب کنید.", DeedType.messageFor("deed_type_required"))
        assertTrue(DeedType.userMessage(JSONObject().put("error_code", "deed_docs_required"), "x").contains("مدارک"))
        assertEquals("مدارک تأیید شد", DeedType.reviewLabel(JSONObject().put("deed_docs_review", "approved")))
        assertEquals(
            "مدارک در انتظار بررسی",
            DeedType.reviewLabel(JSONObject().put("deed_docs_review_label", "مدارک در انتظار بررسی")),
        )
    }

    @Test
    fun persianShareDigitsAreAccepted() {
        assertEquals(40.0, DeedType.parseShare("۴۰")!!, 0.0)
        assertEquals(12.5, DeedType.parseShare("۱۲٫۵".replace("٫", "."))!!, 0.0)
    }
}
