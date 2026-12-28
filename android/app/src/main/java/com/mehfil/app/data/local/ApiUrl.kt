package com.mehfil.app.data.local

object ApiUrl {
    fun normalize(raw: String, fallback: String = "http://10.0.2.2:3847"): String {
        var value = raw.trim().trimEnd('/')
        if (value.isBlank()) return fallback
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://$value"
        }
        val withoutScheme = value.substringAfter("://")
        if (!withoutScheme.contains(":")) {
            value = "$value:3847"
        }
        return value
    }
}
