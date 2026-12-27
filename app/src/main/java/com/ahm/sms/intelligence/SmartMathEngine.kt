package com.ahm.sms.intelligence

import kotlin.math.pow
import kotlin.math.round

/** Local arithmetic parser. It never evaluates arbitrary code. */
object SmartMathEngine {
    fun solveFromText(text: String): MathSuggestion? {
        val normalized = text.replace('×', '*').replace('÷', '/').replace('−', '-').replace('＝', '=')
        val match = Regex("(?<![\\w.])([0-9+*/^().\\s-]+)=\\s*\\??$|(?<![\\w.])([0-9+*/^().\\s-]+)\\s*\\?$").find(normalized) ?: return null
        val expression = (match.groups[1]?.value ?: match.groups[2]?.value ?: return null).trim()
        if (expression.isEmpty() || expression.length > 120) return null
        return try {
            val value = Parser(expression).parse()
            if (!value.isFinite()) null else MathSuggestion(expression, value, if (kotlin.math.abs(value - round(value)) < 1e-10) round(value).toLong().toString() else value.toString())
        } catch (_: IllegalArgumentException) { null }
    }

    private class Parser(private val input: String) {
        private var position = 0
        fun parse(): Double {
            val value = expression(); spaces()
            require(position == input.length && value.isFinite() && kotlin.math.abs(value) < 1e15)
            return value
        }
        private fun expression(): Double {
            var v = term()
            while (true) { spaces(); v = when { take('+') -> v + term(); take('-') -> v - term(); else -> return v } }
        }
        private fun term(): Double {
            var v = power()
            while (true) { spaces(); v = when { take('*') -> v * power(); take('/') -> { val d = power(); require(kotlin.math.abs(d) > 1e-12); v / d }; else -> return v } }
        }
        private fun power(): Double { val b = unary(); spaces(); return if (take('^')) b.pow(power()) else b }
        private fun unary(): Double {
            spaces()
            return when { take('+') -> unary(); take('-') -> -unary(); take('(') -> expression().also { spaces(); require(take(')')) }; else -> number() }
        }
        private fun number(): Double {
            spaces(); val start = position; var dot = false
            while (position < input.length) { val c = input[position]; if (c.isDigit()) position++ else if (c == '.' && !dot) { dot = true; position++ } else break }
            require(position > start && input.substring(start, position) != ".")
            return input.substring(start, position).toDouble()
        }
        private fun spaces() { while (position < input.length && input[position].isWhitespace()) position++ }
        private fun take(c: Char): Boolean { if (position < input.length && input[position] == c) { position++; return true }; return false }
    }
}

data class MathSuggestion(val expression: String, val value: Double, val display: String)
