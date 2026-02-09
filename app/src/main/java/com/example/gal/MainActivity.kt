package com.example.gal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // nothing here – we'll update Compose state via mutableState in onCreate
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var hasMediaPermission by mutableStateOf(checkReadPermission())
        var hasNotificationPermission by mutableStateOf(checkNotificationPermission())
        val launcher = requestPermissionLauncher
        val settingsManager = SettingsManager(this)

        setContent {
            val isDarkMode = remember { mutableStateOf(settingsManager.isDarkMode) }
            val backgroundColor = stringToColor(isDarkMode.value)
            val textColor = getTextColor(isDarkMode.value)

            Surface(color = backgroundColor) {
                GalleryScreen(
                    onVideoClick = { uri ->
                        val intent = Intent(Intent.ACTION_VIEW)
                        intent.setDataAndType(uri, "video/*")
                        try {
                            startActivity(Intent.createChooser(intent, "재생할 앱 선택"))
                        } catch (e: Exception) {
                            val fallbackIntent = Intent(this@MainActivity, VideoPlayerActivity::class.java)
                            fallbackIntent.putExtra("uri", uri.toString())
                            startActivity(fallbackIntent)
                        }
                    },
                    onImageClick = { uri ->
                        val i = Intent(this@MainActivity, ImageViewerActivity::class.java)
                        i.putExtra("uri", uri)
                        startActivity(i)
                    },
                    hasReadPermission = hasMediaPermission,
                    onRequestPermissions = {
                        val perms = mutableListOf<String>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            perms.add(Manifest.permission.READ_MEDIA_IMAGES)
                            perms.add(Manifest.permission.READ_MEDIA_VIDEO)
                            perms.add(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        launcher.launch(perms.toTypedArray())
                        hasMediaPermission = checkReadPermission()
                        hasNotificationPermission = checkNotificationPermission()
                    },
                    settingsManager = settingsManager,
                    isDarkMode = isDarkMode.value,
                    backgroundColor = backgroundColor,
                    textColor = textColor,
                    onThemeModeChange = { newMode ->
                        isDarkMode.value = newMode
                        settingsManager.isDarkMode = newMode
                    }
                )
            }
        }
    }

    private fun requestRuntimePermission() {
        // legacy helper (kept for compatibility)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            ))
        } else {
            requestPermissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
        }
    }

    private fun checkReadPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
}

fun stringToColor(isDarkMode: Boolean): Color {
    return if (isDarkMode) Color.Black else Color.White
}

fun getTextColor(isDarkMode: Boolean): Color {
    return if (isDarkMode) Color.White else Color.Black
}

