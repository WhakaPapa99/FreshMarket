package com.freshmarket.app

import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import com.freshmarket.app.ui.CartFragment
import com.freshmarket.app.ui.CatalogFragment
import com.freshmarket.app.ui.FavoritesFragment
import com.freshmarket.app.ui.HistoryFragment

class MainActivity : AppCompatActivity() {
    private var selected = 0
    private lateinit var content: LinearLayout
    private lateinit var navigation: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val languagePrefs = getSharedPreferences("settings", MODE_PRIVATE)
        val savedLanguage = languagePrefs.getString("language", null)
        if (savedLanguage == null) {
            languagePrefs.edit().putString("language", "es").apply()
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es"))
        }
        supportActionBar?.hide()
        window.statusBarColor = android.graphics.Color.rgb(247, 248, 245)
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        selected = savedInstanceState?.getInt("tab") ?: 0

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFF7F8F5.toInt()) }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(10))
        }
        header.addView(TextView(this).apply {
            text = getString(R.string.app_name); textSize = 23f; setTextColor(0xFF176B52.toInt()); typeface = android.graphics.Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(Button(this).apply {
            text = getString(R.string.language); isAllCaps = false
            setOnClickListener { chooseLanguage() }
        })
        root.addView(header)
        content = LinearLayout(this).apply { id = android.view.View.generateViewId(); orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setBackgroundColor(android.graphics.Color.WHITE); elevation = dp(8).toFloat(); setPadding(dp(4), dp(5), dp(4), dp(5))
        }
        root.addView(navigation)
        setContentView(root)
        renderNavigation()
        showTab(selected)
    }

    override fun onSaveInstanceState(outState: Bundle) { outState.putInt("tab", selected); super.onSaveInstanceState(outState) }

    private fun renderNavigation() {
        navigation.removeAllViews()
        val icons = listOf(R.drawable.ic_catalog, R.drawable.ic_cart, R.drawable.ic_favorite, R.drawable.ic_history)
        val labels = listOf(R.string.catalog, R.string.cart, R.string.favorites, R.string.history)
        icons.forEachIndexed { index, icon ->
            navigation.addView(ImageButton(this).apply {
                setImageResource(icon)
                imageTintList = android.content.res.ColorStateList.valueOf(if (index == selected) 0xFF176B52.toInt() else 0xFF58635D.toInt())
                contentDescription = getString(labels[index])
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dp(14).toFloat()
                    setColor(if (index == selected) 0xFFE7F2EC.toInt() else android.graphics.Color.TRANSPARENT)
                }
                scaleType = android.widget.ImageView.ScaleType.CENTER
                setOnClickListener { showTab(index) }
            }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
    }

    private fun showTab(index: Int) {
        selected = index
        renderNavigation()
        val fragment: Fragment = when (index) {
            1 -> CartFragment()
            2 -> FavoritesFragment()
            3 -> HistoryFragment()
            else -> CatalogFragment()
        }
        supportFragmentManager.beginTransaction().replace(content.id, fragment).commit()
    }

    private fun chooseLanguage() {
        val labels = arrayOf("Español", "English")
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle(getString(R.string.language))
            .setItems(labels) { _, which ->
                val tag = if (which == 1) "en" else "es"
                getSharedPreferences("settings", MODE_PRIVATE).edit().putString("language", tag).apply()
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }.show()
    }

    fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
