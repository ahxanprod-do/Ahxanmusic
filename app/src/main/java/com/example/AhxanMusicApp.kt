package com.example

import android.app.Application
import com.example.data.local.AhxanDatabase

class AhxanMusicApp : Application() {
    val database: AhxanDatabase by lazy { AhxanDatabase.getInstance(this) }
}
