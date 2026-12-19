package com.example

import com.example.ai.AiFoodAnalyzer
import com.example.data.CaloraExtrasState
import com.example.data.CaloraExtrasStore
import com.example.data.MealExtra
import com.example.data.MealType
import com.example.data.PlannedExercise
import com.example.data.WeeklyMealPlanItem
import com.example.data.WorkoutDayPlan
import com.example.workout.ActiveWorkoutEngine
import com.example.workout.WorkoutSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CaloraFeaturesUnitTest {

    @Test
    fun parseAnalysisJson_stripsMarkdownAndClampsValues() {
        val raw = """
            ```json
            {
              "mealName": "Izgara Tavuk Salata",
              "portion": "1 büyük kase (~320g)",
              "calories": 485,
              "proteinG": 42,
              "carbsG": 18,
              "fatG": 24,
              "confidence": "yüksek",
              "notes": "Protein oranı dengeli bir öğün."
            }
            ```
        """.trimIndent()

        val result = AiFoodAnalyzer.parseAnalysisJson(raw)
        assertEquals("Izgara Tavuk Salata", result.mealName)
        assertEquals("1 büyük kase (~320g)", result.portion)
        assertEquals(485, result.calories)
        assertEquals(42, result.proteinG)
        assertEquals(18, result.carbsG)
        assertEquals(24, result.fatG)
        assertEquals("yüksek", result.confidence)
    }

    @Test
    fun activeWorkoutEngine_runsFullSetRestNextExerciseAndCompleteFlow() {
        val exercises = listOf(
            PlannedExercise(id = "e1", name = "Squat Jump", sets = 2, targetValue = 10, restSeconds = 45),
            PlannedExercise(id = "e2", name = "Plank", sets = 1, targetValue = 30, isTimedSeconds = true, restSeconds = 30)
        )

        var state: WorkoutSessionState = ActiveWorkoutEngine.initialState(exercises)
        assertTrue(state is WorkoutSessionState.ActiveSet)
        assertEquals(0, (state as WorkoutSessionState.ActiveSet).exerciseIndex)
        assertEquals(1, state.setNumber)

        // Finish Squat Jump Set 1 -> Rest 45s before Set 2
        state = ActiveWorkoutEngine.completeCurrentSet(exercises, state, elapsedMinutes = 1)
        assertTrue(state is WorkoutSessionState.Resting)
        val rest1 = state as WorkoutSessionState.Resting
        assertEquals(0, rest1.nextExerciseIndex)
        assertEquals(2, rest1.nextSetNumber)
        assertEquals(45, rest1.remainingSeconds)

        // Skip rest -> Squat Jump Set 2
        state = ActiveWorkoutEngine.advanceAfterRest(exercises, rest1)
        assertTrue(state is WorkoutSessionState.ActiveSet)
        assertEquals(2, (state as WorkoutSessionState.ActiveSet).setNumber)

        // Finish Squat Jump Set 2 -> Rest 45s before Plank Set 1
        state = ActiveWorkoutEngine.completeCurrentSet(exercises, state, elapsedMinutes = 3)
        assertTrue(state is WorkoutSessionState.Resting)
        val rest2 = state as WorkoutSessionState.Resting
        assertEquals(1, rest2.nextExerciseIndex)
        assertEquals(1, rest2.nextSetNumber)

        // Tick down to 0 -> automatically advances to Plank Set 1
        var ticked: WorkoutSessionState = rest2.copy(remainingSeconds = 1)
        ticked = ActiveWorkoutEngine.tickRest(exercises, ticked as WorkoutSessionState.Resting)
        assertTrue(ticked is WorkoutSessionState.ActiveSet)
        assertEquals(1, (ticked as WorkoutSessionState.ActiveSet).exerciseIndex)

        // Finish final set -> Completed (no trailing rest!)
        val done = ActiveWorkoutEngine.completeCurrentSet(exercises, ticked, elapsedMinutes = 5)
        assertTrue(done is WorkoutSessionState.Completed)
        val completed = done as WorkoutSessionState.Completed
        assertEquals(2, completed.totalExercises)
        assertEquals(3, completed.totalSetsCompleted)
        assertEquals(5, completed.elapsedMinutes)
    }

    @Test
    fun extrasStore_roundTripsMealExtrasPlansAndUpcomingSummary() {
        val extrasMap = mapOf(
            "m1" to MealExtra(
                mealId = "m1",
                photoPath = "/tmp/m1.jpg",
                portionText = "1 kase",
                proteinG = 25,
                carbsG = 40,
                fatG = 10,
                loggedTimeText = "12:30"
            )
        )
        val decodedExtras = CaloraExtrasStore.decodeMealExtras(CaloraExtrasStore.encodeMealExtras(extrasMap))
        assertEquals(25, decodedExtras["m1"]?.proteinG)
        assertEquals("1 kase", decodedExtras["m1"]?.portionText)

        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
        }
        val state = CaloraExtrasState(
            mealPlans = listOf(
                WeeklyMealPlanItem(
                    id = "p1",
                    dayOfWeek = 1,
                    mealType = MealType.LUNCH,
                    title = "Tavuk Pilav",
                    estimatedCalories = 550,
                    reminderHour = 13,
                    reminderMinute = 0
                )
            ),
            workoutPlans = mapOf(
                1 to WorkoutDayPlan(
                    dayOfWeek = 1,
                    title = "Full Body",
                    reminderHour = 18,
                    reminderMinute = 30,
                    reminderEnabled = true,
                    exercises = listOf(PlannedExercise("x1", "Şınav", 3, 12, false, 45))
                )
            )
        )
        val summary = CaloraExtrasStore.resolveNextUpcomingSummary(state, cal)
        assertEquals("13:00 Öğle Yemeği: Tavuk Pilav", summary)
    }
}
