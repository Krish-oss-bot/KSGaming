package com.krishna.ksgaming

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.android.gms.ads.AdView

class HomeActivity : AppCompatActivity() {

    private lateinit var grid: GridLayout
    private lateinit var haptics: Haptics
    private var bannerAdView: AdView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        haptics = Haptics(this)
        grid = findViewById(R.id.categoryGrid)
        buildGrid()
        bannerAdView = BannerAds.loadInto(this, findViewById<FrameLayout>(R.id.bannerAdContainer))
        InterstitialAds.preload(this)
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        haptics.cancel()
        super.onDestroy()
    }

    private fun buildGrid() {
        val density = resources.displayMetrics.density
        val cardMargin = (8 * density).toInt()
        val cardPadding = (16 * density).toInt()
        val iconSize = (56 * density).toInt()

        Categories.all.forEachIndexed { index, category ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = ResourcesCompat.getDrawable(resources, category.cardBgRes, theme)
                setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
                isClickable = true
                isFocusable = true
                elevation = 6f * density
                setOnClickListener { onCategoryTapped(category) }
            }

            val icon = ImageView(this).apply {
                setImageDrawable(
                    ResourcesCompat.getDrawable(resources, category.iconRes, theme)
                )
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
            }

            val title = TextView(this).apply {
                text = getString(category.titleRes)
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 18f
                gravity = Gravity.CENTER
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, (10 * density).toInt(), 0, 0)
            }

            card.addView(icon)
            card.addView(title)

            if (category.isAdult) {
                val warning = TextView(this).apply {
                    text = getString(R.string.adult_warning)
                    setTextColor(0xCCFFFFFF.toInt())
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(0, (4 * density).toInt(), 0, 0)
                }
                card.addView(warning)
            }

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = (160 * density).toInt()
                columnSpec = GridLayout.spec(index % 2, 1f)
                rowSpec = GridLayout.spec(index / 2)
                setMargins(cardMargin, cardMargin, cardMargin, cardMargin)
            }
            grid.addView(card, params)
        }
    }

    private fun onCategoryTapped(category: Categories.Category) {
        haptics.tap()
        if (category.isAdult) {
            showAdultGate(category)
        } else {
            launchGame(category)
        }
    }

    private fun showAdultGate(category: Categories.Category) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.cat_adult))
            .setMessage(getString(R.string.adult_warning))
            .setPositiveButton(android.R.string.ok) { dialog: android.content.DialogInterface, _: Int ->
                dialog.dismiss()
                launchGame(category)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun launchGame(category: Categories.Category) {
        val intent = Intent(this, PlayerSetupActivity::class.java)
            .putExtra(EXTRA_CATEGORY_ID, category.id)
        startActivity(intent)
    }

    companion object {
        const val EXTRA_CATEGORY_ID = "category_id"
    }
}
