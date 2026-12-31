package com.example.data

import com.example.R

object PbsKidsPack {
    const val PACK_ID = "pbs_kids"

    val pack: NetworkPack = NetworkPack(
        id = PACK_ID,
        displayName = "PBS Kids Shows",
        tagline = "Neighborhood friends, science explorers, and storybook heroes",
        accent = NetworkAccent.PBS_KIDS,
        bannerRes = R.drawable.img_pack_pbs_kids_1798372756311,
        characters = pbsKidsCharactersPart1 + pbsKidsCharactersPart2,
    )
}
