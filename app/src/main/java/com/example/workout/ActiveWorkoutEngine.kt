package com.example.workout

import com.example.data.PlannedExercise

sealed interface WorkoutSessionState {
    data class ActiveSet(
        val exerciseIndex: Int,
        val setNumber: Int,
        val totalSets: Int
    ) : WorkoutSessionState

    data class Resting(
        val nextExerciseIndex: Int,
        val nextSetNumber: Int,
        val totalRestSeconds: Int,
        val remainingSeconds: Int
    ) : WorkoutSessionState

    data class Completed(
        val totalExercises: Int,
        val totalSetsCompleted: Int,
        val elapsedMinutes: Int
    ) : WorkoutSessionState
}

/**
 * Pure Kotlin state machine powering Calora's interactive set-by-set & rest-countdown mode.
 */
object ActiveWorkoutEngine {

    fun totalSets(exercises: List<PlannedExercise>): Int =
        exercises.sumOf { it.sets.coerceAtLeast(1) }

    fun initialState(exercises: List<PlannedExercise>): WorkoutSessionState {
        if (exercises.isEmpty()) {
            return WorkoutSessionState.Completed(
                totalExercises = 0,
                totalSetsCompleted = 0,
                elapsedMinutes = 0
            )
        }
        return WorkoutSessionState.ActiveSet(
            exerciseIndex = 0,
            setNumber = 1,
            totalSets = exercises.first().sets.coerceAtLeast(1)
        )
    }

    fun completeCurrentSet(
        exercises: List<PlannedExercise>,
        current: WorkoutSessionState.ActiveSet,
        elapsedMinutes: Int
    ): WorkoutSessionState {
        val currentEx = exercises.getOrNull(current.exerciseIndex)
            ?: return WorkoutSessionState.Completed(exercises.size, totalSets(exercises), elapsedMinutes.coerceAtLeast(1))

        val isLastSetOfExercise = current.setNumber >= currentEx.sets.coerceAtLeast(1)
        val isLastExercise = current.exerciseIndex >= exercises.lastIndex

        if (isLastSetOfExercise && isLastExercise) {
            return WorkoutSessionState.Completed(
                totalExercises = exercises.size,
                totalSetsCompleted = totalSets(exercises),
                elapsedMinutes = elapsedMinutes.coerceAtLeast(1)
            )
        }

        val nextExerciseIndex = if (isLastSetOfExercise) current.exerciseIndex + 1 else current.exerciseIndex
        val nextSetNumber = if (isLastSetOfExercise) 1 else current.setNumber + 1
        val restSeconds = currentEx.restSeconds.coerceIn(5, 600)

        return WorkoutSessionState.Resting(
            nextExerciseIndex = nextExerciseIndex,
            nextSetNumber = nextSetNumber,
            totalRestSeconds = restSeconds,
            remainingSeconds = restSeconds
        )
    }

    fun tickRest(
        exercises: List<PlannedExercise>,
        current: WorkoutSessionState.Resting
    ): WorkoutSessionState {
        val nextSeconds = current.remainingSeconds - 1
        return if (nextSeconds <= 0) {
            advanceAfterRest(exercises, current)
        } else {
            current.copy(remainingSeconds = nextSeconds)
        }
    }

    fun adjustRest(
        current: WorkoutSessionState.Resting,
        deltaSeconds: Int
    ): WorkoutSessionState.Resting {
        val updated = (current.remainingSeconds + deltaSeconds).coerceIn(5, 600)
        val newTotal = maxOf(current.totalRestSeconds, updated)
        return current.copy(remainingSeconds = updated, totalRestSeconds = newTotal)
    }

    fun advanceAfterRest(
        exercises: List<PlannedExercise>,
        current: WorkoutSessionState.Resting
    ): WorkoutSessionState {
        val nextEx = exercises.getOrNull(current.nextExerciseIndex)
            ?: return WorkoutSessionState.Completed(exercises.size, totalSets(exercises), 1)
        return WorkoutSessionState.ActiveSet(
            exerciseIndex = current.nextExerciseIndex,
            setNumber = current.nextSetNumber,
            totalSets = nextEx.sets.coerceAtLeast(1)
        )
    }

    fun completedSetsCount(
        exercises: List<PlannedExercise>,
        state: WorkoutSessionState
    ): Int = when (state) {
        is WorkoutSessionState.ActiveSet -> {
            val prev = exercises.take(state.exerciseIndex).sumOf { it.sets.coerceAtLeast(1) }
            prev + (state.setNumber - 1).coerceAtLeast(0)
        }
        is WorkoutSessionState.Resting -> {
            val prev = exercises.take(state.nextExerciseIndex).sumOf { it.sets.coerceAtLeast(1) }
            prev + (state.nextSetNumber - 1).coerceAtLeast(0)
        }
        is WorkoutSessionState.Completed -> totalSets(exercises)
    }
}
