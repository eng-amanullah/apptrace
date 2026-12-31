package com.apptrace.feature.mockstudio.model

import kotlinx.serialization.Serializable

/** Mobile-friendly visual builder component palette (13 supported block types). */
@Serializable
enum class MockSiteComponentType(val displayLabel: String) {
    HEADER("Header"),
    HERO_SECTION("Hero"),
    TEXT("Text"),
    BUTTON("Button"),
    IMAGE("Image"),
    INPUT("Input"),
    FORM("Form"),
    CARD("Card"),
    LIST("List"),
    NAVIGATION_BAR("Nav Bar"),
    MODAL("Modal"),
    ALERT("Alert Banner"),
    API_BLOCK("API Call Block"),
}

/** Single block inside a [MockSitePage]. */
@Serializable
data class MockSiteComponent(
    val id: String,
    val type: MockSiteComponentType,
    val title: String,
    val body: String = "",
    val actionLabel: String = "",
    val actionTarget: String = "",
    val apiEndpoint: String = "",
    val apiMethod: String = "GET",
)
