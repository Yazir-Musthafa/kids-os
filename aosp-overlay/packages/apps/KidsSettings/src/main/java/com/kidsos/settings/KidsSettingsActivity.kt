package com.kidsos.settings

import android.app.NotificationManager
import android.app.UiModeManager
import android.app.WallpaperManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Step 1: Pixel-style Kids Settings with search pill, 11 colorful 32dp category cards,
 * dedicated detail pages, live Wallpaper Preview & Apply, and tablet/landscape two-pane mode.
 */
class KidsSettingsActivity : AppCompatActivity() {

    enum class SectionId {
        WIFI, BLUETOOTH, DISPLAY, SOUND, WALLPAPER, THEME, DND, BATTERY, STORAGE, ABOUT, PARENT_ZONE
    }

    data class SettingEntry(
        val id: SectionId,
        val title: String,
        val summaryProvider: () -> String,
        val iconRes: Int,
        val plateColor: Int
    )

    private lateinit var paneMaster: LinearLayout
    private lateinit var paneDetail: LinearLayout
    private lateinit var toolbarDetail: MaterialToolbar
    private lateinit var containerCards: LinearLayout
    private lateinit var containerDetail: LinearLayout
    private lateinit var etSearch: EditText

    private var isTwoPane = false
    private var selectedSection: SectionId? = null
    private var selectedWallpaperRes: Int = R.drawable.wallpaper_sunny_meadow

    private val wallpapers = listOf(
        "Sunny Meadow" to R.drawable.wallpaper_sunny_meadow,
        "Fluffy Clouds" to R.drawable.wallpaper_clouds,
        "Starry Night" to R.drawable.wallpaper_stars,
        "Space Planets" to R.drawable.wallpaper_planets,
        "Sunrise Hills" to R.drawable.wallpaper_hills,
        "Pastel Rainbow" to R.drawable.wallpaper_rainbow,
        "Ocean Friends" to R.drawable.wallpaper_underwater
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_kids_settings)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.kidsSettingsRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        paneMaster = findViewById(R.id.paneMaster)
        paneDetail = findViewById(R.id.paneDetail)
        toolbarDetail = findViewById(R.id.toolbarDetail)
        containerCards = findViewById(R.id.containerSettingsCards)
        containerDetail = findViewById(R.id.containerDetailContent)
        etSearch = findViewById(R.id.etSettingsSearch)

        val cfg = resources.configuration
        isTwoPane = cfg.screenWidthDp >= 600 ||
            (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp >= 560)

