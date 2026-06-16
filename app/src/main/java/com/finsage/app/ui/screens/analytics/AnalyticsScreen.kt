package com.finsage.app.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsage.app.ui.components.DonutPieChart
import com.finsage.app.ui.components.GradientBarChart
import com.finsage.app.ui.components.SpendingTrendChart
import com.finsage.app.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AnalyticsScreen(viewModel: FinanceViewModel) {
    val expenses by viewModel.expenses.collectAsState()

    // 1. Group expenses for Pie Chart
    val categoryTotals = remember(expenses) {
        expenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
    }

    // 2. Sort categories by size for Bar Chart
    val topCategoriesBar = remember(categoryTotals) {
        categoryTotals.toList()
            .sortedByDescending { it.second }
            .take(6)
            .toMap()
    }

    // 3. Compute last 5 days of spending for Trend Chart
    val trendData = remember(expenses) {
        val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
        val calendar = Calendar.getInstance()
        
        // Setup days: Today, Yesterday, Today-2, Today-3, Today-4
        val dayLabels = mutableListOf<String>()
        val dayAmounts = mutableListOf<Double>()
        
        for (i in 4 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            dayLabels.add(sdf.format(cal.time))
            
            // Sum expenses on this day
            val startOfDay = getStartOfDay(cal.timeInMillis)
            val endOfDay = getEndOfDay(cal.timeInMillis)
            
            val dailySum = expenses.filter { it.date in startOfDay..endOfDay }
                .sumOf { it.amount }
            
            dayAmounts.add(dailySum)
        }
        
        // Fallback to demo trends if there are no expenses yet
        if (expenses.isEmpty() || dayAmounts.sum() == 0.0) {
            Pair(
                listOf(45.0, 112.5, 60.0, 150.0, 133.0),
                listOf("12 Jun", "13 Jun", "14 Jun", "15 Jun", "16 Jun")
            )
        } else {
            Pair(dayAmounts, dayLabels)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Financial Analytics",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Card 1: Pie Chart Breakdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Expense Breakdown",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                DonutPieChart(
                    data = categoryTotals,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Card 2: Bar Chart comparisons
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Top Spending Categories",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                GradientBarChart(
                    data = topCategoriesBar,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Card 3: Spending Trends cubic spline line
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Spending Trends (Last 5 Days)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                SpendingTrendChart(
                    data = trendData.first,
                    labels = trendData.second,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// Helpers for day boundaries calculation
private fun getStartOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timestamp
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun getEndOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timestamp
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    return cal.timeInMillis
}
