package com.mdfoysalkabir.openjarvis.skills

import com.mdfoysalkabir.openjarvis.data.Trade

sealed class TradeCommand {
    data class LogTrade(val trade: Trade) : TradeCommand()
    data class CloseTrade(val index: Int, val exit: Double) : TradeCommand()
    object ShowJournal : TradeCommand()
}

/**
 * Trade journal commands, e.g.
 *  - "trade log koro BTCUSD long entry 48415 sl 47300 tp 48800 lot 0.01 risk 100"
 *  - "trade close koro 1 exit 48800"
 *  - "journal dekhao" / "trade journal"
 *
 * "risk" is the dollar amount risked on the trade; when given, P/L in
 * dollars is calculated from the R multiple on close.
 */
object TradeParser {

    fun parse(raw: String): TradeCommand? {
        val lower = raw.lowercase()

        if (lower.contains("journal dekhao") || lower.trim() == "trade journal" ||
            lower.contains("journal show")
        ) {
            return TradeCommand.ShowJournal
        }

        Regex("""trade\s*close\s*(koro)?\s*(\d+)\s*exit\s*([\d.]+)""")
            .find(lower)?.let {
                return TradeCommand.CloseTrade(
                    index = it.groupValues[2].toInt(),
                    exit = it.groupValues[3].toDouble()
                )
            }

        if (!lower.contains("trade log")) return null

        val pair = Regex("""\b([A-Z]{3,10}(?:USD|USDT|JPY|GBP|EUR)?)\b""")
            .find(raw)?.groupValues?.get(1) ?: "UNKNOWN"
        val direction = when {
            lower.contains("long") || lower.contains("buy") -> "LONG"
            lower.contains("short") || lower.contains("sell") -> "SHORT"
            else -> "LONG"
        }

        fun numberAfter(vararg labels: String): Double? {
            for (label in labels) {
                Regex("""$label\s*[:=]?\s*([\d.]+)""").find(lower)?.let {
                    return it.groupValues[1].toDoubleOrNull()
                }
            }
            return null
        }

        val entry = numberAfter("entry") ?: return null
        val stopLoss = numberAfter("sl", "stop loss", "stoploss") ?: 0.0
        val takeProfit = numberAfter("tp", "take profit", "takeprofit") ?: 0.0
        val lot = numberAfter("lot") ?: 0.0
        val risk = numberAfter("risk") ?: 0.0

        return TradeCommand.LogTrade(
            Trade(
                id = 0,
                pair = pair,
                direction = direction,
                entry = entry,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                lot = lot,
                riskDollars = risk,
                exit = null,
                resultR = null,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}
