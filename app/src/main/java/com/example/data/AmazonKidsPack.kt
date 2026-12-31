package com.example.data

import com.example.R

object AmazonKidsPack {
    const val PACK_ID = "amazon_kids"

    val pack: NetworkPack = NetworkPack(
        id = PACK_ID,
        displayName = "Amazon Kids",
        tagline = "Storybook heroes, secret museums, wildlife rescues, and clever loops",
        accent = NetworkAccent.AMAZON_KIDS,
        bannerRes = R.drawable.img_pack_amazon_kids,
        isVectorBanner = true,
        characters = amazonKidsCharactersPart1 + amazonKidsCharactersPart2,
    )
}
