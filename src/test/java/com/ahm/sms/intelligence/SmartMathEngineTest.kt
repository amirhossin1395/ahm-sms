package com.ahm.sms.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartMathEngineTest {
    @Test fun solvesBasicArithmetic() {
        assertEquals("100", SmartMathEngine.solveFromText("25 × 4 =")?.display)
    }

    @Test fun solvesParenthesesAndDivision() {
        assertEquals("7", SmartMathEngine.solveFromText("(12 + 9) ÷ 3 =")?.display)
    }

    @Test fun rejectsDivisionByZero() {
        assertNull(SmartMathEngine.solveFromText("5 / 0 ="))
    }

    @Test fun rejectsNonArithmeticText() {
        assertNull(SmartMathEngine.solveFromText("سلام، حالت چطوره؟"))
    }
}
