package com.example.util

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin recursive-descent math evaluator for instant verified calculations
 * (supports +, -, *, /, %, ^, parentheses, sqrt(...), and comma-formatted numbers).
 */
object MathEvaluator {

    fun evaluate(expression: String): Result<Double> {
        val cleaned = expression
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Koi hisab likhein (e.g. 5000 * 0.25)"))
        }
        return try {
            val parser = Parser(cleaned)
            val value = parser.parseExpression()
            parser.skipWhitespace()
            if (parser.hasMore()) {
                Result.failure(IllegalArgumentException("Unexpected '${parser.peek()}' at position ${parser.pos + 1}"))
            } else if (value.isNaN() || value.isInfinite()) {
                Result.failure(IllegalArgumentException("Calculation invalid (division by zero ya overflow)"))
            } else {
                Result.success(value)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatResult(value: Double): String {
        val roundedLong = value.toLong()
        return if (value == roundedLong.toDouble() && kotlin.math.abs(value) < 1e15) {
            String.format("%,d", roundedLong)
        } else {
            val trimmed = String.format("%.6f", value).trimEnd('0').trimEnd('.')
            trimmed
        }
    }

    private class Parser(private val input: String) {
        var pos = 0

        fun hasMore(): Boolean = pos < input.length
        fun peek(): Char = input[pos]

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun consume(ch: Char): Boolean {
            skipWhitespace()
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    consume('+') -> x + parseTerm()
                    consume('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    consume('*') -> x * parsePower()
                    consume('/') -> {
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Zero se divide nahi ho sakta")
                        x / d
                    }
                    consume('%') -> {
                        // Treat trailing '%' on standalone factor or modulo carefully:
                        // If next token is a number/factor, modulo; otherwise handled in parseFactor
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Zero se divide nahi ho sakta")
                        x % d
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseFactor()
            return if (consume('^')) {
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseFactor(): Double {
            if (consume('+')) return parseFactor()
            if (consume('-')) return -parseFactor()

            skipWhitespace()
            val startPos = pos
            var value: Double = when {
                consume('(') -> {
                    val inner = parseExpression()
                    if (!consume(')')) throw IllegalArgumentException("Closing ')' missing")
                    inner
                }
                pos < input.length && (input[pos].isDigit() || input[pos] == '.') -> {
                    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                    input.substring(startPos, pos).toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number")
                }
                pos < input.length && input[pos].isLetter() -> {
                    while (pos < input.length && input[pos].isLetter()) pos++
                    val func = input.substring(startPos, pos).lowercase()
                    val arg = parseFactor()
                    when (func) {
                        "sqrt" -> {
                            if (arg < 0.0) throw IllegalArgumentException("Negative sqrt invalid")
                            sqrt(arg)
                        }
                        else -> throw IllegalArgumentException("Unknown function '$func'")
                    }
                }
                else -> throw IllegalArgumentException("Invalid expression near position ${pos + 1}")
            }

            // Support percentage suffix like "20%" -> 0.20 if not followed by digit/'('
            skipWhitespace()
            if (pos < input.length && input[pos] == '%') {
                val nextIndex = pos + 1
                val after = if (nextIndex < input.length) input[nextIndex] else ' '
                if (!after.isDigit() && after != '(' && after != '.') {
                    pos++
                    value /= 100.0
                }
            }
            return value
        }
    }
}
