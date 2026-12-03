package com.slimhome.launcher

import android.Manifest
import android.app.Dialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var repo: AppsRepository
    private lateinit var root: HomeRootView
    private lateinit var homeView: View
    private lateinit var drawerView: View
    private lateinit var favoritesGrid: RecyclerView
    private lateinit var dock: RecyclerView
    private lateinit var drawerList: RecyclerView
    private lateinit var searchInput: EditText
    private lateinit var indexBubble: TextView
    private lateinit var gridAdapter: GridAdapter
    private lateinit var dockAdapter: GridAdapter
    private lateinit var drawerAdapter: DrawerAdapter

    private var allApps: List<AppInfo> = emptyList()
    private var displayedApps: List<AppInfo> = emptyList()
    private var torchOn = false

    private val hideIndexBubble = Runnable {
        indexBubble.animate().alpha(0f).setDuration(150).start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Prefs(this).useAmoledTheme()) {
            setTheme(R.style.Theme_SlimHome_Amoled)
        } else {
            setTheme(R.style.Theme_SlimHome)
        }
        super.onCreate(savedInstanceState)

        prefs = Prefs(this)
        repo = AppsRepository(this)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        homeView = findViewById(R.id.homeView)
        drawerView = findViewById(R.id.drawerView)
        favoritesGrid = findViewById(R.id.favoritesGrid)
        dock = findViewById(R.id.dock)
        drawerList = findViewById(R.id.drawerList)
        searchInput = findViewById(R.id.searchInput)
        indexBubble = findViewById(R.id.indexBubble)

        setupHome()
        setupDrawer()
        setupGestures()
        setupQuickActions()
    }

    override fun onResume() {
        super.onResume()
        allApps = repo.load().filterNot { prefs.hidden.contains(it.packageName) }
        seedFavoritesIfNeeded()
        root.gesturesEnabled = prefs.gesturesEnabled && drawerView.visibility != View.VISIBLE
        refreshHome()
        if (drawerView.visibility == View.VISIBLE) updateDrawer(searchInput.text.toString())
    }

    // ---------------------------------------------------------------- home

    private fun setupHome() {
        favoritesGrid.layoutManager = GridLayoutManager(this, prefs.columns)
        gridAdapter = GridAdapter(
            mutableListOf(),
            prefs.showLabels,
            onClick = { item, _ -> onGridItemClick(item) },
            onLongClick = { item, view -> showAppMenu(view, item.key) }
        )
        favoritesGrid.adapter = gridAdapter
        ItemTouchHelper(dragCallback()).attachToRecyclerView(favoritesGrid)

        dock.layoutManager = GridLayoutManager(this, prefs.dockSize, GridLayoutManager.HORIZONTAL, false)
        dockAdapter = GridAdapter(
            mutableListOf(),
            prefs.showLabels,
            onClick = { item, _ -> onGridItemClick(item) },
            onLongClick = { item, view -> showAppMenu(view, item.key) }
        )
        dock.adapter = dockAdapter

        findViewById<View>(R.id.searchHint).setOnClickListener { openDrawer() }
        dock.post { updateDockWidth() }
    }

    /** Primer arranque: deja la home útil sin imponer favoritos para siempre. */
    private fun seedFavoritesIfNeeded() {
        if (prefs.seeded || prefs.favorites.isNotEmpty() || allApps.isEmpty()) return
        val preferred = listOf(
            "com.google.android.dialer", "com.android.dialer",
            "com.google.android.apps.messaging", "com.android.messaging",
            "com.google.android.GoogleCamera", "com.android.camera2",
            "com.google.android.contacts", "com.android.contacts",
            "com.whatsapp", "com.android.chrome"
        )
        val picked = LinkedHashSet<AppInfo>()
        for (pkg in preferred) {
            allApps.firstOrNull { it.packageName == pkg }?.let { picked.add(it) }
            if (picked.size >= prefs.dockSize) break
        }
        allApps.take(prefs.dockSize).forEach { picked.add(it) }
        prefs.favorites = picked.take(prefs.dockSize).map { Fav(it.packageName) }
        prefs.seeded = true
    }

    private fun updateDockWidth() {
        if (dock.width <= 0) return
        val usable = (dock.width - dock.paddingStart - dock.paddingEnd).coerceAtLeast(1)
        dockAdapter.setItemWidth(usable / prefs.dockSize.coerceAtLeast(1))
    }

    private fun dragCallback() = object : ItemTouchHelper.SimpleCallback(
        ItemTouchHelper.UP or ItemTouchHelper.DOWN or
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
        0
    ) {
        private var merged = false

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            if (from < 0 || to < 0) return false
            val favs = prefs.favorites.toMutableList()
            if (from >= favs.size || to >= favs.size) return false

            if (!merged && from != to && !favs[from].isFolder && !favs[to].isFolder) {
                val folder = Fav(
                    pkg = "folder:${System.currentTimeMillis()}",
                    label = getString(R.string.default_folder_name),
                    apps = listOf(favs[from].pkg, favs[to].pkg)
                )
                favs[to] = folder
                favs.removeAt(from)
                prefs.favorites = favs
                merged = true
                gridAdapter.items[to] = GridItem(
                    key = folder.pkg,
                    label = folder.label ?: getString(R.string.folder),
                    icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_folder)
                        ?: return false,
                    isFolder = true
                )
                gridAdapter.items.removeAt(from)
                gridAdapter.notifyItemChanged(to)
                gridAdapter.notifyItemRemoved(from)
                toast(getString(R.string.folder_created))
                return true
            }

            val item = favs.removeAt(from)
            favs.add(to, item)
            prefs.favorites = favs
            gridAdapter.move(from, to)
            return true
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            if (viewHolder != null) root.dragActive = true
            super.onSelectedChanged(viewHolder, actionState)
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            merged = false
            root.dragActive = false
            super.clearView(recyclerView, viewHolder)
        }
    }

    private fun refreshHome() {
        val all = buildGridItems(prefs.favorites)
        gridAdapter.items.clear()
        gridAdapter.items.addAll(all)
        gridAdapter.notifyDataSetChanged()

        dockAdapter.items.clear()
        dockAdapter.items.addAll(buildGridItems(prefs.favorites.take(prefs.dockSize)))
        dockAdapter.notifyDataSetChanged()

        (favoritesGrid.layoutManager as? GridLayoutManager)?.spanCount = prefs.columns
        updateDockWidth()
    }

    private fun buildGridItems(favs: List<Fav>): MutableList<GridItem> {
        val byPackage = allApps.associateBy { it.packageName }
        val folderIcon = ContextCompat.getDrawable(this, R.drawable.ic_folder)
            ?: return mutableListOf()
        return favs.mapNotNull { fav ->
            if (fav.isFolder) {
                val apps = fav.apps.mapNotNull { byPackage[it] }
                GridItem(
                    key = fav.pkg,
                    label = fav.label ?: getString(R.string.folder),
                    icon = apps.firstOrNull()?.icon ?: folderIcon,
                    isFolder = true
                )
            } else {
                val app = byPackage[fav.pkg] ?: return@mapNotNull null
                GridItem(
                    key = fav.pkg,
                    label = prefs.aliases[fav.pkg] ?: app.label,
                    icon = app.icon
                )
            }
        }.toMutableList()
    }

    private fun onGridItemClick(item: GridItem) {
        if (item.isFolder) {
            val fav = prefs.favorites.firstOrNull { it.pkg == item.key } ?: return
            showFolder(fav)
        } else {
            allApps.firstOrNull { it.packageName == item.key }?.let { launch(it) }
        }
    }

    private fun showFolder(fav: Fav) {
        val byPackage = allApps.associateBy { it.packageName }
        val apps = fav.apps.mapNotNull { byPackage[it] }
        val items = apps.map { app ->
            GridItem(app.packageName, prefs.aliases[app.packageName] ?: app.label, app.icon)
        }.toMutableList()

        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_folder)
        dialog.findViewById<TextView>(R.id.folderTitle).text = fav.label ?: getString(R.string.folder)
        val grid = dialog.findViewById<RecyclerView>(R.id.folderGrid)
        grid.layoutManager = GridLayoutManager(this, 4)
        grid.adapter = GridAdapter(
            items,
            prefs.showLabels,
            onClick = { item, _ ->
                allApps.firstOrNull { it.packageName == item.key }?.let { launch(it) }
                dialog.dismiss()
            },
            onLongClick = { item, view -> showAppMenu(view, item.key) }
        )
        dialog.findViewById<View>(R.id.folderClose).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    // --------------------------------------------------------------- cajón

    private fun setupDrawer() {
        drawerList.layoutManager = LinearLayoutManager(this)
        drawerAdapter = DrawerAdapter(
            emptyList(),
            onClick = { app, _ -> launch(app) },
            onLongClick = { app, view -> showAppMenu(view, app.packageName) }
        )
        drawerList.adapter = drawerAdapter

        searchInput.setOnClickListener { focusSearchInput() }
        findViewById<View>(R.id.closeDrawer).setOnClickListener { closeDrawer() }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateDrawer(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                displayedApps.firstOrNull()?.let { launch(it) }
                true
            } else {
                false
            }
        }

        buildLetterBar()
        drawerList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val pos = (recyclerView.layoutManager as? LinearLayoutManager)
                    ?.findFirstVisibleItemPosition() ?: return
                if (pos in displayedApps.indices) {
                    indexBubble.text = displayedApps[pos].label.take(1).uppercase()
                    indexBubble.alpha = 0.85f
                    indexBubble.removeCallbacks(hideIndexBubble)
                    indexBubble.postDelayed(hideIndexBubble, 700L)
                }
            }
        })
    }

    private fun buildLetterBar() {
        val bar = findViewById<LinearLayout>(R.id.letterBar)
        bar.removeAllViews()
        for (letter in 'A'..'Z') {
            val tv = TextView(this).apply {
                text = letter.toString()
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(context, R.color.text_muted))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
                )
                setOnClickListener {
                    val index = displayedApps.indexOfFirst {
                        it.label.startsWith(letter.toString(), ignoreCase = true)
                    }
                    if (index >= 0) {
                        (drawerList.layoutManager as? LinearLayoutManager)
                            ?.scrollToPositionWithOffset(index, 0)
                    }
                }
            }
            bar.addView(tv)
        }
    }

    private fun updateDrawer(query: String) {
        displayedApps = Fuzzy.filter(allApps, query, prefs.aliases)
        drawerAdapter = DrawerAdapter(
            displayedApps,
            onClick = { app, _ -> launch(app) },
            onLongClick = { app, view -> showAppMenu(view, app.packageName) }
        )
        drawerList.adapter = drawerAdapter
    }

    private fun openDrawer() {
        homeView.visibility = View.GONE
        drawerView.visibility = View.VISIBLE
        root.gesturesEnabled = false
        // El cajón entra sin foco: escribir es una acción explícita, no un efecto colateral.
        searchInput.isFocusableInTouchMode = false
        searchInput.clearFocus()
        hideKeyboard()
        searchInput.setText("")
        updateDrawer("")
    }

    private fun closeDrawer() {
        hideKeyboard()
        drawerView.visibility = View.GONE
        homeView.visibility = View.VISIBLE
        root.gesturesEnabled = prefs.gesturesEnabled
    }

    private fun focusSearchInput() {
        searchInput.isFocusableInTouchMode = true
        searchInput.requestFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(window.decorView.windowToken, 0)
    }

    // -------------------------------------------------------------- gestos

    private fun setupGestures() {
        root.onSwipe = { dx, dy ->
            if (drawerView.visibility != View.VISIBLE) handleSwipe(dx, dy)
        }
        root.onDoubleTapEmpty = {
            if (drawerView.visibility != View.VISIBLE) lockScreen()
        }
    }

    private fun handleSwipe(dx: Float, dy: Float) {
        if (!prefs.gesturesEnabled) return
        if (abs(dy) > abs(dx) * 1.2f) {
            if (dy < 0) openDrawer() else showQuickActions()
        } else {
            if (dx > 0) openDrawer() else openLastApp()
        }
    }

    private fun lockScreen() {
        if (!prefs.lockOnDoubleTap) return
        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(this, LockDeviceAdmin::class.java)
        if (dpm.isAdminActive(admin)) {
            dpm.lockNow()
        } else {
            toast(getString(R.string.lock_permission_needed))
        }
    }

    @Deprecated("Compatibilidad con versiones antiguas de Android")
    override fun onBackPressed() {
        if (drawerView.visibility == View.VISIBLE) closeDrawer() else super.onBackPressed()
    }

    // ------------------------------------------------------------ acciones

    private fun setupQuickActions() {
        findViewById<View>(R.id.actionWifi).setOnClickListener {
            safeStart(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        findViewById<View>(R.id.actionSettings).setOnClickListener {
            safeStart(Intent(Settings.ACTION_SETTINGS))
        }
        findViewById<View>(R.id.actionTimer).setOnClickListener {
            safeStart(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, 60))
        }
        findViewById<View>(R.id.actionTorch).setOnClickListener { toggleTorch() }
    }

    private fun showQuickActions() {
        val view = layoutInflater.inflate(R.layout.dialog_quick_actions, null)
        view.findViewById<View>(R.id.quickWifi).setOnClickListener {
            safeStart(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        view.findViewById<View>(R.id.quickSettings).setOnClickListener {
            safeStart(Intent(Settings.ACTION_SETTINGS))
        }
        view.findViewById<View>(R.id.quickTimer).setOnClickListener {
            safeStart(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, 60))
        }
        view.findViewById<View>(R.id.quickTorch).setOnClickListener { toggleTorch() }
        AlertDialog.Builder(this).setView(view).show()
    }

    private fun toggleTorch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA
            )
            return
        }
        try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            manager.setTorchMode(cameraId, !torchOn)
            torchOn = !torchOn
        } catch (e: Exception) {
            toast("Linterna no disponible")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CAMERA && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            toggleTorch()
        } else if (requestCode == REQUEST_CAMERA) {
            toast(getString(R.string.camera_permission_needed))
        }
    }

    private fun launch(app: AppInfo) {
        try {
            startActivity(repo.launchIntent(app))
            prefs.lastApp = "${app.packageName}|${app.className}"
        } catch (e: Exception) {
            toast("No se pudo abrir ${app.label}")
        }
    }

    private fun openLastApp() {
        val raw = prefs.lastApp
        if (raw.isBlank()) {
            toast(getString(R.string.no_recent_app))
            return
        }
        val parts = raw.split("|", limit = 2)
        val app = allApps.firstOrNull { it.packageName == parts[0] }
        if (app != null) {
            launch(app)
        } else {
            try {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(parts[0], parts.getOrNull(1).orEmpty())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (e: Exception) {
                toast(getString(R.string.no_recent_app))
            }
        }
    }

    private fun safeStart(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast("Acción no disponible")
        }
    }

    // --------------------------------------------------------------- menús

    private fun showAppMenu(anchor: View, key: String) {
        val favs = prefs.favorites.toMutableList()
        val fav = favs.firstOrNull { it.pkg == key }
        val app = allApps.firstOrNull { it.packageName == key }

        val menu = PopupMenu(this, anchor)
        menu.inflate(R.menu.menu_app)
        menu.menu.findItem(R.id.action_favorite).isVisible = app != null && fav == null
        menu.menu.findItem(R.id.action_remove).isVisible = fav != null
        menu.menu.findItem(R.id.action_rename).isVisible = fav != null
        menu.menu.findItem(R.id.action_hide).isVisible = app != null
        menu.menu.findItem(R.id.action_info).isVisible = app != null

        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_open -> {
                    if (fav?.isFolder == true) showFolder(fav) else app?.let { launch(it) }
                    true
                }

                R.id.action_favorite -> {
                    app?.let { addFavorite(it.packageName) }
                    true
                }

                R.id.action_remove -> {
                    favs.removeAll { it.pkg == key }
                    prefs.favorites = favs
                    refreshHome()
                    toast(getString(R.string.removed_favorite))
                    true
                }

                R.id.action_rename -> {
                    promptRename(key)
                    true
                }

                R.id.action_hide -> {
                    app?.let { hideApp(it.packageName) }
                    true
                }

                R.id.action_info -> {
                    app?.let {
                        safeStart(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${it.packageName}")
                            )
                        )
                    }
                    true
                }

                else -> false
            }
        }
        menu.show()
    }

    private fun addFavorite(pkg: String) {
        val favs = prefs.favorites.toMutableList()
        if (favs.any { it.pkg == pkg }) return
        favs.add(Fav(pkg))
        prefs.favorites = favs
        refreshHome()
        toast(getString(R.string.added_favorite))
    }

    private fun hideApp(pkg: String) {
        prefs.hidden = prefs.hidden + pkg
        prefs.favorites = prefs.favorites.filterNot { it.pkg == pkg }
        allApps = allApps.filterNot { it.packageName == pkg }
        refreshHome()
        updateDrawer(searchInput.text.toString())
        toast(getString(R.string.app_hidden))
    }

    private fun promptRename(key: String) {
        val input = EditText(this).apply {
            setText(prefs.favorites.firstOrNull { it.pkg == key }?.label.orEmpty())
            hint = getString(R.string.rename_folder)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.rename_folder)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = input.text.toString().trim()
                val favs = prefs.favorites.toMutableList()
                val index = favs.indexOfFirst { it.pkg == key }
                if (index >= 0) {
                    favs[index] = favs[index].copy(label = name.ifEmpty { null })
                    prefs.favorites = favs
                    refreshHome()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    companion object {
        private const val REQUEST_CAMERA = 42
    }
}
