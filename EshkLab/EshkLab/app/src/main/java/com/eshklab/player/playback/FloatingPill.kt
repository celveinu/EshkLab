package com.eshklab.player.playback

import android.animation.LayoutTransition
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.eshklab.player.MainActivity
import com.eshklab.player.R
import com.eshklab.player.data.ArtLoader
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.min

/**
 * The "island": a liquid-glass pill drawn over other apps while EshkLab is in the background.
 * Tap it to expand the controls, tap the open icon to return to the app, swipe it up to hide it.
 * Needs the "Display over other apps" permission; without it nothing is shown.
 */
class FloatingPill(
    private val context: Context,
    private val player: ExoPlayer,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val density = context.resources.displayMetrics.density

    private fun dp(v: Int): Int = (v * density).toInt()

    private var attached = false
    private var expanded = false
    private var dismissed = false
    private var inForeground = true
    private var artUri: Uri? = null
    private var downY = 0f

    private val baseY: Int = run {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val bar = if (id > 0) context.resources.getDimensionPixelSize(id) else dp(24)
        bar + dp(6)
    }

    // ---- Views ----

    private val art = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setBackgroundColor(0x33FFFFFF)
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, dp(14).toFloat())
            }
        }
        setOnClickListener { openApp() }
    }

    private val title = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        maxWidth = dp(150)
    }

    private val artist = TextView(context).apply {
        setTextColor(0xB3FFFFFF.toInt())
        textSize = 12f
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        maxWidth = dp(150)
    }

    private fun iconButton(res: Int, description: String, onClick: () -> Unit): ImageButton =
        ImageButton(context).apply {
            setImageResource(res)
            setBackgroundColor(Color.TRANSPARENT)
            contentDescription = description
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(9), dp(9), dp(9), dp(9))
            setOnClickListener { onClick() }
        }

    private val playPauseTop = iconButton(R.drawable.ic_pill_play, "Play or pause") { togglePlay() }
    private val playPauseMain = iconButton(R.drawable.ic_pill_play, "Play or pause") { togglePlay() }
    private val prevButton = iconButton(R.drawable.ic_pill_prev, "Previous") { player.seekToPrevious() }
    private val nextButton = iconButton(R.drawable.ic_pill_next, "Next") { player.seekToNext() }
    private val openButton = iconButton(R.drawable.ic_pill_open, "Open EshkLab") { openApp() }

    private val controlsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        visibility = View.GONE
        addView(prevButton, LinearLayout.LayoutParams(dp(52), dp(46)))
        addView(playPauseMain, LinearLayout.LayoutParams(dp(60), dp(46)))
        addView(nextButton, LinearLayout.LayoutParams(dp(52), dp(46)))
        addView(openButton, LinearLayout.LayoutParams(dp(52), dp(46)))
    }

    private val topRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(art, LinearLayout.LayoutParams(dp(40), dp(40)))
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, dp(6), 0)
            addView(title)
            addView(artist)
        }
        addView(texts, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(playPauseTop, LinearLayout.LayoutParams(dp(40), dp(40)))
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = glassBackground()
        setPadding(dp(10), dp(8), dp(10), dp(8))
        layoutTransition = LayoutTransition().apply {
            enableTransitionType(LayoutTransition.CHANGING)
        }
        addView(topRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(controlsRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = baseY
    }

    private fun glassBackground(): Drawable {
        val radius = dp(30).toFloat()
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0xE61F1F3D.toInt(), 0xE60E0E20.toInt()),
        ).apply {
            cornerRadius = radius
            setStroke(dp(1), 0x66FFFFFF)
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0x33FFFFFF, 0x00FFFFFF),
        ).apply { cornerRadius = radius }
        return LayerDrawable(arrayOf(base, sheen))
    }

    // ---- Behaviour ----

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val newSong = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
            val startedPlaying = events.contains(Player.EVENT_IS_PLAYING_CHANGED) && player.isPlaying
            if (newSong || startedPlaying) dismissed = false
            refresh()
        }
    }

    private val processObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            inForeground = true
            dismissed = false
            refresh()
        }

        override fun onStop(owner: LifecycleOwner) {
            inForeground = false
            refresh()
        }
    }

    fun start() {
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        inForeground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        installTouch()
        player.addListener(playerListener)
        lifecycle.addObserver(processObserver)
        refresh()
    }

    fun stop() {
        player.removeListener(playerListener)
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processObserver)
        detach()
    }

    private fun refresh() {
        val shouldShow = !inForeground &&
            !dismissed &&
            player.mediaItemCount > 0 &&
            Settings.canDrawOverlays(context)
        if (shouldShow) {
            updateContent()
            if (!attached) attach()
        } else if (attached) {
            detach()
        }
    }

    private fun updateContent() {
        val meta = player.mediaMetadata
        title.text = meta.title ?: "EshkLab"
        artist.text = meta.artist ?: ""

        val playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        val icon = if (playing) R.drawable.ic_pill_pause else R.drawable.ic_pill_play
        playPauseTop.setImageResource(icon)
        playPauseMain.setImageResource(icon)

        val uri = player.currentMediaItem?.mediaMetadata?.artworkUri
        if (uri != artUri) {
            artUri = uri
            art.setImageDrawable(null)
            if (uri != null) {
                io.execute {
                    val bitmap = ArtLoader.load(context, uri, 128)
                    main.post { if (artUri == uri) art.setImageBitmap(bitmap) }
                }
            }
        }
    }

    private fun attach() {
        try {
            setExpanded(false)
            params.y = baseY
            content.alpha = 0f
            content.scaleX = 0.85f
            content.scaleY = 0.85f
            wm.addView(content, params)
            attached = true
            content.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(420)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        } catch (e: Exception) {
            attached = false
        }
    }

    private fun detach() {
        if (!attached) return
        attached = false
        content.animate().cancel()
        try {
            wm.removeView(content)
        } catch (e: Exception) {
            // Already gone.
        }
    }

    private fun setExpanded(value: Boolean) {
        expanded = value
        controlsRow.visibility = if (value) View.VISIBLE else View.GONE
        playPauseTop.visibility = if (value) View.GONE else View.VISIBLE
    }

    private fun togglePlay() {
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
        } else {
            player.play()
        }
    }

    private fun openApp() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Could not bring the app forward.
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun installTouch() {
        content.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - downY
                    params.y = baseY + min(0f, dy).toInt()
                    if (attached) wm.updateViewLayout(content, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dy = event.rawY - downY
                    if (dy < -dp(36)) {
                        dismissed = true
                        detach()
                    } else {
                        params.y = baseY
                        if (attached) wm.updateViewLayout(content, params)
                        if (abs(dy) < dp(8)) setExpanded(!expanded)
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    params.y = baseY
                    if (attached) wm.updateViewLayout(content, params)
                    true
                }

                else -> false
            }
        }
    }
}
