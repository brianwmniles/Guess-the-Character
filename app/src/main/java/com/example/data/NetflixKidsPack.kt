package com.example.data

import com.example.R

object NetflixKidsPack {
    const val PACK_ID = "netflix_kids"

    val pack: NetworkPack = NetworkPack(
        id = PACK_ID,
        displayName = "Netflix Kids",
        tagline = "Musical stars, dollhouse pals, rescue pups, and bedtime favorites",
        accent = NetworkAccent.NETFLIX_KIDS,
        bannerRes = R.drawable.img_pack_netflix_kids_1798736595336,
        characters = netflixKidsCharactersPart1 + netflixKidsCharactersPart2,
    )
}
