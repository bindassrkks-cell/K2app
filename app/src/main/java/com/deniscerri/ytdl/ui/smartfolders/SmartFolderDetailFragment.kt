package com.deniscerri.ytdl.ui.smartfolders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.deniscerri.ytdl.MainActivity
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.models.ResultItem
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.database.viewmodel.SmartFolderViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmartFolderDetailFragment : Fragment() {
    private lateinit var smartFolderViewModel: SmartFolderViewModel
    private lateinit var downloadViewModel: DownloadViewModel
    private lateinit var videoAdapter: SmartFolderVideoAdapter
    private lateinit var titleView: TextView
    private lateinit var sourceView: TextView
    private lateinit var countView: TextView
    private lateinit var downloadButton: MaterialButton
    private var folderItems: List<ResultItem> = emptyList()
    private var folderId: Long = -1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_smart_folder_detail, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        folderId = arguments?.getLong("folderId", -1L) ?: -1L
        smartFolderViewModel = ViewModelProvider(requireActivity())[SmartFolderViewModel::class.java]
        downloadViewModel = ViewModelProvider(requireActivity())[DownloadViewModel::class.java]
        titleView = view.findViewById(R.id.folder_detail_title)
        sourceView = view.findViewById(R.id.folder_detail_source)
        countView = view.findViewById(R.id.folder_detail_count)
        downloadButton = view.findViewById(R.id.download_folder_button)
        val recycler = view.findViewById<RecyclerView>(R.id.folder_video_list)
        val toolbar = view.findViewById<MaterialToolbar>(R.id.smart_folder_toolbar)
        toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        videoAdapter = SmartFolderVideoAdapter { item -> openResultDetails(item) }
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = videoAdapter

        downloadButton.isEnabled = false
        downloadButton.setOnClickListener { downloadWholeFolder() }
        loadFolder()
    }

    private fun loadFolder() {
        if (folderId < 0L) {
            showFolderUnavailable()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val folder = withContext(Dispatchers.IO) { smartFolderViewModel.getFolder(folderId) }
                if (folder == null) {
                    showFolderUnavailable()
                    return@launch
                }
                folderItems = withContext(Dispatchers.IO) { smartFolderViewModel.decodeItems(folder) }
                titleView.text = folder.title
                sourceView.text = folder.website.ifBlank { folder.sourceUrl }
                countView.text = getString(R.string.folder_video_count_with_cap, folderItems.size)
                videoAdapter.submitList(folderItems)
                downloadButton.text = getString(R.string.download_folder_count, folderItems.size)
                downloadButton.isEnabled = folderItems.isNotEmpty()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                showFolderUnavailable()
            }
        }
    }

    private fun downloadWholeFolder() {
        val snapshots = folderItems
        if (snapshots.isEmpty()) return
        downloadButton.isEnabled = false
        downloadButton.text = getString(R.string.folder_download_preparing)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                downloadViewModel.prepareResultSnapshotsForProcessing(snapshots)
                findNavController().navigate(R.id.downloadMultipleBottomSheetDialog2)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                downloadButton.isEnabled = true
                downloadButton.text = getString(R.string.download_folder_count, snapshots.size)
                Toast.makeText(
                    requireContext(),
                    getString(R.string.folder_download_failed),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openResultDetails(item: ResultItem) {
        findNavController().navigate(R.id.resultCardDetailsDialog, bundleOf("result" to item))
    }

    private fun showFolderUnavailable() {
        if (!isAdded) return
        Toast.makeText(requireContext(), R.string.folder_unavailable, Toast.LENGTH_LONG).show()
        if (!findNavController().navigateUp()) {
            (activity as? MainActivity)?.onBackPressedDispatcher?.onBackPressed()
        }
    }
}
