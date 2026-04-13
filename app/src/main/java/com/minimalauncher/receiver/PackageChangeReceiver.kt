package com.minimalauncher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.minimalauncher.repository.AppRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PackageChangeReceiver : BroadcastReceiver() {

    @Inject lateinit var repo: AppRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repo.refreshAppList()
            } finally {
                pending.finish()
            }
        }
    }
}
