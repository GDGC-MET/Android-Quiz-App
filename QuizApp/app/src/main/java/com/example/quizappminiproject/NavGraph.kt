// In your NavGraph.kt file

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.quizappminiproject.HomeScreen
import com.example.quizappminiproject.QuizScreen
import com.example.quizappminiproject.ResultScreen
import com.example.quizappminiproject.ThemeManager

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    themeManager: ThemeManager
) {
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(navController = navController)
        }
        composable("quiz") {
            QuizScreen(navController = navController)
        }
        composable(
            route = "result/{score}",
            arguments = listOf(navArgument("score") { type = NavType.IntType })
        ) { backStackEntry ->
            val score = backStackEntry.arguments?.getInt("score") ?: 0
            ResultScreen(navController = navController, score = score)
        }
    }
}


