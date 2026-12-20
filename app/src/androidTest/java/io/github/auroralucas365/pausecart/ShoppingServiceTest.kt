package io.github.auroralucas365.pausecart

import android.app.UiAutomation
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import io.github.auroralucas365.pausecart.core.Mode
import io.github.auroralucas365.pausecart.data.Preferences
import io.github.auroralucas365.pausecart.service.ShoppingService
import io.github.auroralucas365.pausecart.service.ServiceRuntime
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ShoppingServiceTest {
    @Test fun separateAppColdEntryAndExit() = withService { _,automation ->
        waitFor { ShoppingService.overlayVisible }
        assertEquals(InstrumentationRegistry.getInstrumentation().targetContext.packageName+".test", ServiceRuntime.state.value.lastPackage)
        val elapsed = ServiceRuntime.state.value.latencyMs!!
        android.util.Log.d("PauseCartTest", "Fixture event to window attach: $elapsed ms")
        assertTrue("Receipt-to-window delay exceeds 2 seconds", elapsed < 2000)
        awaitButton(automation,"继续逛 · 15 分钟不提醒").recycle()
        screenshot(automation,"07-separate-app-entry.png")
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        ctx.startActivity(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        waitFor { !ShoppingService.overlayVisible }
    }
    @Test fun entryModeChangesAndPauseApplyImmediately() = withService { prefs,automation ->
        val pkg=InstrumentationRegistry.getInstrumentation().targetContext.packageName+".test"
        waitFor { ShoppingService.overlayVisible }
        awaitButton(automation,"继续逛 · 15 分钟不提醒").recycle()
        screenshot(automation,"06-entry-window.png")
        prefs.setMode(pkg,Mode.OFF)
        waitFor { !ShoppingService.overlayVisible }
        prefs.setMode(pkg,Mode.ENTRY)
        waitFor { ShoppingService.overlayVisible }
        prefs.paused=true
        waitFor { !ShoppingService.overlayVisible }
        prefs.paused=false
        waitFor { ShoppingService.overlayVisible }
        awaitButton(automation,"继续逛 · 15 分钟不提醒").let { assertTrue(it.performAction(AccessibilityNodeInfo.ACTION_CLICK)); it.recycle() }
        waitFor { prefs.passUntil(pkg)>System.currentTimeMillis() && !ShoppingService.overlayVisible }
        prefs.endPass(pkg)
        waitFor { ShoppingService.overlayVisible }
    }
    @Test fun captureOpensLocalFormAndDismissesWindow() = withService { _, automation ->
        waitFor { ShoppingService.overlayVisible }
        awaitButton(automation,"记入冷静清单").let {
            assertTrue(it.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            it.recycle()
        }
        waitFor { !ShoppingService.overlayVisible }
        awaitComposeText(automation, "先记下来")
        screenshot(automation,"08-capture.png")
    }

    @Test fun disabledSelectionDoesNotReopenOnBackgroundEvents() = withService { prefs, automation ->
        waitFor { ShoppingService.overlayVisible }
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        prefs.setMode(ctx.packageName+".test", Mode.OFF)
        waitFor { !ShoppingService.overlayVisible }
        ctx.startActivity(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        awaitComposeText(automation, "缓购")
        prefs.setMode(ctx.packageName+".test", Mode.ENTRY)
        Thread.sleep(500)
        assertFalse(ShoppingService.overlayVisible)
    }

    @Test fun quickSettingsPausesAndResumes() {
        // The Android 15 AOSP emulator exposes these SystemUI controls to the test shell.
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT == 35)
        withService { prefs, automation ->
            val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
            val tile = "$pkg/$pkg.service.PauseTileService"
            fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(
                automation.executeShellCommand("cmd statusbar $command")
            ).bufferedReader().use { it.readText() }
            waitFor { ShoppingService.overlayVisible }
            prefs.setMode("com.taobao.taobao", Mode.ENTRY)
            waitFor { ShoppingService.overlayVisible }
            try {
                shell("add-tile $tile")
                shell("expand-settings")
                Thread.sleep(1500)
                shell("click-tile $tile")
                waitFor { prefs.paused && !ShoppingService.overlayVisible }
                shell("click-tile $tile")
                waitFor { !prefs.paused }
            } finally {
                shell("collapse")
                shell("remove-tile $tile")
            }
        }
    }

    // Compose exposes virtual descendants. The framework View text search used for
    // the native overlay does not enumerate those descendants on all versions.
    private fun awaitComposeText(automation: UiAutomation, text: String) {
        val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        fun contains(node: AccessibilityNodeInfo, depth: Int): Boolean {
            if (node.isVisibleToUser && node.text?.toString() == text) return true
            if (depth >= 32) return false
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                try { if (contains(child, depth + 1)) return true }
                finally { child.recycle() }
            }
            return false
        }
        waitFor {
            automation.windows.any { window ->
                val root = window.root ?: return@any false
                try { root.packageName == pkg && contains(root, 0) }
                finally { root.recycle() }
            }
        }
    }

    private fun withService(body: (Preferences,UiAutomation)->Unit) {
        val instrumentation=InstrumentationRegistry.getInstrumentation(); val ctx=instrumentation.targetContext
        val automation=instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        automation.serviceInfo=automation.serviceInfo.apply { flags=flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        fun shell(command: String)=ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).bufferedReader().use { it.readText().trim() }
        val previous=shell("settings get secure enabled_accessibility_services").takeUnless { it=="null" }.orEmpty()
        check(previous.matches(Regex("[A-Za-z0-9._/:]*")))
        val own="${ctx.packageName}/io.github.auroralucas365.pausecart.service.ShoppingService"
        val prefs=Preferences(ctx)
        try {
            prefs.reset(); prefs.consent=true; prefs.setMode(ctx.packageName+".test",Mode.ENTRY)
            shell("settings put secure enabled_accessibility_services ${if(previous.isBlank()) own else "$previous:$own"}")
            shell("settings put secure accessibility_enabled 1")
            waitFor { ShoppingService.connected }
            ctx.startActivity(Intent().setClassName(ctx.packageName+".test","io.github.auroralucas365.pausecart.fixture.ShoppingFixtureActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            body(prefs,automation)
        } finally {
            prefs.reset()
            if(previous.isBlank()) shell("settings delete secure enabled_accessibility_services") else shell("settings put secure enabled_accessibility_services $previous")
            if(own !in previous.split(':')) waitFor { !ShoppingService.connected }
            ctx.startActivity(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }
    }
    private fun screenshot(automation: UiAutomation,name: String) {
        Thread.sleep(200)
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("mkdir -p /data/local/tmp/pausecart-screenshots")).use { it.readBytes() }
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("screencap -p /data/local/tmp/pausecart-screenshots/$name")).use { it.readBytes() }
    }
    private fun awaitButton(automation: UiAutomation,text: String): AccessibilityNodeInfo {
        val end=SystemClock.elapsedRealtime()+5000
        while(SystemClock.elapsedRealtime()<end) { find(automation,text)?.let { return it }; Thread.sleep(50) }
        error("Overlay button not laid out: ${automation.windows.map { it.type to it.title }}")
    }
    private fun find(automation: UiAutomation,text: String): AccessibilityNodeInfo? {
        for(window in automation.windows) { val root=window.root ?: continue; val nodes=root.findAccessibilityNodeInfosByText(text); root.recycle(); val target=nodes.firstOrNull { it.text?.toString()==text && it.isVisibleToUser }; nodes.filter { it!==target }.forEach { it.recycle() }; if(target!=null) return target }
        return null
    }
    private fun waitFor(condition: ()->Boolean) {
        val end=SystemClock.elapsedRealtime()+5000
        while(SystemClock.elapsedRealtime()<end) { if(condition()) return; Thread.sleep(50) }
        fail("Local fixture condition timed out: ${ShoppingService.debugDiagnostic}; not a merchant compatibility result")
    }
}
