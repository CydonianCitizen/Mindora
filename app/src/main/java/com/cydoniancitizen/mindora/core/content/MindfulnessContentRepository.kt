package com.cydoniancitizen.mindora.core.content

import com.cydoniancitizen.mindora.core.content.model.LibraryMeditation
import com.cydoniancitizen.mindora.core.content.model.MindfulnessPath

/** Reads the bundled mindfulness content: ordered paths and the standalone meditation library. */
interface MindfulnessContentRepository {
    suspend fun getPaths(): List<MindfulnessPath>

    /** In catalogue order. */
    suspend fun getMeditations(): List<LibraryMeditation>
}

fun List<LibraryMeditation>.findMeditation(meditationId: String): LibraryMeditation? =
    firstOrNull { it.id == meditationId }
