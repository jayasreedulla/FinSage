package com.finsage.app.data.model

data class Budget(
    val id: String = "",
    val userId: String = "",
    val category: String = "",
    val limitAmount: Double = 0.0,
    val spentAmount: Double = 0.0,
    val period: String = "Monthly"
)
