package com.krishna.ksgaming

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import kotlin.math.floor
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var bottle: FrameLayout
    private lateinit var bottleSilhouette: ImageView
    private lateinit var bottleLabel: ImageView
    private lateinit var playerRing: PlayerRingView
    private lateinit var instructionText: TextView
    private lateinit var categoryTitle: TextView
    private lateinit var roundCounter: TextView
    private lateinit var backBtn: ImageView
    private lateinit var buttonRow: LinearLayout
    private lateinit var truthBtn: Button
    private lateinit var dareBtn: Button
    private lateinit var resultCard: LinearLayout
    private lateinit var resultLabel: TextView
    private lateinit var resultText: TextView
    private lateinit var flipAgainBtn: Button
    private lateinit var skipBtn: Button

    private lateinit var category: Categories.Category
    private lateinit var truths: Array<String>
    private lateinit var dares: Array<String>

    private var players: List<String> = emptyList()
    private var currentPlayerIndex = 0
    private var rounds = 0

    private var isFlipping = false
    private var currentIsTruth: Boolean? = null

    /** Recent picks per type so we don't repeat the same prompt back-to-back. */
    private val recentPicks = mutableMapOf<Boolean, ArrayDeque<Int>>()
    private val recentMemory = 5

    private val soundFx = SoundFx()
    private lateinit var haptics: Haptics

    private val prefs by lazy { getSharedPreferences("tod_prefs", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        haptics = Haptics(this)

        bottle = findViewById(R.id.bottle)
        bottleSilhouette = findViewById(R.id.bottleSilhouette)
        bottleLabel = findViewById(R.id.bottleLabel)
        playerRing = findViewById(R.id.playerRing)
        instructionText = findViewById(R.id.instructionText)
        categoryTitle = findViewById(R.id.categoryTitle)
        roundCounter = findViewById(R.id.roundCounter)
        backBtn = findViewById(R.id.backBtn)
        buttonRow = findViewById(R.id.buttonRow)
        truthBtn = findViewById(R.id.truthBtn)
        dareBtn = findViewById(R.id.dareBtn)
        resultCard = findViewById(R.id.resultCard)
        resultLabel = findViewById(R.id.resultLabel)
        resultText = findViewById(R.id.resultText)
        flipAgainBtn = findViewById(R.id.flipAgainBtn)
        skipBtn = findViewById(R.id.skipBtn)

        val categoryId = intent.getStringExtra(HomeActivity.EXTRA_CATEGORY_ID)
            ?: prefs.getString(PREF_LAST_CATEGORY, null)
        category = Categories.byId(categoryId)
        prefs.edit().putString(PREF_LAST_CATEGORY, category.id).apply()

        players = intent.getStringArrayListExtra(PlayerSetupActivity.EXTRA_PLAYER_NAMES)
            ?: defaultPlayers()
        currentPlayerIndex = 0

        applyCategory(category)
        playerRing.setPlayers(players.size, currentPlayerIndex)
        updateRoundCounter()

        backBtn.setOnClickListener {
            haptics.tap(); soundFx.playClick()
            finish()
        }
        bottle.setOnClickListener { flipBottle() }
        truthBtn.setOnClickListener {
            soundFx.playClick(); haptics.tap()
            showPrompt(isTruth = true)
        }
        dareBtn.setOnClickListener {
            soundFx.playClick(); haptics.tap()
            showPrompt(isTruth = false)
        }
        skipBtn.setOnClickListener {
            soundFx.playClick(); haptics.tap()
            currentIsTruth?.let { showPrompt(isTruth = it) }
        }
        flipAgainBtn.setOnClickListener {
            soundFx.playClick(); haptics.tap()
            flipBottle()
        }
    }

    override fun onDestroy() {
        haptics.cancel()
        soundFx.release()
        super.onDestroy()
    }

    private fun defaultPlayers(): List<String> =
        List(4) { getString(R.string.player_hint, it + 1) }

    private fun applyCategory(category: Categories.Category) {
        truths = resources.getStringArray(category.truthsRes)
        dares = resources.getStringArray(category.daresRes)
        categoryTitle.text = getString(category.titleRes)

        val tint = ContextCompat.getColor(this, category.bottleLightRes)
        ImageViewCompat.setImageTintList(
            bottleSilhouette,
            android.content.res.ColorStateList.valueOf(tint)
        )
        playerRing.setAccentColor(tint)
    }

    private fun updateRoundCounter() {
        roundCounter.text = getString(R.string.round_label, rounds)
    }

    private fun flipBottle() {
        if (isFlipping) return
        if (players.isEmpty()) return
        isFlipping = true

        buttonRow.visibility = View.INVISIBLE
        resultCard.visibility = View.INVISIBLE
        currentIsTruth = null
        instructionText.text = getString(R.string.flipping)

        val fullSpins = Random.nextInt(3, 6)
        val finalAngle = Random.nextInt(0, 360)
        val totalRotation = fullSpins * 360f + finalAngle.toFloat()

        soundFx.playWhoosh()
        haptics.spin()

        bottle.animate()
            .rotationBy(totalRotation)
            .setDuration(1500L)
            .setInterpolator(DecelerateInterpolator(2f))
            .withEndAction {
                isFlipping = false
                onBottleLanded()
            }
            .start()
    }

    private fun onBottleLanded() {
        val landed = sliceForBottleAngle(bottle.rotation, players.size)
        currentPlayerIndex = landed
        playerRing.setCurrentIndex(landed)

        val name = players.getOrNull(landed) ?: ""
        instructionText.text = getString(R.string.picker_prompt, name)

        buttonRow.visibility = View.VISIBLE
        buttonRow.alpha = 0f
        buttonRow.animate().alpha(1f).setDuration(300L).start()

        rounds++
        updateRoundCounter()

        soundFx.playClick()
        haptics.reveal()
    }

    /**
     * The bottle's cap (its pointer) starts at 12 o'clock when rotation is 0.
     * The first slice in [PlayerRingView] is also centered at 12 o'clock.
     * Map the bottle's rotation into the matching slice index.
     */
    private fun sliceForBottleAngle(rotationDegrees: Float, count: Int): Int {
        if (count <= 0) return 0
        val sliceAngle = 360f / count
        // rotation 0 → centered on slice 0; +sliceAngle/2 puts the slice boundary at 0.
        val normalized = ((rotationDegrees + sliceAngle / 2f) % 360f + 360f) % 360f
        return floor(normalized / sliceAngle).toInt() % count
    }

    private fun showPrompt(isTruth: Boolean) {
        val list = if (isTruth) truths else dares
        if (list.isEmpty()) return
        currentIsTruth = isTruth

        val pickIndex = pickFresh(list.size, isTruth)
        val pick = list[pickIndex]

        resultLabel.text = getString(if (isTruth) R.string.truth else R.string.dare)
        resultLabel.setTextColor(
            getColor(if (isTruth) R.color.truth_color else R.color.dare_color)
        )
        resultText.text = pick

        resultCard.visibility = View.VISIBLE
        resultCard.alpha = 0f
        resultCard.translationY = 40f
        resultCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(350L)
            .withStartAction {
                soundFx.playDing()
                haptics.reveal()
            }
            .start()
    }

    private fun pickFresh(size: Int, isTruth: Boolean): Int {
        val recent = recentPicks.getOrPut(isTruth) { ArrayDeque() }
        val cap = (size - 1).coerceAtMost(recentMemory).coerceAtLeast(0)

        var index: Int
        var attempts = 0
        do {
            index = Random.nextInt(size)
            attempts++
        } while (cap > 0 && index in recent && attempts < 10)

        recent.addLast(index)
        while (recent.size > cap) recent.removeFirst()
        return index
    }

    companion object {
        private const val PREF_LAST_CATEGORY = "last_category_id"
    }
}
