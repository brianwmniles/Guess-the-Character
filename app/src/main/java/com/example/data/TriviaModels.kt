package com.example.data

import androidx.annotation.DrawableRes

enum class NetworkAccent {
    PBS_KIDS,
    DISNEY_MOVIES,
    NETFLIX_KIDS,
    AMAZON_KIDS,
    MIX_ALL,
    UPCOMING,
}

data class CharacterEntry(
    val id: String,
    val name: String,
    val sourceTitle: String,
    val whoIsClue: String,
    val hint: String,
    val funFact: String,
    val distractors: List<String>,
    val wikiPageTitle: String = name,
) {
    val fullPrompt: String
        get() = "Who is $whoIsClue"
}

data class NetworkPack(
    val id: String,
    val displayName: String,
    val tagline: String,
    val accent: NetworkAccent,
    @param:DrawableRes val bannerRes: Int?,
    val isVectorBanner: Boolean = false,
    val characters: List<CharacterEntry>,
)

data class UpcomingNetwork(
    val id: String,
    val displayName: String,
    val tagline: String,
)

data class QuizQuestion(
    val entry: CharacterEntry,
    val networkName: String,
    val options: List<String>,
    val correctIndex: Int,
)

data class AnsweredRecord(
    val question: QuizQuestion,
    val selectedIndex: Int,
    val isCorrect: Boolean,
    val usedHint: Boolean,
)
