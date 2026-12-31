package com.example.data

import kotlin.random.Random

/**
 * Central extensible registry of trivia network packs.
 * To add a new network later, create a new NetworkPack and append it to [playablePacks].
 */
class TriviaRepository(
    val playablePacks: List<NetworkPack> = listOf(
        PbsKidsPack.pack,
        DisneyMoviesPack.pack,
        NetflixKidsPack.pack,
        AmazonKidsPack.pack,
    ),
    val upcomingNetworks: List<UpcomingNetwork> = emptyList(),
) {
    companion object {
        const val MIX_ALL_PACK_ID = "mix_all"
    }

    val totalCharacterCount: Int
        get() = playablePacks.sumOf { it.characters.size }

    fun getPackDisplayName(packId: String): String {
        if (packId == MIX_ALL_PACK_ID) return "Mix All Networks"
        return playablePacks.firstOrNull { it.id == packId }?.displayName ?: "Character Trivia"
    }

    fun getPackAccent(packId: String): NetworkAccent {
        if (packId == MIX_ALL_PACK_ID) return NetworkAccent.MIX_ALL
        return playablePacks.firstOrNull { it.id == packId }?.accent ?: NetworkAccent.MIX_ALL
    }

    fun generateRound(
        packId: String,
        questionCount: Int,
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        val pool: List<Pair<CharacterEntry, NetworkPack>> = if (packId == MIX_ALL_PACK_ID) {
            playablePacks.flatMap { pack -> pack.characters.map { it to pack } }
        } else {
            val pack = playablePacks.firstOrNull { it.id == packId } ?: playablePacks.first()
            pack.characters.map { it to pack }
        }

        val selected = pool.shuffled(random).take(questionCount.coerceAtMost(pool.size))
        return selected.map { (entry, pack) ->
            buildQuestion(entry = entry, pack = pack, random = random)
        }
    }

    private fun buildQuestion(
        entry: CharacterEntry,
        pack: NetworkPack,
        random: Random,
    ): QuizQuestion {
        // Start with curated wrong options, then backfill from the same network if fewer than 3 unique distractors exist.
        val distinctWrong = linkedSetOf<String>()
        entry.distractors.forEach { distractor ->
            if (!distractor.equals(entry.name, ignoreCase = true) && distinctWrong.size < 3) {
                distinctWrong.add(distractor)
            }
        }
        if (distinctWrong.size < 3) {
            pack.characters
                .map { it.name }
                .filter { !it.equals(entry.name, ignoreCase = true) }
                .shuffled(random)
                .forEach { fallback ->
                    if (distinctWrong.size < 3) {
                        distinctWrong.add(fallback)
                    }
                }
        }

        val allOptions = (distinctWrong.take(3) + entry.name).shuffled(random)
        val correctIndex = allOptions.indexOf(entry.name)
        return QuizQuestion(
            entry = entry,
            networkName = pack.displayName,
            options = allOptions,
            correctIndex = correctIndex,
        )
    }
}
