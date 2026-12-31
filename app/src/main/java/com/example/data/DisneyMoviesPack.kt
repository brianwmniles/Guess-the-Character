package com.example.data

import com.example.R

object DisneyMoviesPack {
    const val PACK_ID = "disney_movies"

    val pack: NetworkPack = NetworkPack(
        id = PACK_ID,
        displayName = "Disney Movies",
        tagline = "Enchanted kingdoms, Pixar pals, and unforgettable animated legends",
        accent = NetworkAccent.DISNEY_MOVIES,
        bannerRes = R.drawable.img_pack_disney_movies_1798372754525,
        characters = disneyMoviesCharactersPart1 + disneyMoviesCharactersPart2,
    )
}
