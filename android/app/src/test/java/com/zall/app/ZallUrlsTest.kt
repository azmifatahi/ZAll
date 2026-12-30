package com.zall.app

import com.zall.app.util.ZallUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZallUrlsTest {

    @Test
    fun profileUrl_trimsTrailingSlash() {
        assertEquals(
            "https://zall.example.com/u/azmi",
            ZallUrls.profileUrl("azmi", "https://zall.example.com/"),
        )
    }

    @Test
    fun whatsappUrl_stripsPlusSpacesAnd00Prefix() {
        assertEquals("https://wa.me/201000000000", ZallUrls.whatsappUrl("+20 100-000-0000"))
        assertEquals("https://wa.me/201000000000", ZallUrls.whatsappUrl("00201000000000"))
    }

    @Test
    fun telUrl_keepsLeadingPlusAndDigitsOnly() {
        assertEquals("tel:+201000000000", ZallUrls.telUrl("+20 100 000 0000"))
    }

    @Test
    fun usernameValidation_matchesDbCheck() {
        assertTrue(ZallUrls.isValidUsername("azmi_01"))
        assertFalse(ZallUrls.isValidUsername("ab"))
        assertFalse(ZallUrls.isValidUsername("Azmi"))
        assertFalse(ZallUrls.isValidUsername("azmi-1"))
    }
}
