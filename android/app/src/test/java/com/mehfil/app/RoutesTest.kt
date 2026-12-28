package com.mehfil.app

import com.mehfil.app.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {
    @Test
    fun buildsAddaRoutes() {
        assertEquals("adda/abc", Routes.adda("abc"))
        assertEquals("room/abc", Routes.room("abc"))
        assertEquals("shop/abc", Routes.shop("abc"))
    }
}
