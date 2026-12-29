package com.koki.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.koki.data.repository.TaskRepository
import com.koki.di.ReceiverEntryPoint
import com.koki.service.ReminderScheduler
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, ReceiverEntryPoint::class.java)
        val repo = ep.taskRepository()
        val scheduler = ep.scheduler()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repo.pending().forEach { scheduler.schedule(it) }
            } finally { pending.finish() }
        }
    }
}
