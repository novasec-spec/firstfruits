package com.novasec.firstfruits

import android.app.Application
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.reminder.Reminder

class FirstfruitsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Reminder.createChannel(this)
        Reminder.schedule(this)
        // Warm the Bible text off the main thread so the reader opens instantly.
        Thread { Bible.load(this) }.start()
    }
}
