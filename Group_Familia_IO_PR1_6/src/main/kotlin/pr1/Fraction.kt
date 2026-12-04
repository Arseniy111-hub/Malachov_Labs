package pr1

import kotlin.math.abs

class Fraction(numerator: Long, denominator: Long = 1) : Comparable<Fraction> {
    val num: Long
    val den: Long

    init {
        require(denominator != 0L) { "деление на ноль" }
        val divisor = gcd(abs(numerator), abs(denominator))
        val sign = if (denominator < 0) -1 else 1
        num = sign * numerator / divisor
        den = sign * denominator / divisor
    }

    val isPositive get() = num > 0
    val isNegative get() = num < 0
    val isZero get() = num == 0L

    operator fun plus(other: Fraction) = Fraction(num * other.den + other.num * den, den * other.den)
    operator fun minus(other: Fraction) = Fraction(num * other.den - other.num * den, den * other.den)
    operator fun times(other: Fraction) = Fraction(num * other.num, den * other.den)
    operator fun div(other: Fraction) = Fraction(num * other.den, den * other.num)
    operator fun unaryMinus() = Fraction(-num, den)

    fun toDouble() = num.toDouble() / den

    fun pretty() = if (den == 1L) toString() else "$this (%.4f)".format(toDouble())

    override fun compareTo(other: Fraction) = (num * other.den).compareTo(other.num * den)
    override fun equals(other: Any?) = other is Fraction && num == other.num && den == other.den
    override fun hashCode() = 31 * num.hashCode() + den.hashCode()
    override fun toString() = if (den == 1L) "$num" else "$num/$den"

    companion object {
        val ZERO = Fraction(0)
        val ONE = Fraction(1)

        private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) maxOf(a, 1L) else gcd(b, a % b)
    }
}

fun Int.toFraction() = Fraction(toLong())

fun List<Fraction>.dot(other: List<Fraction>) = zip(other).fold(Fraction.ZERO) { acc, (a, b) -> acc + a * b }
