package com.repwise.app

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.repwise.app.notifications.AppForeground
import com.repwise.app.notifications.Channels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RepwiseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Channels.create(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) { AppForeground.isForeground = true }
            override fun onStop(owner: LifecycleOwner) { AppForeground.isForeground = false }
        })
    }
}
