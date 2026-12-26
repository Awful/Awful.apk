package com.ferg.awfulapp.util

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import androidx.fragment.app.Fragment
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isGone
import com.ferg.awfulapp.provider.AwfulTheme
import com.ferg.awfulapp.provider.ColorProvider
import com.google.android.material.floatingactionbutton.FloatingActionButton


fun FloatingActionButton.updateAwfulFabTheme(forumId: Int? = null) {
    val theme = AwfulTheme.forForum(forumId)
    backgroundTintList = ColorStateList.valueOf(ColorProvider.JUST_POST_BUTTON.getColor(forumId))
    imageTintList = ColorStateList.valueOf(ColorProvider.JUST_POST_BUTTON_FONT.getColor(forumId))
    foreground = if (theme == AwfulTheme.OLED || theme == AwfulTheme.CUSTOM_OLED) {
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(
                (2 * resources.displayMetrics.density).toInt(),
                ColorProvider.JUST_POST_BUTTON_FONT.getColor(forumId)
            )
        }
    } else {
        null
    }
}

fun View.isVisible() = (this.visibility == View.VISIBLE)
fun View.isHidden() = (this.isInvisible || this.isGone)

fun View.hide() {
    this.visibility = View.GONE
}

fun View.show() {
    this.visibility = View.VISIBLE
}

fun View.setInvisible() {
    this.visibility = View.INVISIBLE
}

/**
 * These let you late-bind views as vals, so long as you only access them after the view has been created
 * e.g. "val myTextView: TextView by bind(R.id.some_textview)"
 */
fun <T : View?> Fragment.bind(resId: Int): Lazy<T> =
    lazy(LazyThreadSafetyMode.NONE) { view!!.findViewById<T>(resId) }

fun <T : View?> Activity.bind(resId: Int): Lazy<T> =
    lazy(LazyThreadSafetyMode.NONE) { findViewById<T>(resId) }

fun <T : View?> ViewGroup.bind(resId: Int): Lazy<T> =
        lazy(LazyThreadSafetyMode.NONE) { findViewById<T>(resId) }