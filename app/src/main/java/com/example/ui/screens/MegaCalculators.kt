package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.pow

@Composable
fun ProCalculatorsSection(
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Finance Pro", "India & Home", "Math & Sci", "Dev & Crypto")

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan
                    ),
                    modifier = Modifier.testTag("procalc_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> item { FinanceProTab(onShare) }
                1 -> item { IndiaHomeTab(onShare) }
                2 -> item { MathScienceTab(onShare) }
                else -> item { DevCryptoTab(onShare) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
internal fun ProCalcCard(
    title: String,
    resultText: String,
    onShare: (String) -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                IconButton(
                    onClick = { onShare("$title\n$resultText") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share $title", tint = ArcCyan)
                }
            }
            content()
            if (resultText.isNotBlank()) {
                Text(
                    resultText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = EmeraldReady
                )
            }
        }
    }
}

@Composable
internal fun NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

internal fun fmtInr(v: Double): String = "₹" + String.format(Locale.US, "%,.0f", v)

@Composable
private fun FinanceProTab(onShare: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. SIP & Compound Interest
        var sipMonthly by remember { mutableStateOf("5000") }
        var sipRate by remember { mutableStateOf("12") }
        var sipYears by remember { mutableStateOf("10") }
        val p = sipMonthly.toDoubleOrNull() ?: 0.0
        val r = (sipRate.toDoubleOrNull() ?: 0.0) / 100.0 / 12.0
        val n = ((sipYears.toDoubleOrNull() ?: 0.0) * 12).toInt().coerceAtLeast(1)
        val sipFv = if (r > 0) p * (((1 + r).pow(n) - 1) / r) * (1 + r) else p * n
        val sipInv = p * n
        ProCalcCard(
            "SIP & Wealth Estimator",
            "Invested: ${fmtInr(sipInv)}  •  Value: ${fmtInr(sipFv)}  •  Gain: ${fmtInr(sipFv - sipInv)}",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("₹/mo", sipMonthly, { sipMonthly = it }, Modifier.weight(1f))
                NumField("Rate %", sipRate, { sipRate = it }, Modifier.weight(1f))
                NumField("Years", sipYears, { sipYears = it }, Modifier.weight(1f))
            }
        }

        // 2. FD / RD Maturity
        var fdAmt by remember { mutableStateOf("100000") }
        var fdRate by remember { mutableStateOf("7.1") }
        var fdYrs by remember { mutableStateOf("5") }
        val fdPrincipal = fdAmt.toDoubleOrNull() ?: 0.0
        val fdR = (fdRate.toDoubleOrNull() ?: 0.0) / 100.0
        val fdT = fdYrs.toDoubleOrNull() ?: 0.0
        val fdMat = fdPrincipal * (1 + fdR / 4.0).pow(4.0 * fdT)
        ProCalcCard(
            "FD Maturity (Quarterly Comp.)",
            "Maturity: ${fmtInr(fdMat)}  •  Interest: ${fmtInr(fdMat - fdPrincipal)}",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Deposit ₹", fdAmt, { fdAmt = it }, Modifier.weight(1f))
                NumField("Rate %", fdRate, { fdRate = it }, Modifier.weight(1f))
                NumField("Years", fdYrs, { fdYrs = it }, Modifier.weight(1f))
            }
        }

        // 3. FIRE Target
        var monthlyExp by remember { mutableStateOf("50000") }
        var swr by remember { mutableStateOf("4") }
        val expYr = (monthlyExp.toDoubleOrNull() ?: 0.0) * 12.0
        val fireTarget = expYr / ((swr.toDoubleOrNull() ?: 4.0).coerceAtLeast(0.5) / 100.0)
        ProCalcCard(
            "FIRE Retirement Target",
            "Annual Need: ${fmtInr(expYr)}  •  Corpus: ${fmtInr(fireTarget)} (${String.format(Locale.US, "%.2f", fireTarget / 1e7)} Cr)",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Expense/mo ₹", monthlyExp, { monthlyExp = it }, Modifier.weight(1f))
                NumField("SWR %", swr, { swr = it }, Modifier.weight(1f))
            }
        }

        // 4. 50/30/20 Budget Splitter
        var income by remember { mutableStateOf("80000") }
        val inc = income.toDoubleOrNull() ?: 0.0
        ProCalcCard(
            "50/30/20 Budget Splitter",
            "Needs: ${fmtInr(inc * 0.5)}  •  Wants: ${fmtInr(inc * 0.3)}  •  Save: ${fmtInr(inc * 0.2)}",
            onShare
        ) {
            NumField("Monthly Take-Home ₹", income, { income = it }, Modifier.fillMaxWidth())
        }

        // 5. India Income Tax Slab Estimator (New vs Old)
        var annualInc by remember { mutableStateOf("1200000") }
        var oldDed by remember { mutableStateOf("200000") }
        val gross = annualInc.toDoubleOrNull() ?: 0.0
        val newTaxable = (gross - 75000.0).coerceAtLeast(0.0)
        var newTax = 0.0
        if (newTaxable > 1200000.0) {
            newTax += ((newTaxable - 400000.0).coerceIn(0.0, 400000.0)) * 0.05
            newTax += ((newTaxable - 800000.0).coerceIn(0.0, 400000.0)) * 0.10
            newTax += ((newTaxable - 1200000.0).coerceIn(0.0, 400000.0)) * 0.15
            newTax += ((newTaxable - 1600000.0).coerceIn(0.0, 400000.0)) * 0.20
            newTax += ((newTaxable - 2000000.0).coerceIn(0.0, 400000.0)) * 0.25
            newTax += (newTaxable - 2400000.0).coerceAtLeast(0.0) * 0.30
        }
        newTax *= 1.04 // 4% cess
        val oldTaxable = (gross - 50000.0 - (oldDed.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
        var oldTax = 0.0
        if (oldTaxable > 500000.0) {
            oldTax += ((oldTaxable - 250000.0).coerceIn(0.0, 250000.0)) * 0.05
            oldTax += ((oldTaxable - 500000.0).coerceIn(0.0, 500000.0)) * 0.20
            oldTax += (oldTaxable - 1000000.0).coerceAtLeast(0.0) * 0.30
        }
        oldTax *= 1.04
        val winner = if (newTax <= oldTax) "New Regime saves ${fmtInr(oldTax - newTax)}" else "Old Regime saves ${fmtInr(newTax - oldTax)}"
        ProCalcCard(
            "India Income Tax Est. (incl. 4% cess)",
            "New: ${fmtInr(newTax)}  •  Old: ${fmtInr(oldTax)}\n$winner",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Annual Income ₹", annualInc, { annualInc = it }, Modifier.weight(1f))
                NumField("80C/HRA Ded. ₹", oldDed, { oldDed = it }, Modifier.weight(1f))
            }
        }

        // 6. Profit Margin & Markup
        var cost by remember { mutableStateOf("500") }
        var sell by remember { mutableStateOf("750") }
        val cVal = cost.toDoubleOrNull() ?: 0.0
        val sVal = sell.toDoubleOrNull() ?: 0.0
        val profit = sVal - cVal
        val margin = if (sVal > 0) profit / sVal * 100.0 else 0.0
        val markup = if (cVal > 0) profit / cVal * 100.0 else 0.0
        ProCalcCard(
            "Profit Margin & Markup",
            "Profit: ${fmtInr(profit)}  •  Margin: ${String.format(Locale.US, "%.1f%%", margin)}  •  Markup: ${String.format(Locale.US, "%.1f%%", markup)}",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Cost ₹", cost, { cost = it }, Modifier.weight(1f))
                NumField("Sell ₹", sell, { sell = it }, Modifier.weight(1f))
            }
        }

        // 7. CAGR
        var startV by remember { mutableStateOf("100000") }
        var endV by remember { mutableStateOf("250000") }
        var cagrY by remember { mutableStateOf("5") }
        val sv = (startV.toDoubleOrNull() ?: 0.0).coerceAtLeast(1.0)
        val ev = (endV.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val cy = (cagrY.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
        val cagr = ((ev / sv).pow(1.0 / cy) - 1.0) * 100.0
        ProCalcCard(
            "CAGR Annualized Return",
            "CAGR: ${String.format(Locale.US, "%.2f%%", cagr)} / yr",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Start ₹", startV, { startV = it }, Modifier.weight(1f))
                NumField("End ₹", endV, { endV = it }, Modifier.weight(1f))
                NumField("Years", cagrY, { cagrY = it }, Modifier.weight(1f))
            }
        }

        // 8. Gold Carat Purity
        var rate24 by remember { mutableStateOf("7800") }
        var grams by remember { mutableStateOf("10") }
        var carat by remember { mutableStateOf("22") }
        val r24 = rate24.toDoubleOrNull() ?: 0.0
        val g = grams.toDoubleOrNull() ?: 0.0
        val k = (carat.toDoubleOrNull() ?: 22.0).coerceIn(1.0, 24.0)
        val pureRate = r24 * (k / 24.0)
        ProCalcCard(
            "Gold Carat Purity Calc",
            "${k.toInt()}K Rate: ${fmtInr(pureRate)}/g  •  Value (${g}g): ${fmtInr(pureRate * g)}",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("24K ₹/g", rate24, { rate24 = it }, Modifier.weight(1f))
                NumField("Grams", grams, { grams = it }, Modifier.weight(1f))
                NumField("Carat", carat, { carat = it }, Modifier.weight(1f))
            }
        }

        // 9. Cash Note Denomination Counter
        val denoms = listOf(500, 200, 100, 50, 20, 10, 5, 2, 1)
        val counts = remember { mutableStateMapOf<Int, String>() }
        val totalNotes = denoms.sumOf { d -> (counts[d]?.toIntOrNull() ?: 0) }
        val totalCash = denoms.sumOf { d -> d * (counts[d]?.toIntOrNull() ?: 0) }
        ProCalcCard(
            "Cash Note Denomination Counter",
            "Notes/Coins: $totalNotes  •  Total: ${fmtInr(totalCash.toDouble())}",
            onShare
        ) {
            denoms.chunked(3).forEach { chunk ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunk.forEach { d ->
                        NumField("₹$d", counts[d].orEmpty(), { counts[d] = it }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun IndiaHomeTab(onShare: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Land Unit Converter
        var sqFt by remember { mutableStateOf("1000") }
        val sf = sqFt.toDoubleOrNull() ?: 0.0
        ProCalcCard(
            "Land Unit Converter",
            "Sq.M: ${String.format(Locale.US, "%.2f", sf * 0.092903)} • Gaj: ${String.format(Locale.US, "%.2f", sf / 9.0)}\n" +
                "Bigha(std): ${String.format(Locale.US, "%.4f", sf / 27225.0)} • Acre: ${String.format(Locale.US, "%.4f", sf / 43560.0)} • Hectare: ${String.format(Locale.US, "%.5f", sf / 107639.0)}",
            onShare
        ) {
            NumField("Area in Sq.Ft", sqFt, { sqFt = it }, Modifier.fillMaxWidth())
        }

        // 2. Lakh/Crore <-> Million/Billion
        var lakhIn by remember { mutableStateOf("100") }
        val lk = lakhIn.toDoubleOrNull() ?: 0.0
        val raw = lk * 100000.0
        ProCalcCard(
            "Lakh/Crore ↔ Million/Billion",
            "${String.format(Locale.US, "%.2f", raw / 1e7)} Cr  =  ${String.format(Locale.US, "%.2f", raw / 1e6)} Million  =  ${String.format(Locale.US, "%.4f", raw / 1e9)} Billion",
            onShare
        ) {
            NumField("Amount in Lakhs", lakhIn, { lakhIn = it }, Modifier.fillMaxWidth())
        }

        // 3. Electricity Slab Bill
        var units by remember { mutableStateOf("280") }
        val u = (units.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val eBill = (u.coerceAtMost(100.0) * 3.5) +
            ((u - 100.0).coerceIn(0.0, 200.0) * 5.5) +
            ((u - 300.0).coerceIn(0.0, 200.0) * 7.5) +
            ((u - 500.0).coerceAtLeast(0.0) * 9.0)
        ProCalcCard(
            "Electricity Slab Estimator",
            "Approx Bill (₹3.5/5.5/7.5/9 slabs): ${fmtInr(eBill)}",
            onShare
        ) {
            NumField("Monthly Units (kWh)", units, { units = it }, Modifier.fillMaxWidth())
        }

        // 4. Milk / Newspaper Monthly Bill
        var liters by remember { mutableStateOf("1.5") }
        var milkRate by remember { mutableStateOf("66") }
        var days by remember { mutableStateOf("30") }
        val mTotal = (liters.toDoubleOrNull() ?: 0.0) * (milkRate.toDoubleOrNull() ?: 0.0) * (days.toDoubleOrNull() ?: 0.0)
        ProCalcCard(
            "Milk / Newspaper Monthly Bill",
            "Total: ${fmtInr(mTotal)}",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Qty/day", liters, { liters = it }, Modifier.weight(1f))
                NumField("Rate ₹", milkRate, { milkRate = it }, Modifier.weight(1f))
                NumField("Days", days, { days = it }, Modifier.weight(1f))
            }
        }

        // 5. Cooking Units
        var cups by remember { mutableStateOf("1") }
        val c = cups.toDoubleOrNull() ?: 0.0
        ProCalcCard(
            "Cooking Volume Converter",
            "${c} cup = ${String.format(Locale.US, "%.0f", c * 240)} ml • ${String.format(Locale.US, "%.1f", c * 16)} tbsp • ${String.format(Locale.US, "%.0f", c * 48)} tsp • ${String.format(Locale.US, "%.1f", c * 8.1)} fl oz",
            onShare
        ) {
            NumField("Cups", cups, { cups = it }, Modifier.fillMaxWidth())
        }

        // 6. Paint & Tile Count
        var areaSqFt by remember { mutableStateOf("400") }
        var tileSqFt by remember { mutableStateOf("4") }
        val a = areaSqFt.toDoubleOrNull() ?: 0.0
        val t = (tileSqFt.toDoubleOrNull() ?: 4.0).coerceAtLeast(0.1)
        val paintL = a / 100.0 * 2.0 // 2 coats ~100 sq.ft/L per coat
        val tiles = ceil(a / t * 1.10).toInt() // +10% wastage
        ProCalcCard(
            "Paint & Tile Estimator",
            "Paint (2 coats): ${String.format(Locale.US, "%.1f", paintL)} L • Tiles (+10%): $tiles pcs",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Area Sq.Ft", areaSqFt, { areaSqFt = it }, Modifier.weight(1f))
                NumField("1 Tile Sq.Ft", tileSqFt, { tileSqFt = it }, Modifier.weight(1f))
            }
        }

        // 7. AC Tonnage & Solar Est.
        var roomSqFt by remember { mutableStateOf("180") }
        var dailyKwh by remember { mutableStateOf("12") }
        val rSq = roomSqFt.toDoubleOrNull() ?: 0.0
        val tons = when {
            rSq <= 120 -> "1.0 Ton"
            rSq <= 180 -> "1.5 Ton"
            rSq <= 260 -> "2.0 Ton"
            else -> "2.5 Ton+"
        }
        val solarKw = (dailyKwh.toDoubleOrNull() ?: 0.0) / 4.0
        ProCalcCard(
            "AC Tonnage & Solar Estimator",
            "Recommended AC: $tons  •  Rooftop Solar: ~${String.format(Locale.US, "%.1f", solarKw)} kW",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Room Sq.Ft", roomSqFt, { roomSqFt = it }, Modifier.weight(1f))
                NumField("Use kWh/day", dailyKwh, { dailyKwh = it }, Modifier.weight(1f))
            }
        }

        // 8. Water Tank / Concrete Volume
        var lenFt by remember { mutableStateOf("6") }
        var widFt by remember { mutableStateOf("4") }
        var depFt by remember { mutableStateOf("4") }
        val cuFt = (lenFt.toDoubleOrNull() ?: 0.0) * (widFt.toDoubleOrNull() ?: 0.0) * (depFt.toDoubleOrNull() ?: 0.0)
        val lts = cuFt * 28.3168
        val cuM = cuFt * 0.0283168
        ProCalcCard(
            "Tank / Concrete Volume",
            "${String.format(Locale.US, "%.1f", cuFt)} ft³ • ${String.format(Locale.US, "%.2f", cuM)} m³ • ${String.format(Locale.US, "%.0f", lts)} Liters",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("L (ft)", lenFt, { lenFt = it }, Modifier.weight(1f))
                NumField("W (ft)", widFt, { widFt = it }, Modifier.weight(1f))
                NumField("H (ft)", depFt, { depFt = it }, Modifier.weight(1f))
            }
        }
        Text(
            "Offline engineering estimates — confirm exact tax/tariff rates with official notices.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
