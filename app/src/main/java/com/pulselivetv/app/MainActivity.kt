package com.pulselivetv.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.pulselivetv.app.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    companion object {
        private const val PREFS = "pulse_live_tv"
        private const val KEY_PLAYLIST_URL = "playlist_url"
    }

    private lateinit var binding: ActivityMainBinding
    private val adapter = ChannelAdapter(
        onChannelClick = { channel ->
            startActivity(
                Intent(this, PlayerActivity::class.java)
                    .putExtra(PlayerActivity.EXTRA_CHANNEL_NAME, channel.name)
                    .putExtra(PlayerActivity.EXTRA_CHANNEL_URL, channel.url)
            )
        },
        onFavoriteClick = { channel ->
            FavoriteStore.toggle(this, channel.url)
            applyFilters()
        }
    )
    private var allChannels = emptyList<Channel>()
    private var query = ""
    private var selectedGroup = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        binding.channelGrid.layoutManager = GridLayoutManager(this, 2)
        binding.channelGrid.adapter = adapter
        binding.swipeRefresh.setOnRefreshListener { refreshPlaylist() }

        binding.addPlaylist.setOnClickListener { showPlaylistDialog() }
        binding.contactSupport.setOnClickListener { openInstagram() }

        val savedUrl = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_PLAYLIST_URL, null)
        if (savedUrl.isNullOrBlank()) showPlaylistDialog() else refreshPlaylist(savedUrl)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as SearchView
        searchView.queryHint = getString(R.string.search_channels)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(text: String?) = true
            override fun onQueryTextChange(text: String?): Boolean {
                query = text.orEmpty()
                applyFilters()
                return true
            }
        })
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        when (item.itemId) {
            R.id.action_playlist -> {
                showPlaylistDialog()
                true
            }
            R.id.action_support -> {
                openInstagram()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }

    private fun showPlaylistDialog() {
        val savedUrl = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_PLAYLIST_URL, "")
        val input = com.google.android.material.textfield.TextInputEditText(this).apply {
            hint = getString(R.string.playlist_url_hint)
            setText(savedUrl)
        }
        val container = android.widget.FrameLayout(this).apply {
            setPadding(48, 24, 48, 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.add_playlist)
            .setView(container)
            .setPositiveButton(R.string.update) { _, _ ->
                val url = input.text?.toString()?.trim().orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putString(KEY_PLAYLIST_URL, url).apply()
                    refreshPlaylist(url)
                } else {
                    showMessage(getString(R.string.invalid_url))
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun refreshPlaylist(url: String? = null) {
        val playlistUrl = url ?: getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_PLAYLIST_URL, null)
        if (playlistUrl.isNullOrBlank()) {
            binding.swipeRefresh.isRefreshing = false
            showPlaylistDialog()
            return
        }
        binding.swipeRefresh.isRefreshing = true
        binding.emptyState.isVisible = false
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    M3uParser.parse(PlaylistRepository.fetch(playlistUrl))
                }
            }
            binding.swipeRefresh.isRefreshing = false
            result.fold(
                onSuccess = { channels ->
                    allChannels = channels
                    buildCategoryChips()
                    applyFilters()
                    if (channels.isEmpty()) showMessage(getString(R.string.no_channels_found))
                },
                onFailure = { showMessage(it.message ?: getString(R.string.load_failed)) }
            )
        }
    }

    private fun buildCategoryChips() {
        binding.categoryChips.removeAllViews()
        val groups = listOf("All", "Favorites") + allChannels.map { it.group }.distinct()
        groups.forEach { group ->
            val chip = Chip(this).apply {
                text = group
                isCheckable = true
                isChecked = group == selectedGroup
                setOnClickListener {
                    selectedGroup = group
                    applyFilters()
                }
            }
            binding.categoryChips.addView(chip)
        }
    }

    private fun applyFilters() {
        val favorites = FavoriteStore.getFavorites(this)
        val filtered = allChannels.filter { channel ->
            val matchesSearch = query.isBlank() ||
                channel.name.contains(query, ignoreCase = true) ||
                channel.group.contains(query, ignoreCase = true)
            val matchesGroup = when (selectedGroup) {
                "All" -> true
                "Favorites" -> favorites.contains(channel.url)
                else -> channel.group == selectedGroup
            }
            matchesSearch && matchesGroup
        }
        adapter.submitList(filtered)
        binding.emptyState.isVisible = allChannels.isNotEmpty() && filtered.isEmpty()
        binding.emptyText.text = getString(R.string.no_matches)
    }

    private fun openInstagram() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.instagram.com/krn.2302______?bqrl=MTViOTg0MHhjeHRxeg==")
        )
        startActivity(intent)
    }

    private fun showMessage(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
