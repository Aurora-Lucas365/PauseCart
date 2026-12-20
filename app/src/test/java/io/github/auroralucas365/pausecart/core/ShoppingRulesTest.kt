package io.github.auroralucas365.pausecart.core

import org.junit.Assert.*
import org.junit.Test

class ShoppingRulesTest {
    private val taobao = "com.taobao.taobao"
    @Test fun newItemNeverShowsAnExtraMinuteAndRoundingHonorsBoundaries() {
        val created = 50_000L
        val due = created + 24 * 60 * 60_000L
        assertEquals("24小时", remainingTime(due, created - 14_999, created))
        assertEquals("24小时", remainingTime(due, created, created))
        assertEquals("1小时1分", remainingTime(due, due - 3_600_001))
        assertEquals("1分钟", remainingTime(due, due - 1))
        assertEquals("0分钟", remainingTime(due, due + 1))
    }

    @Test fun migrationPreservesOnlyOptedInPlatforms() {
        assertEquals(Mode.ENTRY, Mode.fromStorage("CHECKOUT"))
        assertEquals(Mode.ENTRY, Mode.fromStorage("ENTRY"))
        listOf(null, "", "OFF", "unknown").forEach { assertEquals(Mode.OFF, Mode.fromStorage(it)) }
    }
    @Test fun invalidAndFractionalMoneyCannotBeSilentlyRounded() {
        assertEquals(101L, Money.parseCents("1.01"))
        assertEquals(100L, Money.parseCents("￥1"))
        listOf("0", "-1", "NaN", "1.001", "99999999", "1,000", "1e9").forEach { assertNull(Money.parseCents(it)) }
    }
    @Test fun entryShowsOnceWithinAVisit() {
        val gate=VisitGate(); gate.foreground(taobao,1000)
        assertTrue(gate.mayShow(taobao,1_000_000,0)); gate.markShown(taobao)
        gate.foreground(taobao,4000)
        assertFalse(gate.mayShow(taobao,1_100_000,0))
    }
    @Test fun shortSwitchDoesNotRepeatButThirtySecondsAwayStartsNewVisit() {
        val gate=VisitGate(); gate.foreground(taobao,1000); gate.markShown(taobao)
        gate.foreground(null,2000); gate.foreground(taobao,31_999)
        assertFalse(gate.mayShow(taobao,1_000_000,0))
        gate.foreground(null,40_000); gate.foreground(taobao,70_000)
        assertTrue(gate.mayShow(taobao,1_000_000,0))
    }
    @Test fun passesAreExplicitAndIndependentBetweenApps() {
        val gate=VisitGate(); val jd=Shops.all[1].packageName
        gate.foreground(taobao,0)
        assertFalse(gate.mayShow(taobao,1000,1001))
        assertTrue(gate.mayShow(taobao,1001,1001))
        gate.markShown(taobao); gate.foreground(jd,10)
        assertTrue(gate.mayShow(jd,1000,0))
    }
    @Test fun modeChangeAndEndPassCanResetOnlyTheirOwnVisit() {
        val gate=VisitGate(); gate.foreground(taobao,0); gate.markShown(taobao)
        gate.reset(taobao)
        assertTrue(gate.mayShow(taobao,1000,0))
        gate.markShown(taobao); gate.reset(Shops.all[1].packageName)
        assertFalse(gate.mayShow(taobao,1000,0))
        gate.resetAll(); assertTrue(gate.mayShow(taobao,1000,0))
    }
    @Test fun shareImportDoesNotInventProductDetails() {
        assertEquals("https://item.example/a", SharedText.link("看看 https://item.example/a，喜欢吗"))
        assertNull(SharedText.link("复制口令 ABC123"))
        assertTrue(SharedText.title("https://item.example/a").isNotBlank())
        assertTrue(SharedText.title("a".repeat(500)).length <= 120)
    }
}
