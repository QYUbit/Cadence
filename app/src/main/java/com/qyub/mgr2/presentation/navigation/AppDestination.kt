package com.qyub.mgr2.presentation.navigation

import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
sealed interface AppDestination : JavaSerializable

@Serializable
data object Timeline : AppDestination

@Serializable
data object Todos : AppDestination

@Serializable
data object Settings : AppDestination

@Serializable
data class EventEdit(
    val eventId: Int?,
    val occurrenceDate: String? = null,
    val isScheduled: Boolean = true
) : AppDestination

fun AppDestination.showDrawer(): Boolean = when(this) {
    is EventEdit -> false
    else -> true
}
