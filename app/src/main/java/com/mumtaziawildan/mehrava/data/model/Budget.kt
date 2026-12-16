package com.mumtaziawildan.mehrava.data.model

data class BudgetItem(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Lainnya",
    val plannedAmount: Double = 0.0,
    val actualAmount: Double = 0.0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
