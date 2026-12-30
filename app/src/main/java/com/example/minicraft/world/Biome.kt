package com.example.minicraft.world

import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.Strings

enum class Biome {
    PLAINS,
    FOREST,
    MOUNTAINS,
    DESERT,
    BEACH,
    OCEAN,
    RIVER,
    SNOWY,
    ISLAND,
    SWAMP,
    SAVANNA,
    CHERRY_GROVE;

    fun localizedName(lang: AppLanguage): String = when (this) {
        PLAINS -> Strings.biomePlains(lang)
        FOREST -> Strings.biomeForest(lang)
        MOUNTAINS -> Strings.biomeMountains(lang)
        DESERT -> Strings.biomeDesert(lang)
        BEACH -> Strings.biomeBeach(lang)
        OCEAN -> Strings.biomeOcean(lang)
        RIVER -> Strings.biomeRiver(lang)
        SNOWY -> Strings.biomeSnowy(lang)
        ISLAND -> Strings.biomeIsland(lang)
        SWAMP -> Strings.biomeSwamp(lang)
        SAVANNA -> Strings.biomeSavanna(lang)
        CHERRY_GROVE -> Strings.biomeCherryGrove(lang)
    }
}
