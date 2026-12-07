package cc.toolcrate.galene

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Galene has nothing to send: keep network code and the INTERNET permission out for good. */
class PrivacyTest {
    private val main = File("src/main")

    @Test fun noNetworkCode() {
        val banned = listOf("java.net", "HttpURLConnection", "okhttp", "Socket(", "WebView")
        main.walk().filter { it.extension == "kt" }.forEach { f ->
            val text = f.readText()
            banned.forEach { assertFalse("${f.name} mentions $it", text.contains(it)) }
        }
    }

    @Test fun internetPermissionIsRemoved() {
        val manifest = File(main, "AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android.permission.INTERNET" tools:node="remove""""))
    }
}
