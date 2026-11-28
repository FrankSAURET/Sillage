/*
 *     Copyright (C) 2026 Frank SAURET
 *
 *     Sillage is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Sillage is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.akanework.gramophone.ui.fragments.settings

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.akanework.gramophone.R
import org.akanework.gramophone.logic.GramophonePlaybackService
import org.akanework.gramophone.logic.enableEdgeToEdgePaddingListener
import org.akanework.gramophone.logic.requireMediaStoreId
import org.akanework.gramophone.logic.ui.BaseActivity
import org.akanework.gramophone.logic.utils.SkipScores
import org.akanework.gramophone.ui.MainActivity
import org.akanework.gramophone.ui.ScoredSong
import org.akanework.gramophone.ui.SkipReview
import uk.akane.libphonograph.manipulator.DeleteRequester
import uk.akane.libphonograph.manipulator.ItemManipulator
import java.io.File

/** Sillage : les deux listes de l'effacement auto (morceaux à effacer, morceaux à score positif). */
class SkipListSettingsActivity : BaseActivity(), DeleteRequester {

    companion object {
        private const val TAG = "SkipListSettings"
        private const val STATE_PENDING_DELETE = "pendingDelete"
        const val EXTRA_TAB = "tab"
        const val TAB_TO_DELETE = 0
        const val TAB_POSITIVE = 1

        fun intent(context: Context, tab: Int) =
            Intent(context, SkipListSettingsActivity::class.java).putExtra(EXTRA_TAB, tab)
    }

    /** Chemins en attente de la confirmation de suppression d'Android 11+. */
    private var pendingDelete: ArrayList<String>? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val deleteLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val paths = pendingDelete
            pendingDelete = null
            if (result.resultCode == RESULT_OK && paths != null) onDeleted(paths)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDelete = savedInstanceState?.getStringArrayList(STATE_PENDING_DELETE)
        enableEdgeToEdge()
        setContentView(R.layout.activity_blacklist_settings)
        val topAppBar = findViewById<MaterialToolbar>(R.id.topAppBar)
        val tabLayout = findViewById<TabLayout>(R.id.tab_layout)
        val viewPager2 = findViewById<ViewPager2>(R.id.fragment_viewpager)

        findViewById<AppBarLayout>(R.id.appbarlayout).enableEdgeToEdgePaddingListener()
        findViewById<CollapsingToolbarLayout>(R.id.collapsingtoolbar).title =
            getString(R.string.settings_category_skip)
        topAppBar.setNavigationOnClickListener { finish() }

        viewPager2.adapter = object : FragmentStateAdapter(supportFragmentManager, lifecycle) {
            override fun createFragment(position: Int): Fragment =
                SkipListFragment().apply {
                    arguments = Bundle().apply { putInt(EXTRA_TAB, position) }
                }

            override fun getItemCount() = 2
        }
        TabLayoutMediator(tabLayout, viewPager2) { tab, position ->
            tab.text = getString(if (position == TAB_POSITIVE) R.string.skip_list_positive
                else R.string.skip_list_to_delete)
            tab.view.post {
                try {
                    val lp = tab.view.layoutParams as ViewGroup.MarginLayoutParams
                    lp.marginStart = if (position == 0)
                        resources.getDimension(R.dimen.tab_layout_content_padding).toInt() else 0
                    lp.marginEnd = if (position == tabLayout.tabCount - 1)
                        resources.getDimension(R.dimen.tab_layout_content_padding).toInt() else 0
                    tab.view.layoutParams = lp
                } catch (_: IllegalStateException) {
                }
            }
        }.attach()
        viewPager2.setCurrentItem(intent.getIntExtra(EXTRA_TAB, TAB_TO_DELETE), false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingDelete?.let { outState.putStringArrayList(STATE_PENDING_DELETE, it) }
    }

    /** Une remise à zéro dans une liste change aussi l'autre. */
    fun reloadAll() {
        supportFragmentManager.fragments.filterIsInstance<SkipListFragment>().forEach { it.reload() }
    }

