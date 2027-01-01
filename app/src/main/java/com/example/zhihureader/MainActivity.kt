package com.example.zhihureader

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.zhihureader.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var optimizeLayout = true

    private lateinit var fullscreenController: FullscreenScrollController
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    // 最近一次系统栏/键盘 insets，全屏切换时按状态重新算根布局 padding
    private var lastSystemInsets = androidx.core.graphics.Insets.NONE
    private var lastImeBottom = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 窗口延伸到挖孔/状态栏区域：否则全屏隐藏状态栏后，
        // 顶部会留一条黑条（真机截图定位，模拟器无挖孔测不出来）
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupWindowInsets()

        setupWebView()
        setupControls()
        setupFullscreenScroll()
        setupBackNavigation()

        if (savedInstanceState == null) {
            binding.webView.loadUrl(ZhihuOptimizer.ZHIHU_HOME_URL)
        } else {
            binding.webView.restoreState(savedInstanceState)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(binding.webView, true)

        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            userAgentString = ZhihuOptimizer.PC_USER_AGENT
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("zhihu://") || url.startsWith("intent://")) {
                    return true
                }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false
                }
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    true
                } catch (_: Exception) {
                    true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                binding.progressBar.visibility = View.VISIBLE
                // 尽早注入：viewport 要在首帧布局前生效，晚注入时
                // WebView 已按桌面宽布局，正文会右移溢出。
                injectOptimization()
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                injectOptimization()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.swipeRefresh.isRefreshing = false
                binding.progressBar.visibility = View.GONE
                injectOptimization()
                updateNavButtons()
            }
        }

        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.progressBar.progress = newProgress
                if (newProgress >= 100) {
                    binding.progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun setupControls() {
        binding.swipeRefresh.setOnRefreshListener {
            binding.webView.reload()
        }

        binding.btnBack.setOnClickListener {
            if (binding.webView.canGoBack()) {
                binding.webView.goBack()
            }
        }

        binding.btnForward.setOnClickListener {
            if (binding.webView.canGoForward()) {
                binding.webView.goForward()
            }
        }

        binding.btnHome.setOnClickListener {
            binding.webView.loadUrl(ZhihuOptimizer.ZHIHU_HOME_URL)
        }

        binding.btnRefresh.setOnClickListener {
            binding.webView.reload()
        }

        binding.btnToggleOptimize.setOnClickListener {
            optimizeLayout = !optimizeLayout
            binding.btnToggleOptimize.text = getString(
                if (optimizeLayout) R.string.action_optimize_on else R.string.action_optimize_off
            )
            if (optimizeLayout) {
                injectOptimization()
            } else {
                // 优化时给 DOM 写了内联样式，只删 style 节点清不干净，
                // 关优化直接重载，恢复纯 PC 原版面。
                injectOptimization()
                binding.webView.reload()
            }
        }
    }

    /**
     * 上滑（往下读）进入全屏：隐藏状态栏、系统导航栏和底部工具栏；
     * 下滑（往回看）或回到页面顶部退出全屏，工具栏回来。
     * 全屏时从屏幕边缘滑动可临时唤出系统栏。
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupFullscreenScroll() {
        val thresholdPx = (56 * resources.displayMetrics.density).toInt()
        fullscreenController = FullscreenScrollController(thresholdPx) { fullscreen ->
            applyFullscreen(fullscreen)
        }

        binding.webView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            fullscreenController.onContentScrolled(scrollY - oldScrollY, scrollY)
        }

        // 内层容器滚动时 WebView 的 scrollY 不变，用手指位移兜底。
        // 只观察不消费事件，页面滚动和点击不受影响。
        binding.webView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount == 1) {
                        val dx = event.x - lastTouchX
                        val dy = event.y - lastTouchY
                        if (kotlin.math.abs(dy) >= kotlin.math.abs(dx)) {
                            fullscreenController.onFingerMoved(dy.toInt())
                        }
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    fullscreenController.onFingerUp()
                }
            }
            false
        }
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            lastSystemInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            lastImeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            applyInsetsPadding()
            insets
        }
    }

    private fun applyInsetsPadding() {
        val fullscreen = ::fullscreenController.isInitialized &&
            fullscreenController.isFullscreen
        binding.root.setPadding(
            lastSystemInsets.left,
            if (fullscreen) 0 else lastSystemInsets.top,
            lastSystemInsets.right,
            // 键盘弹起时底部留键盘高度，全屏写评论也不能被挡住
            maxOf(lastImeBottom, if (fullscreen) 0 else lastSystemInsets.bottom)
        )
    }

    private fun applyFullscreen(fullscreen: Boolean) {
        applyInsetsPadding()
        val insetsController = WindowInsetsControllerCompat(window, binding.root)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }

        val bar = binding.bottomContainer
        val barHeight = if (bar.height > 0) {
            bar.height.toFloat()
        } else {
            49 * resources.displayMetrics.density
        }
        bar.animate().cancel()
        if (fullscreen) {
            bar.animate()
                .translationY(barHeight)
                .setDuration(180)
                .withEndAction {
                    if (fullscreenController.isFullscreen) {
                        bar.visibility = View.GONE
                    }
                }
                .start()
        } else {
            bar.visibility = View.VISIBLE
            bar.translationY = barHeight
            bar.animate()
                .translationY(0f)
                .setDuration(180)
                .start()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // 弹窗、临时唤出的系统栏等会把全屏顶掉，拿回焦点时重新隐藏
        if (hasFocus && ::fullscreenController.isInitialized && fullscreenController.isFullscreen) {
            WindowInsetsControllerCompat(window, binding.root)
                .hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun injectOptimization() {
        val script = ZhihuOptimizer.getInjectionScript(optimizeLayout)
        binding.webView.evaluateJavascript(script, null)
    }

    private fun updateNavButtons() {
        binding.btnBack.isEnabled = binding.webView.canGoBack()
        binding.btnForward.isEnabled = binding.webView.canGoForward()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.webView.saveState(outState)
    }

    override fun onDestroy() {
        binding.webView.destroy()
        super.onDestroy()
    }
}
