package com.v2ray.ang.ui

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.v2ray.ang.util.MyContextWrapper
import com.v2ray.ang.R
import com.v2ray.ang.util.Utils

abstract class BaseActivity : AppCompatActivity() {
    /**
     * Activities that lay out their own edge-to-edge content (e.g. MainActivity with its
     * DrawerLayout) override this to skip the default ActionBar inset handling.
     */
    protected open val handlesWindowInsetsInternally: Boolean = false

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        android.R.id.home -> {
            onBackPressed()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkDarkMode()
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 35 && !handlesWindowInsetsInternally) {
            applyInsetsBelowActionBar()
        }
    }

    private fun checkDarkMode() {
        if (Utils.getDarkModeStatus(this)) {
            if (this.javaClass.simpleName == "MainActivity") {
                setTheme(R.style.AppThemeDark_NoActionBar)
            } else {
                setTheme(R.style.AppThemeDark)
            }
        } else {
            if (this.javaClass.simpleName == "MainActivity") {
                setTheme(R.style.AppThemeLight_NoActionBar)
            } else {
                setTheme(R.style.AppThemeLight)
            }
        }
    }

    /**
     * On Android 15+ edge-to-edge is enforced for apps targeting SDK 35+. AppCompat 1.4.2
     * places the ActionBar below the status bar but leaves the content view drawn underneath
     * the ActionBar and the navigation bar. Pad the content root so that it is neither
     * covered by the ActionBar nor by the system navigation bar.
     */
    private fun applyInsetsBelowActionBar() {
        val contentParent = findViewById<ViewGroup>(android.R.id.content) ?: return
        val contentRoot = contentParent.getChildAt(0) as? View ?: return

        val actionBarContainer = findViewById<View>(androidx.appcompat.R.id.action_bar_container)
        if (actionBarContainer == null) return

        val applyInsets = {
            val windowInsets = ViewCompat.getRootWindowInsets(contentRoot)
            if (windowInsets != null) {
                val systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )

                // The content view may start below the status bar while the ActionBar still
                // overlaps its top part. Pad exactly by the overlap instead of hard coding
                // the ActionBar height, so the fix also works on devices with a cutout.
                val rootLocation = IntArray(2)
                val actionBarLocation = IntArray(2)
                contentRoot.getLocationInWindow(rootLocation)
                actionBarContainer.getLocationInWindow(actionBarLocation)
                val topOverlap = actionBarLocation[1] + actionBarContainer.height - rootLocation[1]
                val topInset = if (actionBarContainer.isShown) topOverlap.coerceAtLeast(0) else 0

                applyInsetPadding(contentRoot, systemBars.left, topInset, systemBars.right, systemBars.bottom)
            }
        }

        // Layout is required to know the ActionBar position; also re-apply after
        // rotation, cutout or system bar visibility changes.
        contentRoot.viewTreeObserver.addOnGlobalLayoutListener(
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    applyInsets()
                }
            }
        )
        contentRoot.post { applyInsets() }
    }

    /**
     * Adds [left], [top], [right] and [bottom] to the view's original padding. The original
     * padding is remembered on the view so repeated inset updates do not stack up.
     */
    protected fun applyInsetPadding(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        val originalPadding = view.getTag(R.id.insets_original_padding) as? IntArray
            ?: intArrayOf(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
                .also { view.setTag(R.id.insets_original_padding, it) }
        view.setPadding(
            originalPadding[0] + left,
            originalPadding[1] + top,
            originalPadding[2] + right,
            originalPadding[3] + bottom
        )
    }

    // MyContextWrapper.wrap() handles every SDK level down to 16 itself, so this must not be
    // annotated with @RequiresApi(N): the annotation used to hide the fact that the wrapped
    // call crashed on API 16-23 with NoSuchMethodError inside Configuration.setLocale().
    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase?.let { MyContextWrapper.wrap(it, Utils.getLocale(it)) })
    }



}
