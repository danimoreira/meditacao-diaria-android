package org.hablarcondios.meditacaodiaria

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var errorMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        ReminderReceiver.createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_PERMISSION_REQUEST)
        }
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
        }
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                if (uri.scheme == "https" && uri.host == SITE_HOST) return false
                openExternal(uri)
                return true
            }
            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                progress.visibility = View.VISIBLE
                errorMessage.visibility = View.GONE
                webView.visibility = View.VISIBLE
            }
            override fun onPageFinished(view: WebView, url: String) { progress.visibility = View.GONE }
            @Suppress("DEPRECATION")
            override fun onReceivedError(view: WebView, code: Int, description: String, failingUrl: String) {
                if (view.url == failingUrl) showLoadError()
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) showLoadError()
            }
        }
        if (savedInstanceState != null) webView.restoreState(savedInstanceState) else webView.loadUrl(DAILY_URL)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(250, 248, 243))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(12), dp(8))
        }
        val title = TextView(this).apply {
            text = "Meditação diária"
            textSize = 20f
            setTextColor(Color.rgb(55, 48, 40))
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
            gravity = Gravity.CENTER_VERTICAL
        }
        val calendar = Button(this).apply {
            text = "Calendário"
            contentDescription = "Abrir calendário de meditações"
            setOnClickListener { webView.loadUrl(CALENDAR_URL) }
        }
        val reminder = Button(this).apply {
            text = "⏰"
            contentDescription = "Configurar lembrete diário"
            setOnClickListener { showReminderOptions() }
        }
        val refresh = Button(this).apply {
            text = "↻"
            textSize = 22f
            contentDescription = "Atualizar meditação"
            setOnClickListener { webView.reload() }
        }
        header.addView(title)
        header.addView(reminder)
        header.addView(calendar)
        header.addView(refresh)
        root.addView(header)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            visibility = View.GONE
        }
        root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))
        webView = WebView(this).apply {
            setBackgroundColor(Color.rgb(250, 248, 243))
            contentDescription = "Texto da meditação diária"
        }
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        errorMessage = TextView(this).apply {
            text = "Não foi possível carregar a meditação. Verifique sua conexão e toque aqui para tentar novamente."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            visibility = View.GONE
        }
        errorMessage.setOnClickListener { webView.loadUrl(DAILY_URL) }
        root.addView(errorMessage, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun showLoadError() {
        progress.visibility = View.GONE
        webView.visibility = View.GONE
        errorMessage.visibility = View.VISIBLE
    }

    private fun showReminderOptions() {
        val prefs = getSharedPreferences(ReminderReceiver.PREFERENCES, MODE_PRIVATE)
        val enabled = prefs.getBoolean(ReminderReceiver.KEY_ENABLED, false)
        val hour = prefs.getInt(ReminderReceiver.KEY_HOUR, 20)
        val minute = prefs.getInt(ReminderReceiver.KEY_MINUTE, 0)
        val choices = if (enabled) arrayOf("Alterar horário (atual: %02d:%02d)".format(hour, minute), "Desativar lembrete")
            else arrayOf("Ativar lembrete diário (%02d:%02d)".format(hour, minute), "Escolher horário")
        AlertDialog.Builder(this)
            .setTitle("Lembrete de leitura")
            .setItems(choices) { _, which ->
                if (enabled && which == 1) {
                    prefs.edit().putBoolean(ReminderReceiver.KEY_ENABLED, false).apply()
                    ReminderReceiver.cancel(this)
                    Toast.makeText(this, "Lembrete desativado", Toast.LENGTH_SHORT).show()
                } else if (!enabled && which == 0) {
                    saveAndScheduleReminder(hour, minute)
                } else {
                    TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                        saveAndScheduleReminder(selectedHour, selectedMinute)
                    }, hour, minute, true).show()
                }
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun saveAndScheduleReminder(hour: Int, minute: Int) {
        getSharedPreferences(ReminderReceiver.PREFERENCES, MODE_PRIVATE).edit()
            .putBoolean(ReminderReceiver.KEY_ENABLED, true)
            .putInt(ReminderReceiver.KEY_HOUR, hour)
            .putInt(ReminderReceiver.KEY_MINUTE, minute)
            .apply()
        ReminderReceiver.schedule(this, hour, minute)
        Toast.makeText(this, "Lembrete diário definido para %02d:%02d".format(hour, minute), Toast.LENGTH_LONG).show()
    }

    private fun openExternal(uri: Uri) {
        try { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Não há aplicativo disponível para abrir este link", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST = 41
        private const val SITE_HOST = "hablarcondios.org"
        private const val DAILY_URL = "https://hablarcondios.org/pt/meditacao-diaria/"
        private const val CALENDAR_URL = "https://hablarcondios.org/pt/calendario/"
    }
}
