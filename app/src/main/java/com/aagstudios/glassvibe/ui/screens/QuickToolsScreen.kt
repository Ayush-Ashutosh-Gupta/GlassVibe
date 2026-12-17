package com.aagstudios.glassvibe.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.utils.HapticHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val quickToolTabs = listOf(
    "calculator" to "Calculator",
    "expense" to "Expense",
    "scan" to "Scanner",
    "budget" to "Budget",
    "birthday" to "Birthday"
)

/** Real quick tools opened from home-screen widgets (calculator, expense, scanner, budget, birthday). */
@Composable
fun QuickToolsScreen(
    initialTool: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val safeInitial = if (quickToolTabs.any { it.first == initialTool }) initialTool else "calculator"
    var tool by remember { mutableStateOf(safeInitial) }
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
            .testTag("quick_tools_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick Tools",
                color = scheme.onBackground,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                HapticHelper.click(context)
                onBack()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Close Quick Tools", tint = scheme.onBackground)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickToolTabs.forEach { (id, label) ->
                val selected = tool == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(
                            if (selected) scheme.primary.copy(alpha = 0.22f) else scheme.surface.copy(alpha = 0.5f)
                        )
                        .border(
                            GlassTokens.Hairline,
                            if (selected) scheme.primary else scheme.outline.copy(alpha = 0.4f),
                            RoundedCornerShape(GlassTokens.RadiusPill)
                        )
                        .clickable {
                            HapticHelper.click(context)
                            tool = id
                        }
                        .padding(vertical = 8.dp)
                        .testTag("quick_tab_$id"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) scheme.primary else scheme.onBackground.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tool) {
                "calculator" -> CalculatorTool(context)
                "expense" -> ExpenseTool(context)
                "scan" -> ScannerTool()
                "budget" -> BudgetTool(context)
                "birthday" -> BirthdayTool(context)
            }
        }
    }
}

// ---- Calculator (real arithmetic, no fake result) ----

internal fun evaluateExpression(raw: String): Double? {
    val s = raw.replace("×", "*").replace("÷", "/").replace(" ", "")
    if (s.isEmpty()) return null
    val parser = ExprParser(s)
    return try {
        val v = parser.parse()
        if (parser.atEnd() && v.isFinite()) v else null
    } catch (_: Exception) {
        null
    }
}

private class ExprParser(private val s: String) {
    private var pos = 0
    fun atEnd(): Boolean = pos >= s.length
    fun parse(): Double {
        var v = term()
        while (!atEnd()) {
            val c = s[pos]
            if (c == '+' || c == '-') {
                pos++
                v = if (c == '+') v + term() else v - term()
            } else break
        }
        return v
    }
    private fun term(): Double {
        var v = factor()
        while (!atEnd()) {
            val c = s[pos]
            if (c == '*' || c == '/') {
                pos++
                val r = factor()
                v = if (c == '*') v * r else v / r
            } else break
        }
        return v
    }
    private fun factor(): Double {
        if (pos >= s.length) throw IllegalArgumentException("empty")
        val c = s[pos]
        if (c == '-') {
            pos++
            return -factor()
        }
        if (c == '(') {
            pos++
            val v = parse()
            if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("paren")
            pos++
            return v
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        if (start == pos) throw IllegalArgumentException("num")
        return s.substring(start, pos).toDouble()
    }
}

private fun formatCalcValue(v: Double): String {
    if (v == v.toLong().toDouble() && kotlin.math.abs(v) < 1e15) return v.toLong().toString()
    val rounded = String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
    return rounded
}

@Composable
private fun CalculatorTool(context: android.content.Context) {
    var expression by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val keys = listOf(
        "7", "8", "9", "÷",
        "4", "5", "6", "×",
        "1", "2", "3", "-",
        "0", ".", "C", "+"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassTokens.RadiusCard))
                .background(scheme.surface)
                .padding(16.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = expression.ifEmpty { "0" },
                color = scheme.onSurface,
                fontSize = 30.sp,
                fontWeight = FontWeight.Light,
                maxLines = 1,
                modifier = Modifier.testTag("quick_calc_display")
            )
        }
        val liveResult = evaluateExpression(expression)?.let { formatCalcValue(it) }
        if (liveResult != null && liveResult != expression) {
            Text(
                text = "= $liveResult",
                color = scheme.primary,
                fontSize = 18.sp,
                modifier = Modifier.testTag("quick_calc_result")
            )
        }
        keys.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
                            .background(
                                when {
                                    key == "C" -> scheme.error.copy(alpha = 0.16f)
                                    isOp -> scheme.primary.copy(alpha = 0.18f)
                                    else -> scheme.surface.copy(alpha = 0.85f)
                                }
                            )
                            .clickable {
                                HapticHelper.click(context)
                                expression = when (key) {
                                    "C" -> ""
                                    "=" -> evaluateExpression(expression)?.let { formatCalcValue(it) } ?: expression
                                    else -> {
                                        // After a full evaluation typed from scratch, an operator keeps the result.
                                        if (expression.toDoubleOrNull() != null && key in listOf("÷", "×", "-", "+")) {
                                            expression + key
                                        } else {
                                            expression + key
                                        }
                                    }
                                }
                            }
                            .testTag("quick_calc_key_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key,
                            color = when {
                                key == "C" -> scheme.error
                                isOp -> scheme.primary
                                else -> scheme.onSurface
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = {
                    HapticHelper.click(context)
                    expression = expression.dropLast(1)
                },
                modifier = Modifier.weight(1f).testTag("quick_calc_back")
            ) { Text("Backspace") }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(GlassTokens.RadiusTile))
                    .background(scheme.primary.copy(alpha = 0.30f))
                    .clickable {
                        HapticHelper.click(context)
                        evaluateExpression(expression)?.let { expression = formatCalcValue(it) }
                    }
                    .testTag("quick_calc_equals"),
                contentAlignment = Alignment.Center
            ) {
                Text("=", color = scheme.primary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = "Results use the numbers you enter. Nothing is stored.",
            color = scheme.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )
    }
}

