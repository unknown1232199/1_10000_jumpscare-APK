package com.unknown.foxyiswatching

object ChanceParser {
    fun parse(raw: String): Double = try {
        val value = raw.trim()
        val p = if (value.contains("/")) {
            val parts = value.split("/")
            require(parts.size == 2)
            parts[0].trim().toDouble() / parts[1].trim().toDouble()
        } else value.toDouble()
        if (p.isFinite()) p.coerceIn(0.0, 1.0) else 0.0001
    } catch (_: Exception) { 0.0001 }

    fun isValid(raw: String): Boolean = try {
        val value = raw.trim()
        val p = if (value.contains("/")) {
            val parts = value.split("/")
            require(parts.size == 2)
            val denominator = parts[1].trim().toDouble()
            require(denominator > 0.0)
            parts[0].trim().toDouble() / denominator
        } else value.toDouble()
        p.isFinite() && p in 0.0..1.0
    } catch (_: Exception) { false }
}
