package com.example.gal

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.BottomAppBar
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

class ImageViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val uri = intent.getParcelableExtra<Uri>("uri")
        val imageName = uri?.lastPathSegment ?: "Image"
        
        setContent {
            if (uri != null) {
                ImageViewerScreen(
                    uri = uri,
                    imageName = imageName,
                    onClose = { finish() },
                    onDelete = { finish() },
                    onShare = { shareImage(uri) }
                )
            }
        }
    }

    private fun shareImage(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
        }
        startActivity(Intent.createChooser(intent, "공유"))
    }
}

@Composable
fun ImageViewerScreen(
    uri: Uri,
    imageName: String,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var rotationDegrees by remember { mutableStateOf(0f) }
    var isFavorite by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Top AppBar
        TopAppBar(
            title = {
                Text(
                    imageName,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp
                )
            },
            navigationIcon = {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "back", tint = Color.White)
                }
            },
            actions = {
                IconButton(onClick = { rotationDegrees = (rotationDegrees + 90) % 360 }) {
                    Icon(Icons.Default.RotateRight, contentDescription = "회전", tint = Color.White)
                }
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Info, contentDescription = "정보", tint = Color.White)
                }
                IconButton(onClick = { showMenu = !showMenu }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "메뉴", tint = Color.White)
                }
            },
            backgroundColor = Color(0x33FFFFFF)
        )

        // Menu Dropdown
        if (showMenu) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(Color(0xFFEEEEEE))
            ) {
                MenuItem("이름 변경") { showMenu = false }
                MenuItem("복사") { showMenu = false }
                MenuItem("이동") { showMenu = false }
            }
        }

        // Image Viewer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = uri,
                contentDescription = imageName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(rotationZ = rotationDegrees)
            )
        }

        // Bottom AppBar
        BottomAppBar(
            backgroundColor = Color(0x33FFFFFF),
            modifier = Modifier.height(56.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { isFavorite = !isFavorite }) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "즐겨찾기",
                        tint = if (isFavorite) Color(0xFFFFB300) else Color.White
                    )
                }
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Edit, contentDescription = "수정", tint = Color.White)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "공유", tint = Color.White)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "삭제", tint = Color(0xFFFF6B6B))
                }
            }
        }
    }
}

@Composable
fun MenuItem(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp),
        color = Color.Black
    )
}

import androidx.compose.material.DropdownMenu
import androidx.compose.ui.graphics.graphicsLayer