@Composable
fun GalleryScreen(
    onVideoClick: (Uri) -> Unit,
    onImageClick: (Uri) -> Unit,
    hasReadPermission: Boolean,
    onRequestPermissions: () -> Unit,
    settingsManager: SettingsManager,
    isDarkMode: Boolean,
    backgroundColor: Color,
    textColor: Color,
    onThemeModeChange: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf(listOf<MediaFolder>()) }
    var currentFolder by remember { mutableStateOf<MediaFolder?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    
    var sortOption by remember { mutableStateOf(settingsManager.sortOption) }
    var sortAscending by remember { mutableStateOf(settingsManager.sortAscending) }
    var filterVideo by remember { mutableStateOf(settingsManager.filterVideo) }
    var filterImage by remember { mutableStateOf(settingsManager.filterImage) }
    var filterGif by remember { mutableStateOf(settingsManager.filterGif) }
    var filterRaw by remember { mutableStateOf(settingsManager.filterRaw) }
    var filterSvg by remember { mutableStateOf(settingsManager.filterSvg) }
    var hiddenFolders by remember { mutableStateOf(settingsManager.hiddenFolders) }
    var favoriteFolders by remember { mutableStateOf(settingsManager.favoriteFolders) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedFolders by remember { mutableStateOf(setOf<String>()) }
    
    // Temporary filter states for dialog
    var tempFilterVideo by remember { mutableStateOf(filterVideo) }
    var tempFilterImage by remember { mutableStateOf(filterImage) }
    var tempFilterGif by remember { mutableStateOf(filterGif) }
    var tempFilterRaw by remember { mutableStateOf(filterRaw) }
    var tempFilterSvg by remember { mutableStateOf(filterSvg) }
    var showMediaNames by remember { mutableStateOf(settingsManager.showMediaNames) }

    fun loadFolders() {
        scope.launch {
            isRefreshing = true
            try {
                val filterTypes = mutableSetOf<MediaType>()
                if (filterVideo) filterTypes.add(MediaType.VIDEO)
                if (filterImage) filterTypes.add(MediaType.IMAGE)
                if (filterGif) filterTypes.add(MediaType.GIF)
                if (filterRaw) filterTypes.add(MediaType.RAW)
                if (filterSvg) filterTypes.add(MediaType.SVG)
                
                val allFolders = MediaStoreRepository.loadMediaFolders(
                    sortOption = sortOption,
                    sortAscending = sortAscending,
                    filterTypes = filterTypes,
                    hiddenFolders = hiddenFolders
                )
                
                folders = if (searchQuery.isEmpty()) {
                    allFolders
                } else {
                    allFolders.filter { it.name.contains(searchQuery, ignoreCase = true) }
                }
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(hasReadPermission, sortOption, sortAscending, filterVideo, filterImage, filterGif, filterRaw, filterSvg, hiddenFolders, searchQuery) {
        if (hasReadPermission) {
            loadFolders()
        }
    }

    LaunchedEffect(showFilterDialog) {
        if (showFilterDialog) {
            tempFilterVideo = filterVideo
            tempFilterImage = filterImage
            tempFilterGif = filterGif
            tempFilterRaw = filterRaw
            tempFilterSvg = filterSvg
        }
    }

    if (!hasReadPermission) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("권한이 필요합니다. 사진/동영상 접근을 허용해 주세요.", color = textColor, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRequestPermissions) {
                Text("권한 요청")
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(backgroundColor)) {
        TopAppBar(
            title = {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("검색", color = if (isDarkMode) Color.Gray else Color.DarkGray, fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth().height(32.dp).padding(vertical = 2.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {}),
                    textStyle = androidx.compose.material.LocalTextStyle.current.copy(fontSize = 11.sp, lineHeight = 11.sp),
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        textColor = textColor,
                        backgroundColor = if (isDarkMode) Color(0x33FFFFFF) else Color(0x33000000),
                        focusedBorderColor = textColor,
                        unfocusedBorderColor = if (isDarkMode) Color.Gray else Color.LightGray
                    )
                )
            },
            modifier = Modifier.height(50.dp),
            backgroundColor = backgroundColor,
            actions = {
                IconButton(onClick = { showFilterDialog = true }) {
                    Icon(Icons.Default.Menu, contentDescription = "filter", tint = textColor)
                }
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Default.Info, contentDescription = "sort", tint = textColor)
                }
                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "settings", tint = textColor)
                }
            }
        )

        if (currentFolder == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (selectionMode) {
                    Box(modifier = Modifier.fillMaxWidth().background(Color(0x33FFFFFF)).padding(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${selectedFolders.size}개 선택", color = textColor, modifier = Modifier.weight(1f))
                            Button(onClick = { 
                                hiddenFolders = hiddenFolders + selectedFolders
                                settingsManager.hiddenFolders = hiddenFolders
                                selectionMode = false
                                selectedFolders = setOf()
                                loadFolders()
                            }) {
                                Text("숨기기")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { 
                                selectionMode = false
                                selectedFolders = setOf()
                            }) {
                                Text("취소")
                            }
                        }
                    }
                }
                
                SwipeRefresh(
                    state = rememberSwipeRefreshState(isRefreshing),
                    onRefresh = { loadFolders() }
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                    items(folders) { folder ->
                        val isFavorite = folder.name in favoriteFolders
                        val isSelected = folder.name in selectedFolders
                        
                        Column(modifier = Modifier
                            .padding(8.dp)
                            .background(
                                if (isSelected) Color(0x66FFFFFF) else Color.Transparent,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                            )
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        if (selectionMode) {
                                            selectedFolders = if (isSelected) {
                                                selectedFolders - folder.name
                                            } else {
                                                selectedFolders + folder.name
                                            }
                                        } else {
                                            currentFolder = folder
                                        }
                                    },
                                    onLongPress = {
                                        selectionMode = true
                                        selectedFolders = setOf(folder.name)
                                    }
                                )
                            }
                        ) {
                            Box(modifier = Modifier
                                .height(120.dp)
                                .fillMaxWidth()
                            ) {
                                AsyncImage(
                                    model = folder.cover,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isFavorite) {
                                        Icon(
                                            Icons.Default.Favorite,
                                            contentDescription = "별",
                                            tint = Color(0xFFFFB300),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "${folder.items.size}",
                                        color = textColor,
                                        modifier = Modifier.padding(start = 2.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    folder.name,
                                    color = textColor,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = {
                                        favoriteFolders = if (isFavorite) {
                                            favoriteFolders - folder.name
                                        } else {
                                            favoriteFolders + folder.name
                                        }
                                        settingsManager.favoriteFolders = favoriteFolders
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "즐겨찾기",
                                        tint = if (isFavorite) Color(0xFFFFB300) else textColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(currentFolder!!.name, color = textColor) },
                    backgroundColor = backgroundColor,
                    navigationIcon = {
                        IconButton(onClick = { currentFolder = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "back", tint = textColor)
                        }
                    }
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(120.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    items(currentFolder!!.items) { item ->
                        Column(modifier = Modifier
                            .padding(4.dp)
                            .clickable {
                                if (item.isVideo) {
                                    onVideoClick(item.uri)
                                } else {
                                    onImageClick(item.uri)
                                }
                            }
                        ) {
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .background(Color.Gray)
                            ) {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (item.isVideo) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "play",
                                        tint = textColor,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .align(Alignment.Center)
                                    )
                                }
                            }
                            if (showMediaNames) {
                                Text(
                                    text = item.uri.lastPathSegment ?: "unknown",
                                    color = textColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.foundation.text.TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(2.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortMenu) {
        AlertDialog(
            onDismissRequest = { showSortMenu = false },
            title = { Text("정렬 옵션") },
            text = {
                Column {
                    listOf("날짜" to "date", "이름" to "name", "크기" to "size").forEach { (label, opt) ->
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                sortOption = opt
                                settingsManager.sortOption = opt
                                showSortMenu = false
                            }
                            .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = sortOption == opt, onClick = null)
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    Divider()
                    listOf("오름차순" to true, "내림차순" to false).forEach { (label, ascending) ->
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                sortAscending = ascending
                                settingsManager.sortAscending = ascending
                            }
                            .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = sortAscending == ascending, onClick = null)
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortMenu = false }) {
                    Text("닫기")
                }
            }
        )
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("필터") },
            text = {
                Column {
                    listOf(
                        "동영상" to { tempFilterVideo = !tempFilterVideo },
                        "사진" to { tempFilterImage = !tempFilterImage },
                        "GIF" to { tempFilterGif = !tempFilterGif },
                        "RAW" to { tempFilterRaw = !tempFilterRaw },
                        "SVG" to { tempFilterSvg = !tempFilterSvg }
                    ).forEach { (label, toggle) ->
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggle() }
                            .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val checked = when (label) {
                                "동영상" -> tempFilterVideo
                                "사진" -> tempFilterImage
                                "GIF" -> tempFilterGif
                                "RAW" -> tempFilterRaw
                                "SVG" -> tempFilterSvg
                                else -> false
                            }
                            Checkbox(checked = checked, onCheckedChange = null)
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showFilterDialog = false }) {
                        Text("취소")
                    }
                    TextButton(onClick = { 
                        filterVideo = tempFilterVideo
                        filterImage = tempFilterImage
                        filterGif = tempFilterGif
                        filterRaw = tempFilterRaw
                        filterSvg = tempFilterSvg
                        settingsManager.filterVideo = filterVideo
                        settingsManager.filterImage = filterImage
                        settingsManager.filterGif = filterGif
                        settingsManager.filterRaw = filterRaw
                        settingsManager.filterSvg = filterSvg
                        showFilterDialog = false
                    }) {
                        Text("적용")
                    }
                }
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("설정") },
            text = {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("표시")
                    Row(modifier = Modifier.fillMaxWidth().clickable {
                        showMediaNames = !showMediaNames
                        settingsManager.showMediaNames = showMediaNames
                    }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = showMediaNames, onCheckedChange = null)
                        Text("미디어 이름 표시", modifier = Modifier.padding(start = 8.dp))
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("테마")
                    Row(modifier = Modifier.fillMaxWidth().clickable {
                        onThemeModeChange(!isDarkMode)
                    }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isDarkMode, onCheckedChange = null)
                        Text(if (isDarkMode) "다크 모드" else "라이트 모드", modifier = Modifier.padding(start = 8.dp))
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("숨김 폴더 (${hiddenFolders.size}개)")
                    if (hiddenFolders.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            hiddenFolders.forEach { folderName ->
                                Button(
                                    onClick = {
                                        hiddenFolders = hiddenFolders - folderName
                                        settingsManager.hiddenFolders = hiddenFolders
                                    },
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Text("$folderName ✕", fontSize = MaterialTheme.typography.caption.fontSize)
                                }
                            }
                        }
                    } else {
                        Text("없음", color = Color.Gray, fontSize = MaterialTheme.typography.caption.fontSize)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("닫기")
                }
            }
        )
    }
}
