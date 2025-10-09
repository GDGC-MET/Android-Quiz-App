package com.example.quizappminiproject

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController

@Composable
fun QuizScreen(
    navController: NavHostController,
    viewModel: QuizViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (val state = uiState) {
            is QuizUiState.Initial -> {
                QuizTopicInput(onGenerateClick = { topic ->
                    viewModel.generateQuiz(topic)
                })
            }
            is QuizUiState.Loading -> {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Generating your quiz...",
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            is QuizUiState.Success -> {
                QuizContent(
                    quizData = state.quizData,
                    viewModel = viewModel,
                    onQuizFinished = { score, totalQuestions ->
                        navController.navigate("result/$score")
                    }

                )
            }
            is QuizUiState.Error -> {
                Text(
                    text = "Error: ${state.message}",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = { viewModel.generateQuiz("Science") /* Or reset state */ }) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun QuizTopicInput(onGenerateClick: (String) -> Unit) {
    var topic by remember { mutableStateOf("") }

    Text(
        text = "Quiz App",
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(16.dp))
    OutlinedTextField(
        value = topic,
        onValueChange = { topic = it },
        label = { Text("Enter a topic for the quiz") },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(16.dp))
    Button(
        onClick = { onGenerateClick(topic) },
        enabled = topic.isNotBlank(),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text("Generate Quiz", fontSize = 16.sp)
    }
}

@Composable
fun QuizContent(
    quizData: QuizData,
    viewModel: QuizViewModel,
    onQuizFinished: (Int, Int) -> Unit
) {
    val currentQuestionIndex by viewModel.currentQuestionIndex.collectAsState()
    val selectedAnswer by viewModel.selectedAnswer.collectAsState()
    val score by viewModel.score.collectAsState()
    val quizFinished by viewModel.quizFinished.collectAsState()

    if (quizFinished) {
        onQuizFinished(score, quizData.questions.size)
    }

    val currentQuestion = quizData.questions[currentQuestionIndex]
    val questionText = currentQuestion.question
    val options = currentQuestion.options

    Text(
        text = "Question ${currentQuestionIndex + 1} of ${quizData.questions.size}",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    LinearProgressIndicator(
        progress = { (currentQuestionIndex + 1).toFloat() / quizData.questions.size },
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    )
    Text(
        text = questionText,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 24.dp)
    )

    options.forEachIndexed { index, option ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .selectable(
                    selected = selectedAnswer == index,
                    onClick = { viewModel.selectAnswer(index) }
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (selectedAnswer == index)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                else
                    MaterialTheme.colorScheme.surface
            )
        ) {
            Text(
                text = option,
                modifier = Modifier.padding(16.dp),
                fontSize = 16.sp,
                color = if (selectedAnswer == index)
                    MaterialTheme.colorScheme.onPrimary
                else
                    MaterialTheme.colorScheme.onSurface
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = {
            viewModel.nextQuestion()
        },
        enabled = selectedAnswer != null,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text(
            text = if (currentQuestionIndex < quizData.questions.size - 1) "Next Question" else "Finish Quiz",
            fontSize = 16.sp
        )
    }
}
