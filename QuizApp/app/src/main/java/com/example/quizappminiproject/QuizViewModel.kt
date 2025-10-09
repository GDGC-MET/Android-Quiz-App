package com.example.quizappminiproject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

sealed interface QuizUiState {
    data object Initial : QuizUiState
    data object Loading : QuizUiState
    data class Success(val quizData: QuizData) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

class QuizViewModel : ViewModel() {

    private val generativeModel = Firebase.ai.generativeModel(
        modelName = "gemini-2.0-flash"
    )

    private val _uiState = MutableStateFlow<QuizUiState>(QuizUiState.Initial)
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _selectedAnswer = MutableStateFlow<Int?>(null)
    val selectedAnswer: StateFlow<Int?> = _selectedAnswer.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    private val _quizFinished = MutableStateFlow(false)
    val quizFinished: StateFlow<Boolean> = _quizFinished.asStateFlow()

    fun generateQuiz(topic: String) {
        viewModelScope.launch {
            _uiState.value = QuizUiState.Loading
            try {
                // Use text prompt instead of .functionCall
                val prompt = """
                    Generate a 5-question multiple-choice quiz on the topic "$topic".
                    Respond only with JSON matching the QuizData structure:
                    
                    {
                        "questions": [
                            {
                                "question": "string",
                                "options": ["string"],
                                "correctAnswerIndex": 0
                            }
                        ]
                    }
                """.trimIndent()

                val content = Content.Builder().text(prompt).build()
                val response = generativeModel.generateContent(content)

                val rawText = response.text.orEmpty()
                val json = extractJson(rawText)

                if (json.isNotBlank()) {
                    val quizData = Json.decodeFromString<QuizData>(json)
                    resetQuizState(quizData)
                    _uiState.value = QuizUiState.Success(quizData)
                } else {
                    _uiState.value = QuizUiState.Error("Received empty or invalid quiz data")
                }
            } catch (e: Exception) {
                _uiState.value = QuizUiState.Error(e.localizedMessage ?: "Unknown error")
            }
        }
    }

    private fun extractJson(response: String): String {
        val hasFences = response.contains("```")
        return if (hasFences) {
            response.substringAfter("```json").substringBeforeLast("```").trim()
        } else {
            response.trim()
        }
    }

    fun selectAnswer(index: Int) {
        _selectedAnswer.value = index
    }

    fun nextQuestion() {
        val currentState = _uiState.value
        if (currentState is QuizUiState.Success) {
            val quizData = currentState.quizData
            val correctAnswerIndex = quizData.questions[_currentQuestionIndex.value].correctAnswerIndex
            if (_selectedAnswer.value == correctAnswerIndex) _score.value += 1
            if (_currentQuestionIndex.value < quizData.questions.size - 1) {
                _currentQuestionIndex.value += 1
                _selectedAnswer.value = null
            } else {
                _quizFinished.value = true
            }
        }
    }

    fun resetQuiz() {
        val currentState = _uiState.value
        if (currentState is QuizUiState.Success) resetQuizState(currentState.quizData)
        else {
            _currentQuestionIndex.value = 0
            _selectedAnswer.value = null
            _score.value = 0
            _quizFinished.value = false
            _uiState.value = QuizUiState.Initial
        }
    }

    private fun resetQuizState(quizData: QuizData) {
        _currentQuestionIndex.value = 0
        _selectedAnswer.value = null
        _score.value = 0
        _quizFinished.value = false
        _uiState.value = QuizUiState.Success(quizData)
    }
}
