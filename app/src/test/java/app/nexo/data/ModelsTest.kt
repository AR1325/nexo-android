package app.nexo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun antigravityPeriodAddsSevenDays() {
        assertEquals("2026-12-12", availableDate("2026-12-05", 7))
    }

    @Test
    fun codexPeriodAddsThirtyDaysAcrossYearBoundary() {
        assertEquals("2027-01-04", availableDate("2026-12-05", 30))
    }

    @Test
    fun initialAccountSlotsKeepTheRequestedSequence() {
        assertEquals(
            listOf("cuenta-01", "cuenta-02", "cuenta-03", "multi01", "multi02", "multi03", "multi04", "multi05", "multi06", "multi07", "cuenta-11"),
            Vault.initial().accounts.sortedBy { it.sortOrder }.map { it.alias },
        )
        assertEquals((0..10).toList(), Vault.initial().accounts.map { it.sortOrder })
    }

    @Test
    fun leapDayIsValidated() {
        assertTrue(isIsoDate("2028-02-29"))
        assertFalse(isIsoDate("2027-02-29"))
    }
}