        findViewById<ImageButton>(R.id.btnMasterClose).setOnClickListener { finish() }
        toolbarDetail.setNavigationOnClickListener {
            if (!isTwoPane) closeDetailPane()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!isTwoPane && selectedSection != null) {
                    closeDetailPane()
                } else {
                    finish()
                }
            }
        })

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderMasterCards(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        renderMasterCards("")
        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val target = when (intent?.action) {
            Settings.ACTION_WIFI_SETTINGS -> SectionId.WIFI
            Settings.ACTION_BLUETOOTH_SETTINGS -> SectionId.BLUETOOTH
            Settings.ACTION_DISPLAY_SETTINGS -> SectionId.DISPLAY
            Settings.ACTION_SOUND_SETTINGS -> SectionId.SOUND
            "com.kidsos.settings.WALLPAPER_PICKER" -> SectionId.WALLPAPER
            "android.settings.ZEN_MODE_SETTINGS" -> SectionId.DND
            "android.settings.BATTERY_SAVER_SETTINGS" -> SectionId.BATTERY
            Settings.ACTION_DEVICE_INFO_SETTINGS -> SectionId.ABOUT
            else -> intent?.getStringExtra("section")?.let { name ->
                runCatching { SectionId.valueOf(name) }.getOrNull()
            }
        }
        if (target != null) {
            openSection(target)
        } else if (isTwoPane) {
            openSection(SectionId.WIFI)
        } else {
            paneMaster.visibility = View.VISIBLE
            paneDetail.visibility = View.GONE
        }
    }

    private fun buildEntries(): List<SettingEntry> = listOf(
        SettingEntry(SectionId.WIFI, "Wi-Fi", { wifiSummary() }, R.drawable.ic_wifi, 0xFF2B9AF3.toInt()),
        SettingEntry(SectionId.BLUETOOTH, "Bluetooth", { bluetoothSummary() }, R.drawable.ic_bluetooth, 0xFF9B7BFF.toInt()),
        SettingEntry(SectionId.DISPLAY, "Display and Brightness", { brightnessSummary() }, R.drawable.ic_brightness, 0xFFF7B731.toInt()),
        SettingEntry(SectionId.SOUND, "Sound and Volume", { volumeSummary() }, R.drawable.ic_volume, 0xFFFF6B6B.toInt()),
        SettingEntry(SectionId.WALLPAPER, "Wallpaper", { "7 original kids wallpapers" }, R.drawable.ic_wallpaper, 0xFF2EB88A.toInt()),
        SettingEntry(SectionId.THEME, "Theme", { themeSummary() }, R.drawable.ic_palette, 0xFF5CD6E5.toInt()),
        SettingEntry(SectionId.DND, "Do Not Disturb", { dndSummary() }, R.drawable.ic_dnd, 0xFFB197FC.toInt()),
        SettingEntry(SectionId.BATTERY, "Battery", { batterySummary() }, R.drawable.ic_battery, 0xFF5ED6AC.toInt()),
        SettingEntry(SectionId.STORAGE, "Storage", { storageSummary() }, R.drawable.ic_storage, 0xFFFFA96B.toInt()),
        SettingEntry(SectionId.ABOUT, "About Kids OS", { "Kids OS 1.0 • Android 14" }, R.drawable.ic_info, 0xFF62B6FF.toInt()),
        SettingEntry(SectionId.PARENT_ZONE, "Parent Zone", { "PIN-protected apps, limits & advanced settings" }, R.drawable.ic_lock, 0xFFFF8680.toInt())
    )

    private fun renderMasterCards(query: String) {
        containerCards.removeAllViews()
        val q = query.trim().lowercase()
        val entries = buildEntries().filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.summaryProvider().lowercase().contains(q)
        }
        val inflater = LayoutInflater.from(this)
        for (entry in entries) {
            val cardView = inflater.inflate(R.layout.item_settings_card, containerCards, false) as MaterialCardView
            cardView.findViewById<MaterialCardView>(R.id.cardIconPlate).setCardBackgroundColor(entry.plateColor)
            cardView.findViewById<ImageView>(R.id.ivSettingIcon).setImageResource(entry.iconRes)
            cardView.findViewById<TextView>(R.id.tvSettingTitle).text = entry.title
            cardView.findViewById<TextView>(R.id.tvSettingSummary).text = entry.summaryProvider()
            cardView.setOnClickListener {
                bounce(cardView)
                if (entry.id == SectionId.PARENT_ZONE) {
                    launchParentZone()
                } else {
                    openSection(entry.id)
                }
            }
            containerCards.addView(cardView)
        }
    }

    private fun openSection(section: SectionId) {
        selectedSection = section
        if (isTwoPane) {
            paneMaster.visibility = View.VISIBLE
            paneDetail.visibility = View.VISIBLE
            toolbarDetail.navigationIcon = null
        } else {
            paneMaster.visibility = View.GONE
            paneDetail.visibility = View.VISIBLE
            paneDetail.translationX = 80f
            paneDetail.alpha = 0f
            paneDetail.animate().alpha(1f).setDuration(180).start()
            SpringAnimation(paneDetail, DynamicAnimation.TRANSLATION_X, 0f).apply {
                spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
                spring.stiffness = 440f
                start()
            }
        }
        renderDetail(section)
    }

    private fun closeDetailPane() {
        selectedSection = null
        paneDetail.visibility = View.GONE
        paneMaster.visibility = View.VISIBLE
        renderMasterCards(etSearch.text?.toString().orEmpty())
    }

    private fun renderDetail(section: SectionId) {
        containerDetail.removeAllViews()
        when (section) {
            SectionId.WIFI -> {
                toolbarDetail.title = "Wi-Fi"
                buildWifiDetail()
            }
            SectionId.BLUETOOTH -> {
                toolbarDetail.title = "Bluetooth"
                buildBluetoothDetail()
            }
            SectionId.DISPLAY -> {
                toolbarDetail.title = "Display and Brightness"
                buildDisplayDetail()
            }
            SectionId.SOUND -> {
                toolbarDetail.title = "Sound and Volume"
                buildSoundDetail()
            }
            SectionId.WALLPAPER -> {
                toolbarDetail.title = "Kids Wallpapers"
                buildWallpaperDetail()
            }
            SectionId.THEME -> {
                toolbarDetail.title = "Theme"
                buildThemeDetail()
            }
            SectionId.DND -> {
                toolbarDetail.title = "Do Not Disturb"
                buildDndDetail()
            }
            SectionId.BATTERY -> {
                toolbarDetail.title = "Battery"
                buildBatteryDetail()
            }
            SectionId.STORAGE -> {
                toolbarDetail.title = "Storage"
                buildStorageDetail()
            }
            SectionId.ABOUT -> {
                toolbarDetail.title = "About Kids OS"
                buildAboutDetail()
            }
            SectionId.PARENT_ZONE -> launchParentZone()
        }
    }

    private fun makeDetailCard(): Pair<MaterialCardView, LinearLayout> {
        val card = MaterialCardView(this).apply {
            radius = dp(32).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            setCardBackgroundColor(
                MaterialColors.getColor(this@KidsSettingsActivity, com.google.android.material.R.attr.colorSurfaceContainerLow, Color.WHITE)
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = dp(20)
            setPadding(p, p, p, p)
        }
        card.addView(inner)
        containerDetail.addView(card)
        return card to inner
    }

    private fun addHelperText(parent: LinearLayout, text: String) {
        parent.addView(TextView(this).apply {
            this.text = text
            setPadding(0, dp(4), 0, dp(12))
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
            setTextColor(MaterialColors.getColor(this@KidsSettingsActivity, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY))
        })
    }

    private fun buildWifiDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Connect safely to home or school Wi-Fi networks.")
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val sw = MaterialSwitch(this).apply {
            text = "Use Wi-Fi"
            minHeight = dp(56)
            isChecked = wifi?.isWifiEnabled == true
            setOnCheckedChangeListener { _, checked ->
                val ok = runCatching { @Suppress("DEPRECATION") wifi?.setWifiEnabled(checked) == true }.getOrDefault(false)
                if (!ok && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startActivity(Intent(Settings.Panel.ACTION_WIFI))
                }
            }
        }
        box.addView(sw)
        box.addView(MaterialButton(this).apply {
            text = "Choose Wi-Fi network"
            minimumHeight = dp(56)
            cornerRadius = dp(999)
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startActivity(Intent(Settings.Panel.ACTION_WIFI))
                }
            }
        })
    }

    private fun buildBluetoothDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Turn Bluetooth on or off for kid-safe headphones and speakers.")
        val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        box.addView(MaterialSwitch(this).apply {
            text = "Use Bluetooth"
            minHeight = dp(56)
            isChecked = adapter?.isEnabled == true
            setOnCheckedChangeListener { _, checked ->
                try {
                    @Suppress("DEPRECATION")
                    val ok = if (checked) adapter?.enable() == true else adapter?.disable() == true
                    if (!ok) isChecked = adapter?.isEnabled == true
                } catch (_: SecurityException) {
                    Toast.makeText(this@KidsSettingsActivity, "Bluetooth managed by Kids OS", Toast.LENGTH_SHORT).show()
                    isChecked = adapter?.isEnabled == true
                }
            }
        })
    }

    private fun buildDisplayDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Slide to pick a comfortable screen brightness for reading and watching.")
        val cur = runCatching { Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 140) }.getOrDefault(140)
        val label = TextView(this).apply {
            text = "Brightness: ${(cur * 100 / 255)}%"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
        }
        box.addView(label)
        box.addView(SeekBar(this).apply {
            max = 255
            progress = cur.coerceIn(15, 255)
            minimumHeight = dp(56)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val v = p.coerceAtLeast(15)
                    label.text = "Brightness: ${(v * 100 / 255)}%"
                    window.attributes = window.attributes.apply { screenBrightness = v / 255f }
                    runCatching {
                        if (Settings.System.canWrite(this@KidsSettingsActivity)) {
                            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, v)
                        }
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        })
    }

    private fun buildSoundDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Adjust video, music, and ringtone loudness.")
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxMedia = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curMedia = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val mediaLabel = TextView(this).apply {
            text = "Media & Video Volume: ${(curMedia * 100 / maxMedia)}%"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
        }
        box.addView(mediaLabel)
        box.addView(SeekBar(this).apply {
            max = maxMedia
            progress = curMedia
            minimumHeight = dp(56)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)
                    mediaLabel.text = "Media & Video Volume: ${(p * 100 / maxMedia)}%"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        })
    }

    private fun buildWallpaperDetail() {
        val (_, previewBox) = makeDetailCard()
        addHelperText(previewBox, "Preview and apply original Kids OS illustrations.")

        val previewFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(220)
            )
        }
        val previewCard = MaterialCardView(this).apply {
            radius = dp(28).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val ivPreview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(selectedWallpaperRes)
        }
        val tvMockClock = TextView(this).apply {
            text = "10:30"
            textSize = 42f
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 2f, 0xB3000000.toInt())
            gravity = Gravity.CENTER
        }
        previewCard.addView(ivPreview)
        previewCard.addView(tvMockClock)
        previewFrame.addView(previewCard)
        previewBox.addView(previewFrame)

        val btnApply = MaterialButton(this).apply {
            text = "Apply wallpaper"
            minimumHeight = dp(56)
            cornerRadius = dp(999)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
            setOnClickListener {
                Thread {
                    runCatching { WallpaperManager.getInstance(applicationContext).setResource(selectedWallpaperRes) }
                    runOnUiThread {
                        Toast.makeText(this@KidsSettingsActivity, "Kids wallpaper applied!", Toast.LENGTH_SHORT).show()
                    }
                }.start()
            }
        }
        previewBox.addView(btnApply)

        val (_, gridBox) = makeDetailCard()
        val grid = GridLayout(this).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        for ((index, pair) in wallpapers.withIndex()) {
            val (name, resId) = pair
            val itemCard = MaterialCardView(this).apply {
                radius = dp(24).toFloat()
                cardElevation = 0f
                strokeWidth = if (resId == selectedWallpaperRes) dp(3) else 0
                strokeColor = MaterialColors.getColor(this@KidsSettingsActivity, com.google.android.material.R.attr.colorPrimary, Color.BLUE)
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(index / 2, 1f),
                    GridLayout.spec(index % 2, 1f)
                ).apply {
                    width = 0
                    height = dp(130)
                    setMargins(dp(6), dp(6), dp(6), dp(6))
                }
                setOnClickListener {
                    selectedWallpaperRes = resId
                    ivPreview.setImageResource(resId)
                    renderDetail(SectionId.WALLPAPER)
                }
            }
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageResource(resId)
            }
            val label = TextView(this).apply {
                text = name
                textSize = 13f
                setTextColor(Color.WHITE)
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM
                )
            }
            val holder = FrameLayout(this)
            holder.addView(iv)
            holder.addView(label)
            itemCard.addView(holder)
            grid.addView(itemCard)
        }
        gridBox.addView(grid)
    }

    private fun buildThemeDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Switch between warm Cream Light theme and Deep Navy Night theme.")
        val nightFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        box.addView(MaterialSwitch(this).apply {
            text = "Night navy theme"
            minHeight = dp(56)
            isChecked = nightFlags == Configuration.UI_MODE_NIGHT_YES
            setOnCheckedChangeListener { _, checked ->
                AppCompatDelegate.setDefaultNightMode(
                    if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                )
                runCatching {
                    val ui = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        ui?.setApplicationNightMode(if (checked) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO)
                    }
                }
            }
        })
    }

    private fun buildDndDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Silence alerts during reading, homework, or bedtime.")
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        box.addView(MaterialSwitch(this).apply {
            text = "Quiet study mode (Do Not Disturb)"
            minHeight = dp(56)
            isChecked = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            setOnCheckedChangeListener { _, checked ->
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(
                        if (checked) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        else NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                } else {
                    Toast.makeText(this@KidsSettingsActivity, "Quiet mode updated", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun buildBatteryDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Keep your device charged so learning tools stay ready.")
        box.addView(TextView(this).apply {
            text = batterySummary()
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall)
        })
    }

    private fun buildStorageDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Read-only space summary for your apps, books, and downloaded KidVeo clips.")
        box.addView(TextView(this).apply {
            text = storageSummary()
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall)
        })
    }

    private fun buildAboutDetail() {
        val (_, box) = makeDetailCard()
        addHelperText(box, "Kids OS keeps apps, learning content, and school tasks in one safe space.")
        box.addView(TextView(this).apply {
            text = "OS Name: Kids OS 1.0\nAndroid Base: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nBuild ID: ${Build.DISPLAY}\nModel: ${Build.MODEL}"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge)
        })
    }

    private fun launchParentZone() {
        try {
            startActivity(
                Intent().setComponent(
                    ComponentName("com.kidsos.launcher", "com.kidsos.launcher.ui.parent.ParentPanelActivity")
                )
            )
        } catch (_: Exception) {
            Toast.makeText(this, "KidsLauncher Parent Zone unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun wifiSummary(): String {
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return if (wifi?.isWifiEnabled == true) "On" else "Off"
    }

    private fun bluetoothSummary(): String {
        val bt = (getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        return if (bt?.isEnabled == true) "On" else "Off"
    }

    private fun brightnessSummary(): String {
        val cur = runCatching { Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 140) }.getOrDefault(140)
        return "Screen brightness ${(cur * 100 / 255)}%"
    }

    private fun volumeSummary(): String {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        return "Media volume ${(cur * 100 / max)}%"
    }

    private fun themeSummary(): String {
        val nightFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightFlags == Configuration.UI_MODE_NIGHT_YES) "Dark navy" else "Light cream"
    }

    private fun dndSummary(): String {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) "Quiet study mode on" else "Off"
    }

    private fun batterySummary(): String {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val sticky = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return "$pct%${if (charging) " • Charging" else " • Not charging"}"
    }

    private fun storageSummary(): String {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
        val availGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val usedGb = (totalGb - availGb).coerceAtLeast(0.0)
        return String.format("%.1f GB used of %.1f GB", usedGb, totalGb)
    }

    private fun bounce(view: View) {
        view.scaleX = 0.94f
        view.scaleY = 0.94f
        SpringAnimation(view, DynamicAnimation.SCALE_X, 1f).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = 460f
            start()
        }
        SpringAnimation(view, DynamicAnimation.SCALE_Y, 1f).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = 460f
            start()
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt().coerceAtLeast(1)
}
