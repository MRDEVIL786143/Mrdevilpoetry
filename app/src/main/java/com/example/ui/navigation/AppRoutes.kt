package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object HomeRoute

@Serializable
data class ExploreRoute(val initialCategory: String? = null)

@Serializable
object SearchRoute

@Serializable
object CreateHubRoute

@Serializable
object FavoritesRoute

@Serializable
object SettingsRoute

@Serializable
data class PoemDetailRoute(val poemId: String)

@Serializable
data class CardStudioRoute(
    val poemId: String? = null,
    val customUrdu: String? = null,
    val customRoman: String? = null,
    val customCategory: String? = null,
    val customType: String? = null,
    val customAuthor: String? = null
)

@Serializable
object AboutRoute

@Serializable
object PrivacyPolicyRoute

@Serializable
object CommunityRoute

@Serializable
object CommunityRulesRoute
