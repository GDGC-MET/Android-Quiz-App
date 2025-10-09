package com.example.quizappminiproject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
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

    companion object {
        private const val QUIZ_PROMPT_TEMPLATE = """
            Generate a quiz with 5 multiple-choice questions about %s.
            Provide the response as a JSON object that matches the following Kotlin data classes:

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

            Your response should be only the JSON object, without any extra text or formatting.
        """
    }

    fun generateQuiz(topic: String) {
        viewModelScope.launch {
            _uiState.value = QuizUiState.Loading
            try {
                val prompt = QUIZ_PROMPT_TEMPLATE.format(topic)
                val response = generativeModel.generateContent(prompt)
                response.text?.let { rawText ->
                    val json = extractJson(rawText)
                    if (json.isNotBlank()) {
                        val quizData = Json.decodeFromString<QuizData>(json)
                        resetQuizState(quizData)
                        _uiState.value = QuizUiState.Success(quizData)
                    } else {
                        _uiState.value = QuizUiState.Error("Received an empty or invalid response from the API.")
                    }
                } ?: run {
                    _uiState.value = QuizUiState.Error("Received an empty response from the API.")
                }
            } catch (e: Exception) {
                _uiState.value = QuizUiState.Error(e.localizedMessage ?: "An unknown error occurred")
            }
        }
    }

    private fun extractJson(response: String): String {
        // Try to extract JSON from code fences, else fallback to the whole response
        val hasFences = response.contains("```")
        return if (hasFences) {
            response.substringAfter("```json")
                .substringBeforeLast("```")
                .trim()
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
            if (_selectedAnswer.value == correctAnswerIndex) {
                _score.value = _score.value + 1
            }
            if (_currentQuestionIndex.value < quizData.questions.size - 1) {
                _currentQuestionIndex.value = _currentQuestionIndex.value + 1
                _selectedAnswer.value = null
            } else {
                _quizFinished.value = true
            }
        }
    }

    fun resetQuiz() {
        val currentState = _uiState.value
        if (currentState is QuizUiState.Success) {
            resetQuizState(currentState.quizData)
        } else {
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

    // Optional: Use Firebase GenAI to provide an explanation for the current answer
    fun explainAnswer() {
        val currentState = _uiState.value
        if (currentState is QuizUiState.Success && _selectedAnswer.value != null) {
            viewModelScope.launch {
                val question = currentState.quizData.questions[_currentQuestionIndex.value]
                val userAnswerIndex = _selectedAnswer.value!!
                val userAnswer = question.options[userAnswerIndex]
                val correctAnswer = question.options[question.correctAnswerIndex]
                val explanationPrompt = """
                    Explain why '$userAnswer' is ${if (userAnswerIndex == question.correctAnswerIndex) "correct" else "incorrect"} 
                    for the question: "${question.question}". The correct answer is "$correctAnswer".
                """.trimIndent()
                try {
                    val response = generativeModel.generateContent(explanationPrompt)
                    // You can add a state to display explanation, here just log or pass to UI
                    // For example:
                    // _answerExplanation.value = response.text.orEmpty()
                } catch (e: Exception) {
                    // Handle explanation error
                }
            }
        }
    }
}