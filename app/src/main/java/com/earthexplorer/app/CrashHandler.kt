package com.earthexplorer.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Process
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

object CrashHandler {
    private const val TAG = "EarthExplorerCrash"
    const val EXTRA_STACKTRACE = "extra_stacktrace"
    private val SECRET_PATTERN = Regex(
        """(Bearer\s+[A-Za-z0-9._\-]+|nvapi-[A-Za-z0-9._\-]+|sk-[A-Za-z0-9._\-]+|gsk_[A-Za-z0-9._\-]+)""",
        RegexOption.IGNORE_CASE
    )

    private fun sanitizeTrace(raw: String): String =
        SECRET_PATTERN.replace(raw, "[REDACTED]").take(12_000)

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = sanitizeTrace(
                    StringWriter().also { sw ->
                        throwable.printStackTrace(PrintWriter(sw))
                    }.toString()
                )
                Log.e(TAG, "Uncaught exception on ${thread.name}:\n$trace")
                val intent = Intent(appContext, CrashActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(EXTRA_STACKTRACE, trace)
                }
                appContext.startActivity(intent)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (_: Throwable) {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}

class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent.getStringExtra(CrashHandler.EXTRA_STACKTRACE).orEmpty()
            .ifBlank { "No stack trace captured." }

        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(pad, pad * 2, pad, pad * 2)
            setOnApplyWindowInsetsListener { v, insets ->
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
                    v.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom)
                } else {
                    @Suppress("DEPRECATION")
                    v.setPadding(
                        pad + insets.systemWindowInsetLeft,
                        pad + insets.systemWindowInsetTop,
                        pad + insets.systemWindowInsetRight,
                        pad + insets.systemWindowInsetBottom
                    )
                }
                insets
            }
        }

        val title = TextView(this).apply {
            text = "Earth Explorer encountered an error"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F2F6FA"))
            setPadding(0, 0, 0, pad / 2)
        }

        val copyBtn = Button(this).apply {
            text = "Copy Error Details"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Earth Explorer Crash", trace))
                Toast.makeText(this@CrashActivity, "Error details copied", Toast.LENGTH_SHORT).show()
            }
        }

        val restartBtn = Button(this).apply {
            text = "Restart App"
            setOnClickListener {
                val intent = Intent(this@CrashActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intent)
                finish()
            }
        }

        val traceView = TextView(this).apply {
            text = trace
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#FF8A8A"))
            setTextIsSelectable(true)
            setPadding(0, pad / 2, 0, 0)
        }

        val scroll = ScrollView(this).apply {
            addView(traceView)
        }

        root.addView(title)
        root.addView(copyBtn)
        root.addView(restartBtn)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        setContentView(root)
    }
}
