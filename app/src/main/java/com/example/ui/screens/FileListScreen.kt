package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DocumentEntity
import com.example.data.local.PageBookmarkEntity
import com.example.data.model.FileCategory
import com.example.data.model.SortOption
import com.example.engine.FormatUtils
import com.example.ui.components.CategoryTabsRow
import com.example.ui.components.EmptyFilesState
import com.example.ui.components.FileListRow
import com.example.ui.components.QuickActionCardsRow
import com.example.ui.components.RecentlyAddedRow
import com.example.ui.components.SkeletonFileList
import com.example.ui.theme.BrandRed

enum class FileListTabMode(val title: String) {
    ALL("All files"),
    RECENT("Recent"),
    BOOKMARKS("Bookmarks"),
}

@Composable
fun FileListScreen(
    mode: FileListTabMode,
    documents: List<DocumentEntity>,
    pageBookmarks: List<PageBookmarkEntity>,
    recentlyAddedCount: Int,
    selectedCategory: FileCategory,
    searchQuery: String,
    sortOption: SortOption,
    isInitialLoading: Boolean,
    currentFolderName: String?,
    showingRecentlyAddedOnly: Boolean,
    darkMode: Boolean,
    onSelectCategory: (FileCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onToggleDarkMode: () -> Unit,
    onImportFiles: () -> Unit,
    onImageToPdf: () -> Unit,
    onCreateFolder: () -> Unit,
    onOpenRecentlyAdded: () -> Unit,
    onExitSubView: () -> Unit,
    onFileClick: (DocumentEntity) -> Unit,
    onFileMoreClick: (DocumentEntity) -> Unit,
    onOpenPageBookmark: (PageBookmarkEntity) -> Unit,
    onDeletePageBookmark: (PageBookmarkEntity) -> Unit,
    onGrantFolderAccess: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (currentFolderName != null || showingRecentlyAddedOnly) 4.dp else 16.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentFolderName != null || showingRecentlyAddedOnly) {
                IconButton(onClick = onExitSubView, modifier = Modifier.testTag("subview_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            Text(
                text = when {
                    showingRecentlyAddedOnly -> "Recently added"
                    currentFolderName != null -> currentFolderName
                    else -> mode.title
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (mode == FileListTabMode.ALL && currentFolderName == null && !showingRecentlyAddedOnly && onGrantFolderAccess != null) {
                IconButton(
                    onClick = onGrantFolderAccess,
                    modifier = Modifier.testTag("folder_access_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Scan all files",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            IconButton(
                onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) onSearchQueryChange("")
                },
                modifier = Modifier.testTag("search_toggle_button"),
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = "Search files",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Box {
                IconButton(
                    onClick = { sortExpanded = true },
                    modifier = Modifier.testTag("sort_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort files",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    containerColor = MaterialTheme.colorScheme.background,
                ) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal,
                                    color = if (option == sortOption) BrandRed else MaterialTheme.colorScheme.onBackground,
                                )
                            },
                            trailingIcon = if (option == sortOption) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = BrandRed, modifier = Modifier.size(18.dp)) }
                            } else null,
                            onClick = {
                                onSelectSort(option)
                                sortExpanded = false
                            },
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleDarkMode,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                Icon(
                    imageVector = if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle theme",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Animated search input
        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search files by name...") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = BrandRed,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("search_input"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            if (currentFolderName == null && !showingRecentlyAddedOnly) {
                item(key = "quick_actions") {
                    Spacer(modifier = Modifier.height(6.dp))
                    QuickActionCardsRow(
                        onImportFiles = onImportFiles,
                        onImageToPdf = onImageToPdf,
                        onCreateFolder = onCreateFolder,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item(key = "category_tabs") {
                CategoryTabsRow(
                    selected = selectedCategory,
                    onSelect = onSelectCategory,
                )
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            }

            if (mode == FileListTabMode.ALL && currentFolderName == null && !showingRecentlyAddedOnly && searchQuery.isBlank() && selectedCategory == FileCategory.ALL) {
                item(key = "recently_added") {
                    RecentlyAddedRow(
                        count = recentlyAddedCount,
                        onClick = onOpenRecentlyAdded,
                    )
                }
            }

            if (isInitialLoading) {
                item(key = "skeleton") {
                    SkeletonFileList(count = 5)
                }
            } else if (documents.isEmpty() && (mode != FileListTabMode.BOOKMARKS || pageBookmarks.isEmpty())) {
                item(key = "empty") {
                    EmptyFilesState()
                }
            } else {
                items(
                    items = documents,
                    key = { "doc_${it.id}" },
                ) { doc ->
                    FileListRow(
                        document = doc,
                        onClick = { onFileClick(doc) },
                        onMoreClick = { onFileMoreClick(doc) },
                    )
                }
            }

            // Per-page bookmarks section inside Bookmarks tab
            if (mode == FileListTabMode.BOOKMARKS && pageBookmarks.isNotEmpty()) {
                item(key = "page_bookmarks_header") {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = BrandRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bookmarked pages",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                items(
                    items = pageBookmarks,
                    key = { "pb_${it.id}" },
                ) { pb ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPageBookmark(pb) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${pb.pageIndex + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandRed,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pb.documentName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Page ${pb.pageIndex + 1} · ${FormatUtils.formatDate(pb.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeletePageBookmark(pb) }) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = "Remove page bookmark",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
