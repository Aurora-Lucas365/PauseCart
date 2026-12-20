package io.github.auroralucas365.pausecart

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import io.github.auroralucas365.pausecart.core.SharedText
import io.github.auroralucas365.pausecart.ui.PauseCartApp

data class ImportDraft(val title: String = "", val cents: Long? = null, val link: String = "", val source: String = "手动记录", val nonce: Long = System.nanoTime()) : java.io.Serializable
class MainActivity : ComponentActivity() {
    companion object { const val OPEN_LIST = "io.github.auroralucas365.pausecart.OPEN_LIST" }
    private var openList by mutableStateOf(false)
    private var incoming by mutableStateOf<ImportDraft?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        if(savedInstanceState == null) readIntent(intent)
        setContent { PauseCartApp(incoming, openList) { incoming=null; openList=false } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); readIntent(intent) }
    private fun readIntent(intent: Intent?) {
        when {
            intent?.action == OPEN_LIST -> openList = true
            intent?.action == Intent.ACTION_SEND && intent.type == "text/plain" -> {
                val text=intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().take(8000)
                incoming=ImportDraft(SharedText.title(text),link=SharedText.link(text).orEmpty(),source="分享导入")
            }
            intent?.hasExtra("capture_source") == true -> incoming=ImportDraft(
                source=intent.getStringExtra("capture_source").orEmpty().take(30))
        }
        intent?.removeExtra("capture_source"); intent?.removeExtra(Intent.EXTRA_TEXT)
    }
}
