package com.example.mediabrowser

import android.Manifest
import android.app.DownloadManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.View
import android.webkit.*
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlBar: EditText
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        urlBar = findViewById(R.id.urlBar)
        progress = findViewById(R.id.progress)

        requestNotificationPermission()
        setupWebView()
        setupUi()

        webView.loadUrl(savedInstanceState?.getString("url") ?: "https://m.youtube.com")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }

    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(false)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView, url: String, favicon: Bitmap?) {
                urlBar.setText(url)
                progress.visibility = View.VISIBLE
            }
            override fun onPageFinished(v: WebView, url: String) {
                progress.visibility = View.GONE
            }
            override fun shouldOverrideUrlLoading(v: WebView, req: WebResourceRequest): Boolean {
                val scheme = req.url.scheme ?: return false
                return scheme != "http" && scheme != "https"   // block intent:// etc.
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
            }
        }

        // Fires when the browser hits a downloadable file (mp4, mp3, pdf, zip...)
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            confirmDownload(url, userAgent, contentDisposition, mimeType)
        }
    }

    private fun setupUi() {
        urlBar.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                event?.keyCode == KeyEvent.KEYCODE_ENTER) {
                webView.loadUrl(toUrl(urlBar.text.toString())); true
            } else false
        }
        findViewById<Button>(R.id.chipYoutube).setOnClickListener { webView.loadUrl("https://m.youtube.com") }
        findViewById<Button>(R.id.chipArchive).setOnClickListener { webView.loadUrl("https://archive.org/details/movies") }
        findViewById<Button>(R.id.chipVimeo).setOnClickListener { webView.loadUrl("https://vimeo.com") }
        findViewById<Button>(R.id.chipCC).setOnClickListener { webView.loadUrl("https://search.creativecommons.org") }
        findViewById<Button>(R.id.btnDownloads).setOnClickListener {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        }
    }

    private fun toUrl(input: String): String {
        val s = input.trim()
        return when {
            s.startsWith("http://") || s.startsWith("https://") -> s
            s.contains(".") && !s.contains(" ") -> "https://$s"
            else -> "https://www.google.com/search?q=" + Uri.encode(s)
        }
    }

    private fun confirmDownload(url: String, ua: String, cd: String?, mime: String?) {
        val fileName = URLUtil.guessFileName(url, cd, mime)
        AlertDialog.Builder(this)
            .setTitle("Download file?")
            .setMessage("$fileName\n\nOnly download content you have the right to save.")
            .setPositiveButton("Download") { _, _ -> enqueue(url, ua, cd, mime, fileName) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun enqueue(url: String, ua: String, cd: String?, mime: String?, fileName: String) {
        val req = DownloadManager.Request(Uri.parse(url)).apply {
            setMimeType(mime)
            addRequestHeader("User-Agent", ua)
            CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
            setTitle(fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
        }
        (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
        Toast.makeText(this, "Downloading $fileName", Toast.LENGTH_SHORT).show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("url", webView.url)
    }
}
