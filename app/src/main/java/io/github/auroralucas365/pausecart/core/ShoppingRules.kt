package io.github.auroralucas365.pausecart.core

import java.math.BigDecimal
import java.math.RoundingMode

enum class Mode {
    OFF, ENTRY;

    companion object {
        fun fromStorage(value: String?): Mode = when (value) {
            "ENTRY", "CHECKOUT" -> ENTRY // Preserve opted-in platforms on upgrade.
            else -> OFF
        }
    }
}

data class Shop(val packageName: String, val name: String)
object Shops {
    val all = listOf(Shop("com.taobao.taobao", "淘宝"), Shop("com.jingdong.app.mall", "京东"), Shop("com.xunmeng.pinduoduo", "拼多多"))
    fun find(pkg: String) = all.find { it.packageName == pkg }
}

object Money {
    fun parseCents(input: String): Long? = try {
        val clean = input.trim().removePrefix("¥").removePrefix("￥").trim()
        if (!Regex("[0-9]{1,7}(?:\\.[0-9]{1,2})?").matches(clean)) null
        else BigDecimal(clean).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact().takeIf { it > 0 }
    } catch (_: Exception) { null }
    fun format(cents: Long) = BigDecimal.valueOf(cents, 2).toPlainString()
}

/** Times are monotonic elapsed milliseconds, never wall-clock dates. */
class VisitGate(private val newVisitAfter: Long = 30_000) {
    private data class Visit(var shown: Boolean = false, var leftAt: Long? = null)
    private val visits = mutableMapOf<String, Visit>()
    var active: String? = null
        private set
    fun foreground(pkg: String?, elapsed: Long) {
        if (pkg == active) return
        active?.let { visits.getOrPut(it) { Visit() }.leftAt = elapsed }
        active = pkg
        if (pkg != null) {
            val visit = visits.getOrPut(pkg) { Visit() }
            if (visit.leftAt?.let { elapsed - it >= newVisitAfter } == true) visit.shown = false
            visit.leftAt = null
        }
    }
    fun mayShow(pkg: String, wallTime: Long, passUntil: Long): Boolean =
        active == pkg && wallTime >= passUntil && visits[pkg]?.shown != true
    fun markShown(pkg: String) { visits.getOrPut(pkg) { Visit() }.shown = true }
    fun reset(pkg: String) { visits.remove(pkg) }
    fun resetAll() { visits.clear() }
}

object SharedText {
    fun link(text: String): String? = Regex("https?://[^\\s<>\"，。]+", RegexOption.IGNORE_CASE)
        .find(text.take(8000))?.value?.trimEnd(')', '）', ']', '】')
    fun title(text: String): String = text.take(2000).replace(Regex("https?://\\S+"), "").trim().take(120).ifBlank { "待考虑的商品" }
}

/** A screen tick can predate a just-inserted row. Clamp to its creation time. */
fun remainingTime(until: Long, now: Long, createdAt: Long = 0): String {
    val remaining = (until - maxOf(now, createdAt)).coerceAtLeast(0)
    val minutes = remaining / 60_000 + if (remaining % 60_000 == 0L) 0 else 1
    val hours = minutes / 60
    val tail = minutes % 60
    return when {
        hours == 0L -> "${minutes}分钟"
        tail == 0L -> "${hours}小时"
        else -> "${hours}小时${tail}分"
    }
}
