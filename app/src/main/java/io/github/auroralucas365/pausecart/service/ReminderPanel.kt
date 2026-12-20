package io.github.auroralucas365.pausecart.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import io.github.auroralucas365.pausecart.core.Shop

internal fun Context.attachPanel(
    shop: Shop, preview: Boolean, close: () -> Unit, capture: () -> Unit, allow: () -> Unit
): View {
    val dp = resources.displayMetrics.density
    fun d(value: Int) = (value * dp).toInt()
    val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val paper = Color.parseColor(if (dark) "#202C25" else "#FFFFFF")
    val ink = Color.parseColor(if (dark) "#E5EEE9" else "#20352D")
    val muted = Color.parseColor(if (dark) "#A9B7AE" else "#627169")
    val accent = Color.parseColor(if (dark) "#92D1AC" else "#30674F")
    fun bg(fill: Int, outline: Boolean = false) = GradientDrawable().apply { setColor(fill); cornerRadius = d(24).toFloat(); if(outline) setStroke(d(1), accent) }
    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(24),d(10),d(24),d(24)); background = bg(paper) }
    val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    heading.addView(TextView(this).apply { text = if(preview) "缓购  /  窗口测试" else "缓购  /  ${shop.name}"; textSize = 13f; setTextColor(accent) }, LinearLayout.LayoutParams(0,-2,1f))
    heading.addView(Button(this).apply { text = "×"; textSize = 22f; setTextColor(muted); background = null; contentDescription = "关闭本次提醒"; setOnClickListener { close() } }, LinearLayout.LayoutParams(d(48),d(48)))
    panel.addView(heading)
    fun label(text: String, size: Float, color: Int) { panel.addView(TextView(this).apply { this.text=text; textSize=size; setTextColor(color); setPadding(0,0,0,d(12)); if(size>=22) setTypeface(null,Typeface.BOLD) }) }
    label(if (preview) "提醒窗口显示正常" else "这次想买什么？", 24f, ink)
    label(if (preview) "打开已选的购物 App，就能看到这样的提醒。" else "先记下来，等想清楚了再决定。", 15f, muted)
    fun button(text: String, primary: Boolean, action: () -> Unit) {
        panel.addView(Button(this).apply { this.text=text; textSize=15f; isAllCaps=false; stateListAnimator=null; elevation=0f; setTextColor(if(primary) (if(dark) Color.parseColor("#123425") else Color.WHITE) else accent); background=bg(if(primary) accent else paper, !primary); minHeight=d(52); setPadding(d(10),d(8),d(10),d(8)); setOnClickListener { action() } }, LinearLayout.LayoutParams(-1,-2).apply { topMargin=d(10) })
    }
    if (preview) button("完成测试", true, close)
    else {
        button("记入冷静清单", true, capture)
        button("继续逛 · 15 分钟不提醒", false, allow)
    }
    val scroll = ScrollView(this).apply { addView(panel); background=bg(paper) }
    val width = (resources.displayMetrics.widthPixels-d(32)).coerceAtMost(d(420))
    scroll.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec((resources.displayMetrics.heightPixels*.72).toInt(),View.MeasureSpec.AT_MOST))
    val manager = getSystemService(WindowManager::class.java)
    // Android 15+ lays the overlay out behind the navigation bar for target 35.
    val bottomInset = if (Build.VERSION.SDK_INT >= 35) {
        manager.currentWindowMetrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
    } else 0
    val params = WindowManager.LayoutParams(width,scroll.measuredHeight,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_DIM_BEHIND,
        PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        dimAmount = 0.18f
        y = d(16) + bottomInset
    }
    manager.addView(scroll,params)
    return scroll
}
