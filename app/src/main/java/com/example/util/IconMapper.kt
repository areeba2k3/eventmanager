package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

object IconMapper {
    fun getIconByName(name: String?): ImageVector {
        return when (name?.lowercase()?.trim()) {
            "person" -> Icons.Default.Person
            "medical_services" -> Icons.Default.MedicalServices
            "directions_car" -> Icons.Default.DirectionsCar
            "home" -> Icons.Default.Home
            "subscriptions" -> Icons.Default.Subscriptions
            "event" -> Icons.Default.Event
            "build" -> Icons.Default.Build
            "pets" -> Icons.Default.Pets
            "school" -> Icons.Default.School
            "computer" -> Icons.Default.Computer
            "work" -> Icons.Default.Work
            "shopping" -> Icons.Default.ShoppingBag
            "flight" -> Icons.Default.Flight
            else -> Icons.Default.Event
        }
    }
}
