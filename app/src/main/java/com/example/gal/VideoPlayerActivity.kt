package com.example.gal

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class VideoPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uriString = intent?.getStringExtra("uri")
        val uri = uriString?.let { Uri.parse(it) }

        setContent {
            AndroidView(factory = { ctx ->
                VideoView(ctx).apply {
                    uri?.let {
                        setVideoURI(it)
                        val mc = MediaController(ctx)
                        mc.setAnchorView(this)
                        setMediaController(mc)
                        requestFocus()
                        start()
                    }
                }
            }, modifier = Modifier)
        }
    }
}
