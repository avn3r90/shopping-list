package pl.shoplist

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.system.exitProcess

object CrashHandler {
    const val EXTRA_TRACE = "extra_crash_trace"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = Log.getStackTraceString(throwable)
            Log.e("ShopListCrash", "Uncaught exception on thread ${thread.name}", throwable)
            val launched = runCatching {
                val intent = Intent(appContext, CrashActivity::class.java).apply {
                    putExtra(EXTRA_TRACE, "Thread: ${thread.name}\n\n$trace")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                appContext.startActivity(intent)
            }.isSuccess

            if (launched) {
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(1)
            } else {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}

class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val trace = intent.getStringExtra(CrashHandler.EXTRA_TRACE) ?: "Brak szczegółów błędu"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F1412"))
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad * 2, pad, pad)
        }

        val title = TextView(this).apply {
            text = "Wystąpił błąd uruchamiania"
            textSize = 20f
            setTextColor(Color.parseColor("#FF6B6B"))
            setTypeface(null, Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "Skopiuj poniższy log i prześlij go, aby naprawić problem:"
            textSize = 14f
            setTextColor(Color.parseColor("#A4B3AC"))
            val top = (8 * resources.displayMetrics.density).toInt()
            setPadding(0, top, 0, top * 2)
        }

        val copyBtn = Button(this).apply {
            text = "Kopiuj szczegóły błędu"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("ShopList Crash", trace))
                Toast.makeText(this@CrashActivity, "Skopiowano do schowka", Toast.LENGTH_SHORT).show()
            }
        }

        val restartBtn = Button(this).apply {
            text = "Spróbuj ponownie"
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                if (launch != null) startActivity(launch)
                finish()
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            val traceView = TextView(this@CrashActivity).apply {
                text = trace
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(Color.parseColor("#E9F0EC"))
                setTextIsSelectable(true)
            }
            addView(traceView)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(copyBtn)
        root.addView(restartBtn)
        root.addView(scroll)
        setContentView(root)
    }
}
