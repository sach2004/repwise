package com.repwise.app.content.exercise

import com.repwise.app.domain.model.MovementPattern

object ExerciseCatalog {
    val all: List<Exercise> by lazy {
        lowerBodyExercises + upperBodyExercises + armsCoreCardioExercises
    }

    private val byId: Map<String, Exercise> by lazy { all.associateBy { it.id } }

    fun get(id: String): Exercise? = byId[id]
    fun require(id: String): Exercise = byId[id] ?: error("Unknown exercise $id")
    fun byPattern(p: MovementPattern): List<Exercise> = all.filter { it.pattern == p }
}
