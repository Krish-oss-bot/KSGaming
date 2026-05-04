package com.krishna.ksgaming

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.android.gms.ads.AdView

class PlayerSetupActivity : AppCompatActivity() {

    private lateinit var category: Categories.Category

    private lateinit var setupCategoryLabel: TextView
    private lateinit var playerCountText: TextView
    private lateinit var decBtn: TextView
    private lateinit var incBtn: TextView
    private lateinit var nameList: LinearLayout
    private lateinit var startBtn: Button
    private lateinit var setupBackBtn: ImageView
    private var bannerAdView: AdView? = null

    private val haptics by lazy { Haptics(this) }
    private val prefs by lazy { getSharedPreferences("tod_prefs", Context.MODE_PRIVATE) }

    private var playerCount = DEFAULT_COUNT
    private val nameInputs = mutableListOf<EditText>()
    private val savedNames = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player_setup)

        val categoryId = intent.getStringExtra(HomeActivity.EXTRA_CATEGORY_ID)
        category = Categories.byId(categoryId)

        setupCategoryLabel = findViewById(R.id.setupCategoryLabel)
        playerCountText = findViewById(R.id.playerCountText)
        decBtn = findViewById(R.id.decBtn)
        incBtn = findViewById(R.id.incBtn)
        nameList = findViewById(R.id.nameList)
        startBtn = findViewById(R.id.startBtn)
        setupBackBtn = findViewById(R.id.setupBackBtn)

        setupCategoryLabel.text = getString(category.titleRes).uppercase()
        setupCategoryLabel.background = ResourcesCompat.getDrawable(
            resources, category.cardBgRes, theme
        )
        bannerAdView = BannerAds.loadInto(this, findViewById<FrameLayout>(R.id.bannerAdContainer))
        InterstitialAds.preload(this)

        playerCount = prefs.getInt(PREF_PLAYER_COUNT, DEFAULT_COUNT).coerceIn(MIN, MAX)
        savedNames.clear()
        savedNames += loadNames(playerCount)

        renderCount()
        renderNameFields()

        decBtn.setOnClickListener {
            haptics.tap()
            updateCount(playerCount - 1)
        }
        incBtn.setOnClickListener {
            haptics.tap()
            updateCount(playerCount + 1)
        }
        startBtn.setOnClickListener {
            haptics.tap()
            startGame()
        }
        setupBackBtn.setOnClickListener {
            haptics.tap()
            finish()
        }
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        haptics.cancel()
        super.onDestroy()
    }

    private fun updateCount(target: Int) {
        val clamped = target.coerceIn(MIN, MAX)
        if (clamped == playerCount) return
        // Remember already-typed names before resizing.
        savedNames.clear()
        savedNames += currentNames()
        playerCount = clamped
        renderCount()
        renderNameFields()
    }

    private fun renderCount() {
        playerCountText.text = playerCount.toString()
        decBtn.alpha = if (playerCount > MIN) 1f else 0.4f
        incBtn.alpha = if (playerCount < MAX) 1f else 0.4f
    }

    private fun renderNameFields() {
        nameList.removeAllViews()
        nameInputs.clear()

        val density = resources.displayMetrics.density
        val verticalPadding = (12 * density).toInt()
        val horizontalPadding = (16 * density).toInt()
        val marginVertical = (6 * density).toInt()

        for (i in 0 until playerCount) {
            val field = EditText(this).apply {
                hint = getString(R.string.player_hint, i + 1)
                setHintTextColor(0x99FFFFFF.toInt())
                setTextColor(0xFFFFFFFF.toInt())
                background = ResourcesCompat.getDrawable(resources, R.drawable.name_field, theme)
                setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
                textSize = 16f
                gravity = Gravity.CENTER_VERTICAL
                imeOptions = if (i == playerCount - 1) {
                    EditorInfo.IME_ACTION_DONE
                } else {
                    EditorInfo.IME_ACTION_NEXT
                }
                setSingleLine()
                setText(savedNames.getOrNull(i).orEmpty())
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        // Keep savedNames in sync so resizing doesn't drop user input.
                        while (savedNames.size <= i) savedNames.add("")
                        savedNames[i] = s?.toString().orEmpty()
                    }
                })
                setOnEditorActionListener { v, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.hideSoftInputFromWindow(v.windowToken, 0)
                        true
                    } else false
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, marginVertical, 0, marginVertical) }
            nameList.addView(field, params)
            nameInputs += field
        }
    }

    private fun currentNames(): List<String> = nameInputs.map { it.text.toString() }

    private fun startGame() {
        val finalNames = nameInputs.mapIndexed { i, input ->
            input.text.toString().trim().ifBlank { getString(R.string.player_hint, i + 1) }
        }

        prefs.edit()
            .putInt(PREF_PLAYER_COUNT, playerCount)
            .putString(PREF_PLAYER_NAMES, finalNames.joinToString(NAME_DELIMITER))
            .apply()

        InterstitialAds.showBeforeGameIfReady(this) {
            val intent = Intent(this, MainActivity::class.java)
            .putExtra(HomeActivity.EXTRA_CATEGORY_ID, category.id)
            .putStringArrayListExtra(EXTRA_PLAYER_NAMES, ArrayList(finalNames))
            startActivity(intent)
        }
    }

    private fun loadNames(count: Int): List<String> {
        val raw = prefs.getString(PREF_PLAYER_NAMES, null) ?: return List(count) { "" }
        val parsed = raw.split(NAME_DELIMITER)
        return List(count) { parsed.getOrNull(it).orEmpty() }
    }

    companion object {
        const val EXTRA_PLAYER_NAMES = "player_names"
        private const val PREF_PLAYER_COUNT = "player_count"
        private const val PREF_PLAYER_NAMES = "player_names"
        private const val NAME_DELIMITER = "" // unit separator, won't appear in user input
        private const val MIN = 2
        private const val MAX = 10
        private const val DEFAULT_COUNT = 4
    }
}
