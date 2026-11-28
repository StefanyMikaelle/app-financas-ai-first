package com.fina.api.domain

import java.util.UUID
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RulesTest {
    private val day = LocalDate.parse("2026-11-10")
    private fun expense(desc: String, amount: String, cat: Category, date: LocalDate = day) =
        Transaction(type = TransactionType.EXPENSE, amount = Money.of(amount), date = date, description = desc, category = cat)

    @Test
    fun `sugere categoria pela descricao ignorando acentos`() {
        val s = CategorySuggester()
        assertEquals(Category.MARKET, s.suggest("Supermercado Bom Preço", TransactionType.EXPENSE))
        assertEquals(Category.TRANSPORT, s.suggest("Uber para o trabalho", TransactionType.EXPENSE))
        assertEquals(Category.SALARY, s.suggest("Salário de novembro", TransactionType.INCOME))
        assertEquals(Category.OTHER_EXPENSE, s.suggest("xyz", TransactionType.EXPENSE))
        assertEquals(Category.OTHER_EXPENSE, s.suggest("Barbearia do Zé", TransactionType.EXPENSE))
        assertEquals(Category.MARKET, s.suggest("Atacadão", TransactionType.EXPENSE))
        assertEquals(Category.LEISURE, s.suggest("Bar do Juca", TransactionType.EXPENSE))
        assertEquals(Category.EDUCATION, s.suggest("Livros da faculdade", TransactionType.EXPENSE))
        assertEquals(Category.HEALTH, s.suggest("Consultas", TransactionType.EXPENSE))
    }

    @Test
    fun `detecta lancamento repetido em ate 3 dias`() {
        val existing = listOf(expense("Mercado Bom Preço", "187.40", Category.MARKET))
        val draft = TransactionDraft(TransactionType.EXPENSE, Money.of("187.40"), day.plusDays(2), "mercado bom preco", Category.MARKET)
        assertNotNull(DuplicateDetector().findDuplicate(draft, existing))
        assertNull(DuplicateDetector().findDuplicate(draft.copy(date = day.plusDays(5)), existing))
    }

    @Test
    fun `detecta compra parcelada relancada com outro numero de parcelas`() {
        val tv = InstallmentPlanner().plan(TransactionDraft(TransactionType.EXPENSE, Money.of("100.00"), day, "Tv 4k", Category.SHOPPING, 3))
        val again = TransactionDraft(TransactionType.EXPENSE, Money.of("100.00"), day, "Tv 4k", Category.SHOPPING, 12)
        assertNotNull(DuplicateDetector().findDuplicate(again, tv.take(1)))
        assertNull(DuplicateDetector().findDuplicate(again.copy(amount = Money.of("101.00")), tv.take(1)))
        val firstPaymentAlone = Transaction(UUID.randomUUID(), TransactionType.EXPENSE, Money.of("33.34"), day, "Tv 4k", Category.SHOPPING, null)
        assertNotNull(DuplicateDetector().findDuplicate(again.copy(installments = 3), listOf(firstPaymentAlone)))
        val newPurchaseNearSecondInstallment = again.copy(date = tv[1].date, installments = 1)
        assertNull(DuplicateDetector().findDuplicate(newPurchaseNearSecondInstallment, listOf(tv[1])))
    }

    @Test
    fun `resume o mes por categoria com a maior primeiro`() {
        val list = listOf(
            expense("Aluguel", "1200.00", Category.HOUSING),
            expense("Mercado", "300.00", Category.MARKET),
            expense("Mercado", "100.00", Category.MARKET, day.minusMonths(1)),
            Transaction(type = TransactionType.INCOME, amount = Money.of("5000.00"), date = day, description = "Salário", category = Category.SALARY),
        )
        val s = MonthlySummaryCalculator().summarize(YearMonth.of(2026, 11), list)
        assertEquals(Money.of("5000.00"), s.income)
        assertEquals(Money.of("1500.00"), s.expenses)
        assertEquals(Money.of("3500.00"), s.balance)
        assertEquals(listOf(Category.HOUSING, Category.MARKET), s.byCategory.map { it.category })
        assertEquals(80, s.byCategory.first().percent)
    }
}