// ---- Expense ----

@Composable
private fun ExpenseTool(context: android.content.Context) {
    val scheme = MaterialTheme.colorScheme
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var status by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableStateOf(0) }
    val snapshot = remember(version) { UserPreferencesRepository.getFinanceSnapshot(context) }

    OutlinedTextField(
        value = title,
        onValueChange = { title = it.take(48) },
        label = { Text("Title") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quick_expense_title")
    )
    OutlinedTextField(
        value = amountText,
        onValueChange = { input ->
            val filtered = input.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
            if (filtered.count { it == '.' } <= 1) amountText = filtered.take(12)
        },
        label = { Text("Amount (${snapshot.currencySymbol})") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("quick_expense_amount")
    )
    OutlinedTextField(
        value = category,
        onValueChange = { category = it.take(24) },
        label = { Text("Category") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quick_expense_category")
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
            .background(scheme.primary.copy(alpha = 0.28f))
            .clickable {
                HapticHelper.click(context)
                val amount = amountText.toDoubleOrNull()
                if (amount != null && amount.isFinite() && amount > 0.0) {
                    val saved = UserPreferencesRepository.addExpense(context, title, amount, category)
                    if (saved != null) {
                        status = "Added ${saved.title} (${snapshot.currencySymbol}${formatCalcValue(saved.amount)})"
                        title = ""
                        amountText = ""
                        version++
                    }
                } else {
                    status = "Enter an amount above 0"
                }
            }
            .testTag("quick_expense_save"),
        contentAlignment = Alignment.Center
    ) {
        Text("Add Expense", color = scheme.primary, fontWeight = FontWeight.Bold)
    }
    status?.let {
        Text(it, color = scheme.onBackground.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.testTag("quick_expense_status"))
    }
    Text(
        text = "This month: ${snapshot.currencySymbol}${formatCalcValue(snapshot.spentThisMonth)}",
        color = scheme.onBackground,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    )
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    snapshot.expenses.takeLast(8).reversed().forEach { e ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(e.title, color = scheme.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    "${e.category} · ${fmt.format(Date(e.timestampMs))}",
                    color = scheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
            Text(
                "${snapshot.currencySymbol}${formatCalcValue(e.amount)}",
                color = scheme.onBackground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(6.dp))
            TextButton(onClick = {
                HapticHelper.click(context)
                UserPreferencesRepository.deleteExpense(context, e.id)
                version++
            }) { Text("Delete") }
        }
    }
    if (snapshot.expenses.isEmpty()) {
        Text(
            "No expenses yet. Add one above to update the finance widgets.",
            color = scheme.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )
    }
}

// ---- Scanner guidance ----

@Composable
private fun ScannerTool() {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("QR / Barcode Scanner", color = scheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "GlassVibe does not include a built-in camera scanner. Use the steps below with your phone's camera app or a scanner app you already have.",
            color = scheme.onBackground.copy(alpha = 0.75f),
            fontSize = 13.sp
        )
        listOf(
            "Open your camera app and point it at the QR or barcode.",
            "Tap the link or code preview that appears on screen.",
            "For product barcodes, open a scanner app and aim at the bars.",
            "Only open links from codes you trust."
        ).forEachIndexed { i, line ->
            Text("${i + 1}. $line", color = scheme.onBackground, fontSize = 13.sp)
        }
    }
}

// ---- Budget & savings ----

@Composable
private fun BudgetTool(context: android.content.Context) {
    val scheme = MaterialTheme.colorScheme
    var version by remember { mutableStateOf(0) }
    val snapshot = remember(version) { UserPreferencesRepository.getFinanceSnapshot(context) }
    var budgetText by remember { mutableStateOf(if (snapshot.monthlyBudget > 0.0) formatCalcValue(snapshot.monthlyBudget) else "") }
    var savingsTargetText by remember { mutableStateOf(if (snapshot.savingsTarget > 0.0) formatCalcValue(snapshot.savingsTarget) else "") }
    var savingsCurrentText by remember { mutableStateOf(if (snapshot.savingsCurrent > 0.0) formatCalcValue(snapshot.savingsCurrent) else "") }

    Text("Monthly Budget", color = scheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(
        value = budgetText,
        onValueChange = { budgetText = it.filter { c -> c.isDigit() || c == '.' }.take(12) },
        label = { Text("Budget (${snapshot.currencySymbol})") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("quick_budget_input")
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
            .background(scheme.primary.copy(alpha = 0.28f))
            .clickable {
                HapticHelper.click(context)
                UserPreferencesRepository.setBudget(context, budgetText.toDoubleOrNull() ?: 0.0)
                version++
            }
            .testTag("quick_budget_save"),
        contentAlignment = Alignment.Center
    ) { Text("Save Budget", color = scheme.primary, fontWeight = FontWeight.Bold) }

    Text("Savings Target", color = scheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(
        value = savingsTargetText,
        onValueChange = { savingsTargetText = it.filter { c -> c.isDigit() || c == '.' }.take(12) },
        label = { Text("Target (${snapshot.currencySymbol})") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("quick_savings_target_input")
    )
    OutlinedTextField(
        value = savingsCurrentText,
        onValueChange = { savingsCurrentText = it.filter { c -> c.isDigit() || c == '.' }.take(12) },
        label = { Text("Saved so far (${snapshot.currencySymbol})") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("quick_savings_current_input")
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
            .background(scheme.primary.copy(alpha = 0.28f))
            .clickable {
                HapticHelper.click(context)
                UserPreferencesRepository.setSavingsTarget(context, savingsTargetText.toDoubleOrNull() ?: 0.0)
                UserPreferencesRepository.setSavingsCurrent(context, savingsCurrentText.toDoubleOrNull() ?: 0.0)
                version++
            }
            .testTag("quick_savings_save"),
        contentAlignment = Alignment.Center
    ) { Text("Save Savings", color = scheme.primary, fontWeight = FontWeight.Bold) }

    Text(
        "Spent this month: ${snapshot.currencySymbol}${formatCalcValue(snapshot.spentThisMonth)}" +
            if (snapshot.hasBudget) " · Left: ${snapshot.currencySymbol}${formatCalcValue(snapshot.remainingBudget)}" else "",
        color = scheme.onBackground.copy(alpha = 0.7f),
        fontSize = 12.sp
    )
}

// ---- Birthday / anniversary ----

@Composable
private fun BirthdayTool(context: android.content.Context) {
    val scheme = MaterialTheme.colorScheme
    var version by remember { mutableStateOf(0) }
    val target = remember(version) { UserPreferencesRepository.getBirthdayTarget(context) }
    var title by remember { mutableStateOf(target.title) }
    var dayText by remember { mutableStateOf(if (target.dayOfMonth > 0) target.dayOfMonth.toString() else "") }
    var monthText by remember { mutableStateOf(if (target.month > 0) target.month.toString() else "") }
    var status by remember { mutableStateOf<String?>(null) }

    OutlinedTextField(
        value = title,
        onValueChange = { title = it.take(32) },
        label = { Text("Name or event") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quick_birthday_title")
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = monthText,
            onValueChange = { monthText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Month (1-12)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("quick_birthday_month")
        )
        OutlinedTextField(
            value = dayText,
            onValueChange = { dayText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Day (1-31)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("quick_birthday_day")
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
            .background(scheme.primary.copy(alpha = 0.28f))
            .clickable {
                HapticHelper.click(context)
                val day = dayText.toIntOrNull() ?: 0
                val month = monthText.toIntOrNull() ?: 0
                val candidate = com.aagstudios.glassvibe.model.BirthdayTarget(title, day, month)
                if (title.isNotBlank() && candidate.nextOccurrence() != null) {
                    UserPreferencesRepository.setBirthdayTarget(context, title, day, month)
                    status = "Saved: ${candidate.nextOccurrence()?.let { "${candidate.daysRemaining()} days" } ?: ""}"
                    version++
                } else {
                    status = "Enter a name and a valid month and day"
                }
            }
            .testTag("quick_birthday_save"),
        contentAlignment = Alignment.Center
    ) { Text("Save Countdown", color = scheme.primary, fontWeight = FontWeight.Bold) }
    if (target.isSet) {
        TextButton(
            onClick = {
                HapticHelper.click(context)
                UserPreferencesRepository.clearBirthdayTarget(context)
                title = ""
                dayText = ""
                monthText = ""
                status = "Countdown cleared"
                version++
            },
            modifier = Modifier.testTag("quick_birthday_clear")
        ) { Text("Clear countdown") }
    }
    status?.let {
        Text(it, color = scheme.onBackground.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.testTag("quick_birthday_status"))
    }
    Text(
        "The countdown widget counts real days to the next occurrence of this date.",
        color = scheme.onBackground.copy(alpha = 0.6f),
        fontSize = 12.sp
    )
}
