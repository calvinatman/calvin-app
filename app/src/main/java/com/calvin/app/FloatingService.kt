package com.calvin.app

import android.animation.*
import android.app.*
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.util.TypedValue
import android.view.*
import android.view.animation.*
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs

class FloatingService : Service() {
    private var wm: WindowManager? = null
    private var box: View? = null
    private val loops = mutableListOf<Animator>()
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("calvin", "Calvin", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "calvin")
            .setContentTitle("Calvin chal raha hai")
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .build()
        startForeground(1, n)
        showButton()
        return START_STICKY
    }

    private fun removeButton() {
        loops.forEach { it.cancel() }
        loops.clear()
        box?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        box = null
    }

    private fun buzz(p: SharedPreferences) {
        if (!p.getBoolean("vibrate", true)) return
        try {
            getSystemService(Vibrator::class.java)
                .vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    private fun openPicker(p: SharedPreferences) {
        if (p.getInt("picker", 0) == 0) {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        } else {
            startActivity(Intent(this, PickerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun osc(v: View, prop: String, a: Float, b: Float, dur: Long,
                    ip: TimeInterpolator = AccelerateDecelerateInterpolator()): ObjectAnimator =
        ObjectAnimator.ofFloat(v, prop, a, b).apply {
            duration = dur.coerceAtLeast(100)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = ip
        }

    private fun startAnim(tv: View, p: SharedPreferences, sizePx: Int, baseAlpha: Float) {
        val mode = p.getInt("anim", 1)
        if (mode == 0) return
        val speed = p.getInt("speed", 5).coerceIn(1, 10)
        val k = p.getInt("intensity", 50) / 50f
        val dur = 2600L / speed
        val list = mutableListOf<ObjectAnimator>()
        when (mode) {
            1 -> { list += osc(tv, "scaleX", 1f, 1f + 0.25f * k, dur); list += osc(tv, "scaleY", 1f, 1f + 0.25f * k, dur) }
            2 -> list += osc(tv, "alpha", baseAlpha, baseAlpha * 0.3f, dur)
            3 -> list += osc(tv, "translationY", 0f, -sizePx * 0.2f * k, dur / 2, DecelerateInterpolator())
            4 -> list += ObjectAnimator.ofFloat(tv, "rotation", 0f, 360f).apply {
                duration = dur * 2; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator() }
            5 -> list += osc(tv, "rotation", -15f * k, 15f * k, dur / 3)
            6 -> { list += osc(tv, "translationY", 0f, -sizePx * 0.18f * k, dur)
                   list += osc(tv, "translationX", -sizePx * 0.1f * k, sizePx * 0.1f * k, dur * 3 / 2) }
            7 -> list += ObjectAnimator.ofPropertyValuesHolder(tv,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1f + 0.3f * k, 1f, 1f + 0.2f * k, 1f, 1f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1f + 0.3f * k, 1f, 1f + 0.2f * k, 1f, 1f)).apply {
                duration = dur * 3 / 2; repeatCount = ValueAnimator.INFINITE }
        }
        list.forEach { it.start(); loops += it }
    }

    private fun showButton() {
        val w = getSystemService(WINDOW_SERVICE) as WindowManager
        wm = w
        removeButton()
        val p = getSharedPreferences("calvin", MODE_PRIVATE)
        val d = resources.displayMetrics.density
        val sizePx = (p.getInt("size", 56) * d).toInt()
        val pad = (sizePx * 0.4f).toInt()
        val win = sizePx + pad * 2
        val color = Opts.colors[p.getInt("color", 0).coerceIn(0, Opts.colors.size - 1)]
        val shapeIdx = p.getInt("shape", 0)
        val baseAlpha = p.getInt("opacity", 85) / 100f

        val tv = TextView(this).apply {
            text = Opts.icons[p.getInt("icon", 0).coerceIn(0, Opts.icons.size - 1)]
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx * 0.45f)
            setTextColor(if (color == Color.WHITE) Color.BLACK else Color.WHITE)
            background = GradientDrawable().apply {
                setShape(if (shapeIdx == 0) GradientDrawable.OVAL else GradientDrawable.RECTANGLE)
                cornerRadius = if (shapeIdx == 1) sizePx * 0.28f else 0f
                setColor(color)
            }
            alpha = baseAlpha
        }
        val frame = FrameLayout(this)
        frame.addView(tv, FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER))

        val lp = WindowManager.LayoutParams(win, win,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = p.getInt("x", 20)
        lp.y = p.getInt("y", 400)

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f
        var moved = false; var longFired = false
        val longRun = Runnable {
            if (!moved) {
                longFired = true
                buzz(p)
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY
                    moved = false; longFired = false
                    frame.animate().scaleX(0.85f).scaleY(0.85f).setDuration(90).start()
                    if (p.getBoolean("longpress", true)) handler.postDelayed(longRun, 550)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt()
                    val dy = (e.rawY - ty).toInt()
                    if (!moved && (abs(dx) > 12 || abs(dy) > 12)) {
                        moved = true
                        handler.removeCallbacks(longRun)
                    }
                    if (moved) {
                        lp.x = sx + dx; lp.y = sy + dy
                        try { w.updateViewLayout(frame, lp) } catch (_: Exception) {}
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longRun)
                    frame.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    if (moved) {
                        var fx = lp.x
                        if (p.getBoolean("snap", true)) {
                            val sw = resources.displayMetrics.widthPixels
                            fx = if (lp.x + win / 2 < sw / 2) -pad else sw - win + pad
                            ValueAnimator.ofInt(lp.x, fx).apply {
                                duration = 200
                                addUpdateListener {
                                    lp.x = it.animatedValue as Int
                                    try { w.updateViewLayout(frame, lp) } catch (_: Exception) {}
                                }
                                start()
                            }
                        }
                        p.edit().putInt("x", fx).putInt("y", lp.y).apply()
                    } else if (e.action == MotionEvent.ACTION_UP && !longFired) {
                        buzz(p)
                        openPicker(p)
                    }
                }
            }
            true
        }
        w.addView(frame, lp)
        box = frame
        startAnim(tv, p, sizePx, baseAlpha)
    }

    override fun onDestroy() {
        removeButton()
        super.onDestroy()
    }
}
