package com.cupcake

import android.app.Application
import androidx.room.Room
import com.cupcake.ai.CharacterManager
import com.cupcake.ai.EnergyManager
import com.cupcake.data.source.local.AppDatabase
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CupCakeApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()

        // Enable WebView inspection
        android.webkit.WebView.setWebContentsDebuggingEnabled(true)

        // Initialize character manager
        CharacterManager.initialize(filesDir)

        // Bring back the floating companion if it was running before the process
        // died — the foreground service keeps the process (and cached model) alive.
        com.cupcake.service.ShimejiPetService.restoreIfRunning(this)

        // Initialize Energy Manager (loads saved state)
        EnergyManager(this)

        // Initialize Native Llama Engine
        com.cupcake.ai.LlamaEngine.initialize(this)

        // Warm the active on-device model in the background for instant first replies
        com.cupcake.ai.ModelPreloader.preload(this)

        // Pre-create database
        Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "cupcake.db"
        ).build()

        // Initialize proactive companion outreach
        com.cupcake.ai.ProactiveEngagementManager.initialize(this)

        // Initialize CupCake's point-costing demands (snacks, attention, rematches...)
        com.cupcake.ai.DemandManager.initialize(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .respectCacheHeaders(false)
            .build()
    }
}