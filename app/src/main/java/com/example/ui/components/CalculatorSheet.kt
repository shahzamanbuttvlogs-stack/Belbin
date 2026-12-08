package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.util.MathEvaluator

private data class CalcPreset(val label: String, val expression: String, val aiPrompt: String)

private val CALC_PRESETS = listOf(
    CalcPreset(
        label = "Fiverr 20% Fee ($50)",
        expression = "50 * 0.80 * 278",
        aiPrompt = "Fiverr par $50 order mein 20% fee kat kar PKR mein net kamai aur profit calculate karein."
    ),
    CalcPreset(
        label = "Profit Margin",
        expression = "(2500 - 1650) / 2500 * 100",
        aiPrompt = "Cost 1,650 PKR aur selling price 2,500 PKR par exact profit margin % aur break-even hisab karein."
    ),
    CalcPreset(
        label = "Exam % (892/1100)",
        expression = "(892 / 1100) * 100",
        aiPrompt = "1100 mein se 892 marks ki exact percentage aur grade estimate calculate karein."
    ),
    CalcPreset(
        label = "30-Day Saving",
        expression = "500 * 30",
        aiPrompt = "Rozana 500 PKR save karne se 1 mahine aur 1 saal mein compound saving kitni hogi?"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorSheet(
    onAskMunshiAi: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expression by rememberSaveable { mutableStateOf("5000 * 0.25") }

    val evalResult = remember(expression) { MathEvaluator.evaluate(expression) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Math & Business Calc",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Instant verified calculation + Munshi Python Code Exec",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = expression,
                onValueChange = { expression = it },
                label = { Text("Expression (+ - * / % ^ sqrt())") },
                placeholder = { Text("e.g. (2500 - 1650) / 2500 * 100") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calculator_expression_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Verified Answer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = evalResult.fold(
                            onSuccess = { MathEvaluator.formatResult(it) },
                            onFailure = { it.message ?: "Invalid math" }
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (evalResult.isSuccess) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Quick Business & Study Formulas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(CALC_PRESETS) { preset ->
                    SuggestionChip(
                        onClick = { expression = preset.expression },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { expression = "" },
                    modifier = Modifier.weight(0.4f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Clear")
                }
                Button(
                    onClick = {
                        val answerNote = evalResult.getOrNull()?.let { " (Result = ${MathEvaluator.formatResult(it)})" } ?: ""
                        onDismiss()
                        onAskMunshiAi(
                            "Python code execute karke is hisab ko explain aur verify karein: $expression$answerNote"
                        )
                    },
                    enabled = expression.isNotBlank(),
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("calculator_ask_munshi_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Munshi AI")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
