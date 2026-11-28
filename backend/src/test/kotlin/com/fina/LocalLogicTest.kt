package com.fina

import com.fina.ai.LocalAi
import com.fina.ai.Privacy
import com.fina.auth.AppUser
import com.fina.common.parseAmount
import com.fina.finance.Categories
import com.fina.finance.TransactionDraft
import com.fina.finance.TransactionService
import com.fina.finance.TransactionType
import com.fina.goals.GoalLogic
import com.fina.shopping.ShoppingMatch
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalLogicTest {
    private val today = LocalDate.of(2026, 11, 27)

    @Test
    fun parsesBrazilianAmounts() {
        assertEquals(1500.0, parseAmount("1.500"))
        assertEquals(1500.9, parseAmount("1.500,90"))
        assertEquals(45.9, parseAmount("45.90"))
        assertEquals(0.5, parseAmount("0.500"))
    }

    @Test
    fun parsesSpokenTransactions() {
        val uber = LocalAi.parseSpokenTransaction("gastei 32 reais de uber ontem", today)
        assertEquals(BigDecimal("32.00"), uber.amount)
        assertEquals(today.minusDays(1), uber.date)
        assertEquals("transporte", uber.categoryId)
        assertEquals("Uber", uber.description)

        val salary = LocalAi.parseSpokenTransaction("recebi três mil de salário", today)
        assertEquals(TransactionType.ENTRADA, salary.type)
        assertEquals(BigDecimal("3000.00"), salary.amount)

        val tv = LocalAi.parseSpokenTransaction("comprei TV 4K em 10x de 180 reais", today)
        assertEquals(BigDecimal("1800.00"), tv.amount)
        assertEquals(10, tv.installments)
        assertEquals("Tv 4k", tv.description)
        assertEquals("compras", tv.categoryId)

        val day = LocalAi.parseSpokenTransaction("dia 15 gastei 45 no mercado", today)
        assertEquals(LocalDate.of(2026, 11, 15), day.date)
        assertEquals(BigDecimal("45.00"), day.amount)

        assertEquals(LocalDate.of(2026, 10, 30), LocalAi.parseSpokenTransaction("dia 30 gastei 10", LocalDate.of(2026, 11, 2)).date)
    }

    @Test
    fun parsesShoppingLists() {
        val items = LocalAi.parseShoppingList("lista: arroz, 2 litros de leite, 1,5 kg de carne e 12 ovos").items
        assertEquals(listOf("Arroz", "Leite", "Carne", "Ovos"), items.map { it.name })
        assertEquals(listOf(1.0, 2.0, 1.5, 12.0), items.map { it.quantity })
        assertEquals(listOf(null, "L", "kg", null), items.map { it.unit })
    }

    @Test
    fun masksLongNumbers() {
        val h = Privacy.HIDDEN_NUMBER
        assertEquals("cartão $h cpf $h", Privacy.mask("cartão 4111 1111-1111 1111 cpf 123.456.789-09"))
        assertEquals("cpf $h", Privacy.mask("cpf 123\u00a0456\u00a0789\u00a009"))
        assertEquals("gastei 150 27/11/2026", Privacy.mask("gastei 150 27/11/2026"))
    }

    @Test
    fun splitsInstallmentsExactly() {
        val user = AppUser("a@b.c", "A", "x", 1)
        val draft = TransactionDraft(TransactionType.SAIDA, BigDecimal("100.00"), LocalDate.of(2026, 1, 31), "TV", null, "compras", installments = 3)
        val parts = TransactionService.buildTransactions(user, draft)
        assertEquals(listOf("33.34", "33.33", "33.33"), parts.map { it.amount.toPlainString() })
        assertEquals(listOf(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31)), parts.map { it.date })
        assertEquals(1, TransactionService.buildTransactions(user, draft.copy(type = TransactionType.ENTRADA)).size)
    }

    @Test
    fun parsesAndPlansGoals() {
        val goal = GoalLogic.parse("quero comprar um notebook de 4 mil até julho/2027 poupando 500 reais por mês", today)
        assertEquals("Notebook", goal.name)
        assertEquals(4000.0, goal.targetAmount)
        assertEquals(LocalDate.of(2027, 7, 31), goal.targetDate)
        assertEquals(2000.0, GoalLogic.parse("meta: iphone 15 até 2000 reais", today).targetAmount)

        val plan = GoalLogic.plan(1200.0, 200.0, today.plusDays(304), today)
        assertEquals(1000.0, plan.remaining)
        assertEquals(10, plan.months)
        assertEquals(3, GoalLogic.projectCompletion(1000.0, 400.0, today)?.months)
    }

    @Test
    fun suggestsCategoriesAndMatchesNames() {
        assertEquals("mercado", Categories.suggest("Supermercado Bom Preço", TransactionType.SAIDA))
        assertEquals("salario", Categories.suggest("Salário novembro", TransactionType.ENTRADA))
        assertEquals(true, ShoppingMatch.namesMatch("Leite integral", "leite"))
        assertEquals(1.0, ShoppingMatch.estimateQuantity(500.0, "g"))
        assertEquals(2.0, ShoppingMatch.estimateQuantity(2.0, "L"))
    }
}
