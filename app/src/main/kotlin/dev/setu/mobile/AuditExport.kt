package dev.setu.mobile

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

private const val EXPORT_DIRECTORY = "audit-export"
private const val EXPORT_NAME = "setu-device-audit.jsonl"

/**
 * Copies [log] to the cache and returns a share intent for the copy, so the
 * receiving app never gets access to the SDK's own directory.
 */
@Throws(IOException::class)
fun auditShareIntent(context: Context, log: File): Intent {
    val copy = File(File(context.cacheDir, EXPORT_DIRECTORY), EXPORT_NAME)
    log.copyTo(copy, overwrite = true)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", copy)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(EXPORT_NAME, uri)
    return Intent.createChooser(send, context.getString(R.string.audit_share_title))
}
