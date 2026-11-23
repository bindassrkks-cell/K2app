package com.deniscerri.ytdl.ui.smartfolders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.viewmodel.SmartFolderViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SmartFoldersFragment : Fragment() {
    private lateinit var smartFolderViewModel: SmartFolderViewModel
    private lateinit var folderAdapter: SmartFolderAdapter
    private lateinit var foldersRecycler: RecyclerView
    private lateinit var emptyState: View
    private lateinit var countView: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_smart_folders, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        smartFolderViewModel = ViewModelProvider(requireActivity())[SmartFolderViewModel::class.java]
        foldersRecycler = view.findViewById(R.id.smart_folders_recycler)
        emptyState = view.findViewById(R.id.library_empty_state)
        countView = view.findViewById(R.id.library_count)

        folderAdapter = SmartFolderAdapter(R.layout.item_smart_folder_grid) { folder ->
            findNavController().navigate(
                R.id.smartFolderDetailFragment,
                bundleOf("folderId" to folder.id)
            )
        }
        foldersRecycler.layoutManager = GridLayoutManager(requireContext(), responsiveSpanCount())
        foldersRecycler.adapter = folderAdapter
        foldersRecycler.setHasFixedSize(false)

        view.findViewById<View>(R.id.library_scan_button).setOnClickListener {
            findNavController().navigate(R.id.homeFragment)
        }

        lifecycleScope.launch {
            smartFolderViewModel.folders.collectLatest { folders ->
                folderAdapter.submitList(folders)
                countView.text = getString(R.string.folder_count, folders.size)
                emptyState.isVisible = folders.isEmpty()
                foldersRecycler.isVisible = folders.isNotEmpty()
            }
        }
    }

    private fun responsiveSpanCount(): Int = when (resources.configuration.screenWidthDp) {
        in 840..Int.MAX_VALUE -> 4
        in 600..839 -> 3
        else -> 2
    }
}
