package com.example.quizappminiproject

import android.app.Application
import com.google.firebase.FirebaseApp

class QuizApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
