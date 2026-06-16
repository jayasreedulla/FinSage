package com.finsage.app.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsage.app.data.model.Budget
import com.finsage.app.ui.components.CustomTextField
import com.finsage.app.viewmodel.FinanceViewModel

@Composable
fun BudgetScreen(viewModel: FinanceViewModel) {
    val budgets by viewModel.budgets.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }
    var deletingBudget by remember { mutableStateOf<Budget?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Set Budget")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Budget Management",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (budgets.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No budgets set yet.\nTap + to define your first category budget!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(budgets) { budget ->
                        BudgetItemRow(
                            budget = budget,
                            onEdit = { editingBudget = budget },
                            onDelete = { deletingBudget = budget }
                        )
                    }
                }
            }
        }
    }

    // Set/Add Budget Dialog
    if (showAddDialog) {
        BudgetDialog(
            title = "Set Category Budget",
            categories = viewModel.expenseCategories,
            onDismiss = { showAddDialog = false },
            onSave = { category, limit ->
                viewModel.createOrUpdateBudget(category, limit,
                    onSuccess = { showAddDialog = false },
                    onError = { /* handle error */ }
                )
            }
        )
    }

    // Edit Budget Dialog
    if (editingBudget != null) {
        BudgetDialog(
            title = "Edit Budget",
            categories = viewModel.expenseCategories,
            initialCategory = editingBudget!!.category,
            initialLimit = editingBudget!!.limitAmount,
            isCategoryLocked = true,
            onDismiss = { editingBudget = null },
            onSave = { category, limit ->
                viewModel.createOrUpdateBudget(category, limit,
                    onSuccess = { editingBudget = null },
                    onError = { /* handle error */ }
                )
            }
        )
    }

    // Delete confirmation dialog
    if (deletingBudget != null) {
        AlertDialog(
            onDismissRequest = { deletingBudget = null },
            title = { Text("Delete Budget") },
            text = { Text("Are you sure you want to delete the budget for category '${deletingBudget!!.category}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBudget(deletingBudget!!.id)
                        deletingBudget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBudget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun BudgetItemRow(
    budget: Budget,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val usageRatio = if (budget.limitAmount > 0.0) budget.spentAmount / budget.limitAmount else 0.0
    val usagePercentage = (usageRatio * 100).toInt()
    
    // Choose color based on consumption level
    val progressColor = when {
        usageRatio < 0.75 -> Color(0xFF00E676)  // Green
        usageRatio < 1.0 -> Color(0xFFFFB800)   // Amber
        else -> Color(0xFFFF6584)               // Red (exceeded)
    }

    val remaining = budget.limitAmount - budget.spentAmount

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Category, edit/delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = budget.category,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Target values
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Spent", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$${String.format("%.2f", budget.spentAmount)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = progressColor)
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text("Limit", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$${String.format("%.2f", budget.limitAmount)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { usageRatio.coerceIn(0.0, 1.0).toFloat() },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color.Transparent, RoundedCornerShape(4.dp))
            )

            // Progress labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${usagePercentage}% spent",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = progressColor
                )
                
                Text(
                    text = if (remaining >= 0.0) "$${String.format("%.2f", remaining)} left" else "$${String.format("%.2f", -remaining)} over limit!",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (remaining >= 0.0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFFF6584)
                )
            }
        }
    }
}

@Composable
fun BudgetDialog(
    title: String,
    categories: List<String>,
    initialCategory: String = "",
    initialLimit: Double = 0.0,
    isCategoryLocked: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(if (initialCategory.isNotBlank()) initialCategory else (categories.firstOrNull() ?: "")) }
    var limitStr by remember { mutableStateOf(if (initialLimit > 0.0) initialLimit.toString() else "") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Category selection dropdown (locked if editing)
                if (isCategoryLocked) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        label = { Text("Category") },
                        enabled = false,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { dropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "Category: $selectedCategory", fontSize = 14.sp)
                                Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        selectedCategory = cat
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Limit Textfield
                CustomTextField(
                    value = limitStr,
                    onValueChange = { limitStr = it; validationError = null },
                    label = "Monthly Limit Amount ($)",
                    leadingIcon = Icons.Default.Add, // placeholder
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = limitStr.toDoubleOrNull()
                    if (limit == null || limit <= 0.0) {
                        validationError = "Please enter a valid limit greater than zero"
                    } else if (selectedCategory.isBlank()) {
                        validationError = "Please select a category"
                    } else {
                        onSave(selectedCategory, limit)
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
