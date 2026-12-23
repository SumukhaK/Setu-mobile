package dev.setu.mobile

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AuditExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    // P15, phone: the export is byte for byte what `setu audit verify` has to read.
    @Test
    fun p15SharesAnExactCopyOfTheLog() {
        val log = folder.newFile("audit.jsonl").apply { writeText("{\"seq\":1}\n{\"seq\":2}\n") }

        val chooser = auditShareIntent(app, log)

        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        val uri = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals("${app.packageName}.files", uri.authority)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val shared = app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        assertEquals(log.readText(), String(shared))
    }

    @Test
    fun aMissingLogIsReported() {
        assertThrows(IOException::class.java) { auditShareIntent(app, File(folder.root, "missing.jsonl")) }
    }
}
