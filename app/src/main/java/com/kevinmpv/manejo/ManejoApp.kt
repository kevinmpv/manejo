package com.kevinmpv.manejo

import android.app.Application
import com.kevinmpv.manejo.data.db.ManejoDatabase
import com.kevinmpv.manejo.data.repository.ManejoRepository

class ManejoApp : Application() {
    val database: ManejoDatabase by lazy { ManejoDatabase.getInstance(this) }
    val repository: ManejoRepository by lazy { ManejoRepository(database.dao()) }
}
