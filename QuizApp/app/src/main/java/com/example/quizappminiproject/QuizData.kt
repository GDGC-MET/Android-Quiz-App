package com.example.quizappminiproject

import kotlinx.serialization.Serializable

@Serializable
data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int
)

@Serializable
data class QuizData(
    val questions: List<QuizQuestion>
)
