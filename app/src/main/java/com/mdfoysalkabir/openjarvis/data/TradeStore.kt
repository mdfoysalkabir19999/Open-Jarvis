package com.mdfoysalkabir.openjarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

data class Trade(
    val id: Long,
    val pair: String,
    val direction: String,
    val entry: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val lot: Double,
    val riskDollars: Double,
    val exit: Double?,
    val resultR: Double?,
    val createdAtMillis: Long
) {
    val profitLoss: Double?
        get() = if (resultR != null && riskDollars > 0) resultR * riskDollars else null
}

/** Saves the trade journal on the device. Nothing leaves the phone. */
class TradeStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("open_jarvis_trades", Context.MODE_PRIVATE)

    fun load(): List<Trade> {
        val raw = prefs.getString(KEY_TRADES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        Trade(
                            id = item.optLong("id"),
                            pair = item.optString("pair"),
                            direction = item.optString("direction"),
                            entry = item.optDouble("entry"),
                            stopLoss = item.optDouble("stopLoss"),
                            takeProfit = item.optDouble("takeProfit"),
                            lot = item.optDouble("lot"),
                            riskDollars = item.optDouble("riskDollars"),
                            exit = if (item.has("exit") && !item.isNull("exit")) {
                                item.optDouble("exit")
                            } else null,
                            resultR = if (item.has("resultR") && !item.isNull("resultR")) {
                                item.optDouble("resultR")
                            } else null,
                            createdAtMillis = item.optLong("createdAtMillis")
                        )
                    )
                }
            }.sortedBy { it.createdAtMillis }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(trade: Trade): Trade {
        val saved = trade.copy(id = System.currentTimeMillis())
        save(load() + saved)
        return saved
    }

    /** Closes a trade and calculates the result in R multiples. */
    fun close(id: Long, exit: Double): Trade? {
        var closed: Trade? = null
        val updated = load().map { trade ->
            if (trade.id == id) {
                val riskDistance = abs(trade.entry - trade.stopLoss)
                val move = if (trade.direction == "SHORT") {
                    trade.entry - exit
                } else {
                    exit - trade.entry
                }
                val r = if (riskDistance > 0) move / riskDistance else 0.0
                trade.copy(exit = exit, resultR = r).also { closed = it }
            } else {
                trade
            }
        }
        save(updated)
        return closed
    }

    fun remove(id: Long) {
        save(load().filterNot { it.id == id })
    }

    private fun save(trades: List<Trade>) {
        val array = JSONArray()
        trades.forEach { trade ->
            array.put(
                JSONObject()
                    .put("id", trade.id)
                    .put("pair", trade.pair)
                    .put("direction", trade.direction)
                    .put("entry", trade.entry)
                    .put("stopLoss", trade.stopLoss)
                    .put("takeProfit", trade.takeProfit)
                    .put("lot", trade.lot)
                    .put("riskDollars", trade.riskDollars)
                    .put("exit", trade.exit ?: JSONObject.NULL)
                    .put("resultR", trade.resultR ?: JSONObject.NULL)
                    .put("createdAtMillis", trade.createdAtMillis)
            )
        }
        prefs.edit().putString(KEY_TRADES, array.toString()).apply()
    }

    companion object {
        private const val KEY_TRADES = "trades"
    }
}
