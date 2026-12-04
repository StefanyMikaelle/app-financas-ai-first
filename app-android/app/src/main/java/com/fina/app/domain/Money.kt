package com.fina.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Valor em reais guardado em centavos: soma e divisão nunca perdem nem inventam centavos. */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {
    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isPositive get() = cents > 0

    fun toBigDecimal(): BigDecimal = BigDecimal.valueOf(cents, 2)

    /** Divide em [parts] parcelas que somam exatamente o total; os centavos que sobram vão para as primeiras. */
    fun splitInto(parts: Int): List<Money> {
        require(parts > 0) { "O número de parcelas deve ser positivo." }
        val base = cents / parts
        val remainder = cents % parts
        return List(parts) { i -> Money(base + if (i < remainder) 1 else 0) }
    }

    /** Divide e arredonda para cima, para um plano de economia nunca ficar abaixo do necessário. */
    fun divideRoundingUp(divisor: Long): Money {
        require(divisor > 0) { "O divisor deve ser positivo." }
        return Money(Math.floorDiv(cents + divisor - 1, divisor))
    }

    companion object {
        val ZERO = Money(0)
        fun of(value: BigDecimal) = Money(value.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact())
        fun of(value: String) = of(BigDecimal(value))
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.ZERO, Money::plus)