    override fun runIntentForDelete(intent: IntentSender, bundle: Bundle) {
        try {
            deleteLauncher.launch(IntentSenderRequest.Builder(intent).build())
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "error launching delete request", e)
            pendingDelete = null
        }
    }

    override fun onStart() {
        super.onStart()
        controllerFuture = MediaController.Builder(this,
            SessionToken(this, ComponentName(this, GramophonePlaybackService::class.java)))
            .buildAsync()
    }

    override fun onStop() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onStop()
    }

    /**
     * Joue le morceau tout de suite : il est inséré juste après le morceau en cours,
     * la file d'attente (liste aléatoire comprise) est gardée.
     */
    fun play(song: ScoredSong) {
        val item = song.item ?: return
        val future = controllerFuture ?: return
        future.addListener({
            val controller = try {
                future.get()
            } catch (e: Exception) {
                Log.e(TAG, "media controller unavailable", e)
                return@addListener
            }
            if (controller.mediaItemCount == 0) {
                controller.setMediaItem(item)
            } else {
                val index = controller.currentMediaItemIndex + 1
                controller.addMediaItem(index, item)
                controller.seekToDefaultPosition(index)
            }
            controller.prepare()
            controller.play()
            Toast.makeText(this, getString(R.string.skip_list_playing,
                item.mediaMetadata.title ?: File(song.path).nameWithoutExtension),
                Toast.LENGTH_SHORT).show()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun songLabel(song: ScoredSong): String {
        val meta = song.item?.mediaMetadata
        val title = meta?.title ?: File(song.path).nameWithoutExtension
        return if (meta?.artist != null) "• $title – ${meta.artist}" else "• $title"
    }

    /**
     * Demande confirmation avec la liste des morceaux, puis les efface. Android 11+ ajoute
     * sa propre confirmation. Les autres morceaux restent dans la liste.
     */
    fun deleteSongs(songs: List<ScoredSong>) {
        val deletable = songs.filter { it.item != null }
        if (deletable.isEmpty()) return
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.skip_list_delete_selected, deletable.size))
            .setMessage(getString(R.string.skip_list_delete_selected_confirm) + "\n\n" +
                    deletable.joinToString("\n") { songLabel(it) })
            .setPositiveButton(R.string.delete) { _, _ -> doDelete(deletable) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun doDelete(deletable: List<ScoredSong>) {
        val paths = ArrayList(deletable.map { it.path })
        pendingDelete = paths
        lifecycleScope.launch {
            val res = withContext(Dispatchers.Default) {
                ItemManipulator.deleteSongs(this@SkipListSettingsActivity,
                    deletable.map { File(it.path) to it.item!!.requireMediaStoreId() })
            }
            // null : confirmation d'Android en cours, la suite arrive dans deleteLauncher
            if (res == null) return@launch
            pendingDelete = null
            res.invoke()
            onDeleted(paths)
        }
    }

    private fun onDeleted(paths: List<String>) {
        SkipScores.reset(this, paths)
        supportFragmentManager.fragments.filterIsInstance<SkipListFragment>()
            .forEach { it.unselect(paths) }
        reloadAll()
    }
}

class SkipListFragment : Fragment() {
    private companion object {
        const val STATE_SELECTED = "selected"
    }

    private var adapter: SkipAdapter? = null
    /** Chemins cochés ; seuls les morceaux présents dans la bibliothèque peuvent l'être. */
    private val selected = mutableSetOf<String>()
    private val isToDelete get() = requireArguments().getInt(SkipListSettingsActivity.EXTRA_TAB) ==
            SkipListSettingsActivity.TAB_TO_DELETE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getStringArrayList(STATE_SELECTED)?.let { selected.addAll(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val rootView = inflater.inflate(R.layout.fragment_blacklist_settings, container, false)
        val recyclerView = rootView.findViewById<RecyclerView>(R.id.recyclerview)
        recyclerView.enableEdgeToEdgePaddingListener()
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = SkipAdapter().also { recyclerView.adapter = it }
        return rootView
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_SELECTED, ArrayList(selected))
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    override fun onDestroyView() {
        adapter = null
        super.onDestroyView()
    }

    fun unselect(paths: Collection<String>) {
        selected.removeAll(paths.toSet())
    }

    fun reload() {
        if (!isAdded || view == null) return
        viewLifecycleOwner.lifecycleScope.launch {
            val all = SkipReview.load(requireContext())
            val list = if (isToDelete)
                SkipReview.toDelete(all, SkipScores.threshold(requireContext()))
            else SkipReview.positive(all)
            // une sélection ne survit que pour les morceaux encore listés
            selected.retainAll(list.filter { it.item != null }.map { it.path }.toSet())
            adapter?.submit(list)
        }
    }

    private fun resetAndRefresh(paths: List<String>) {
        SkipScores.reset(requireContext(), paths)
        (activity as? SkipListSettingsActivity)?.reloadAll()
    }

    private fun delete(songs: List<ScoredSong>) {
        (activity as? SkipListSettingsActivity)?.deleteSongs(songs)
    }

    private inner class SkipAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private var list: List<ScoredSong> = emptyList()
        private val deletable get() = list.filter { it.item != null }

        fun submit(newList: List<ScoredSong>) {
            list = newList
            @Suppress("NotifyDataSetChanged")
            notifyDataSetChanged()
        }

        override fun getItemCount() = list.size + 1
        override fun getItemViewType(position: Int) = if (position == 0) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return object : RecyclerView.ViewHolder(inflater.inflate(
                if (viewType == 0) R.layout.adapter_skip_header else R.layout.adapter_skip_score,
                parent, false)) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val v = holder.itemView
            if (position == 0) {
                bindHeader(v)
                return
            }
            val song = list[position - 1]
            val canDelete = song.item != null
            val meta = song.item?.mediaMetadata
            v.findViewById<TextView>(R.id.title).text =
                meta?.title ?: File(song.path).nameWithoutExtension
            v.findViewById<TextView>(R.id.subtitle).text =
                meta?.artist ?: File(song.path).parent
            v.findViewById<TextView>(R.id.score).text =
                if (song.score > 0) "+${song.score}" else song.score.toString()
            v.findViewById<ImageButton>(R.id.reset).setOnClickListener {
                resetAndRefresh(listOf(song.path))
            }
            v.findViewById<MaterialCheckBox>(R.id.select).apply {
                setOnCheckedChangeListener(null)
                isEnabled = canDelete
                isChecked = song.path in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(song.path) else selected.remove(song.path)
                    notifyItemChanged(0)
                }
            }
            // toucher le morceau le joue (fichier absent de la bibliothèque : rien à jouer)
            if (canDelete) v.setOnClickListener {
                (activity as? SkipListSettingsActivity)?.play(song)
            }
            else v.setOnClickListener(null)
            v.isClickable = canDelete
        }

        private fun bindHeader(v: View) {
            v.findViewById<TextView>(R.id.empty).visibility =
                if (list.isEmpty()) View.VISIBLE else View.GONE
            v.findViewById<MaterialButton>(R.id.reset_all).apply {
                isEnabled = list.isNotEmpty()
                setOnClickListener {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.skip_list_reset_all)
                        .setMessage(R.string.skip_list_reset_all_confirm)
                        .setPositiveButton(R.string.skip_list_reset_all) { _, _ ->
                            resetAndRefresh(list.map { it.path })
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                }
            }
            v.findViewById<MaterialButton>(R.id.delete_now).apply {
                visibility = if (isToDelete) View.VISIBLE else View.GONE
                isEnabled = list.isNotEmpty()
                setOnClickListener {
                    // retour à l'écran principal, qui efface (avec la confirmation d'Android)
                    SkipReview.shownThisSession = false
                    startActivity(Intent(requireContext(), MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                }
            }
            val candidates = deletable
            v.findViewById<View>(R.id.selection_bar).visibility =
                if (candidates.isEmpty()) View.GONE else View.VISIBLE
            v.findViewById<MaterialButton>(R.id.select_all).apply {
                isEnabled = selected.size < candidates.size
                setOnClickListener {
                    selected.addAll(candidates.map { it.path })
                    @Suppress("NotifyDataSetChanged")
                    notifyDataSetChanged()
                }
            }
            v.findViewById<MaterialButton>(R.id.select_none).apply {
                isEnabled = selected.isNotEmpty()
                setOnClickListener {
                    selected.clear()
                    @Suppress("NotifyDataSetChanged")
                    notifyDataSetChanged()
                }
            }
            v.findViewById<MaterialButton>(R.id.delete_selected).apply {
                text = getString(R.string.skip_list_delete_selected, selected.size)
                isEnabled = selected.isNotEmpty()
                setOnClickListener { delete(candidates.filter { it.path in selected }) }
            }
        }
    }
}
