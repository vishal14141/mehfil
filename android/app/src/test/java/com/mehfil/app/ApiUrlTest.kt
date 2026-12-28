package com.mehfil.app

import com.mehfil.app.data.local.ApiUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiUrlTest {
    @Test
    fun addsSchemeAndPortToBareMacIp() {
        assertEquals("http://192.168.1.10:3847", ApiUrl.normalize("192.168.1.10"))
    }

    @Test
    fun keepsFullUrl() {
        assertEquals("http://192.168.1.10:3847", ApiUrl.normalize("http://192.168.1.10:3847/"))
    }
}
