package com.slimhome.launcher

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.openOutputStream(uri)?.use {
                it.write(prefs.exportJson().toByteArray(Charsets.UTF_8))
            }
            toast(getString(R.string.settings_exported))
        } catch (e: Exception) {
            toast(getString(R.string.settings_import_error))
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (json != null && prefs.importJson(json)) {
                toast(getString(R.string.settings_imported))
                recreate()
            } else {
                toast(getString(R.string.settings_import_error))
            }
        } catch (e: Exception) {
            toast(getString(R.string.settings_import_error))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Prefs(this).useAmoledTheme()) {
            setTheme(R.style.Theme_SlimHome_Amoled)
        } else {
            setTheme(R.style.Theme_SlimHome)
        }
        super.onCreate(savedInstanceState)

        prefs = Prefs(this)
        setContentView(R.layout.activity_settings)

        val columns = findViewById<Spinner>(R.id.columnsSpinner)
        val dock = findViewById<Spinner>(R.id.dockSpinner)
        val theme = findViewById<Spinner>(R.id.themeSpinner)
        val accent = findViewById<Spinner>(R.id.accentSpinner)
        val labels = findViewById<SwitchCompat>(R.id.labelsSwitch)
        val gestures = findViewById<SwitchCompat>(R.id.gesturesSwitch)
        val doubleTap = findViewById<SwitchCompat>(R.id.doubleTapSwitch)
        val anim = findViewById<SeekBar>(R.id.animSeek)

        columns.setSelection(prefs.columns - 3)
        dock.setSelection(prefs.dockSize - 3)
        theme.setSelection(prefs.themeMode)
        val accents = resources.getStringArray(R.array.accent_values)
        accent.setSelection(accents.indexOf(prefs.accentHex).coerceAtLeast(0))

        labels.isChecked = prefs.showLabels
        gestures.isChecked = prefs.gesturesEnabled
        doubleTap.isChecked = prefs.lockOnDoubleTap
        anim.progress = prefs.animationMs.toInt()

        columns.onItemSelectedListener = simpleItemSelected { prefs.columns = it + 3 }
        dock.onItemSelectedListener = simpleItemSelected { prefs.dockSize = it + 3 }
        theme.onItemSelectedListener = simpleItemSelected {
            prefs.themeMode = it
            recreate()
        }
        accent.onItemSelectedListener = simpleItemSelected {
            accents.getOrNull(it)?.let { hex -> prefs.accentHex = hex }
        }

        labels.setOnCheckedChangeListener { _, value -> prefs.showLabels = value }
        gestures.setOnCheckedChangeListener { _, value -> prefs.gesturesEnabled = value }
        doubleTap.setOnCheckedChangeListener { _, value -> prefs.lockOnDoubleTap = value }
        anim.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = Unit
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { prefs.animationMs = it.progress.toLong() }
            }
        })

        findViewById<Button>(R.id.deviceAdminButton).setOnClickListener {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(
                    DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                    ComponentName(this@SettingsActivity, LockDeviceAdmin::class.java)
                )
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Permite que el doble toque bloquee la pantalla."
                )
            }
            try {
                startActivity(intent)
            } catch (e: Exception) {
                toast(getString(R.string.lock_permission_needed))
            }
        }

        findViewById<Button>(R.id.hideAppsButton).setOnClickListener { showHiddenAppsDialog() }
        findViewById<Button>(R.id.exportButton).setOnClickListener {
            exportLauncher.launch("slim-home-settings.json")
        }
        findViewById<Button>(R.id.importButton).setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "*/*"))
        }
        findViewById<Button>(R.id.resetButton).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("¿Restablecer todos los ajustes?")
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    prefs.reset()
                    recreate()
                    toast(getString(R.string.settings_reset))
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        val version = try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
        findViewById<TextView>(R.id.versionText).text = getString(R.string.version, version)
    }

    private fun showHiddenAppsDialog() {
        val apps = AppsRepository(this).load()
        val hidden = prefs.hidden.toMutableSet()
        val names = apps.map { it.label }.toTypedArray()
        val checked = BooleanArray(apps.size) { apps[it].packageName in hidden }
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_apps)
            .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                val pkg = apps[which].packageName
                if (isChecked) hidden.add(pkg) else hidden.remove(pkg)
            }
            .setPositiveButton(android.R.string.ok) { _, _ -> prefs.hidden = hidden }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun simpleItemSelected(onSelected: (Int) -> Unit) =
        object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: android.view.View?,
                position: Int,
                id: Long
            ) = onSelected(position)

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
