package com.example

import com.example.clinical.AdequacyGrade
import com.example.clinical.DialysisCalculators
import com.example.clinical.UfrRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialysisCalculatorsTest {
    @Test
    fun `Daugirdas spKtV and URR compute accurately for adequate session`() {
        val res = DialysisCalculators.calculateDaugirdasKtv(
            preBunMgDl = 75.0,
            postBunMgDl = 21.0,
            durationMinutes = 240.0,
            ufVolumeMl = 2200.0,
            postWeightKg = 70.0
        )
        assertEquals(72.0, res.urrPercent, 0.1)
        assertTrue(res.spKtv >= 1.4)
        assertEquals(AdequacyGrade.OPTIMAL, res.grade)
    }

    @Test
    fun `Daugirdas flags suboptimal clearance when post BUN remains high`() {
        val res = DialysisCalculators.calculateDaugirdasKtv(
            preBunMgDl = 80.0,
            postBunMgDl = 40.0,
            durationMinutes = 180.0,
            ufVolumeMl = 1000.0,
            postWeightKg = 80.0
        )
        assertEquals(50.0, res.urrPercent, 0.1)
        assertTrue(res.spKtv < 1.2)
        assertEquals(AdequacyGrade.SUBOPTIMAL, res.grade)
    }

    @Test
    fun `UF rate flags high risk above 13 mL per kg per hr`() {
        val plan = DialysisCalculators.calculateUltrafiltrationPlan(
            preWeightKg = 64.0,
            dryWeightKg = 60.0,
            salinePrimeAndRinseMl = 200.0,
            oralIntakeMl = 0.0,
            durationHours = 4.0
        )
        assertEquals(4200, plan.totalUfGoalMl)
        assertTrue(plan.ufRateMlKgHr > 13.0)
        assertEquals(UfrRisk.HIGH_RISK, plan.risk)
    }

    @Test
    fun `Mineral bone calculates corrected calcium and Ca x P product`() {
        val mbd = DialysisCalculators.calculateMineralBone(
            measuredCalciumMgDl = 8.4,
            albuminGdL = 3.0,
            phosphorusMgDl = 6.5
        )
        assertEquals(9.2, mbd.correctedCalciumMgDl, 0.01)
        assertEquals(59.8, mbd.caPhosphorusProduct, 0.1)
        assertFalse(mbd.productWithinTarget)
    }
}
