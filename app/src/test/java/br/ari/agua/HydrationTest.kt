package br.ari.agua

import br.ari.agua.Hydration.BmiClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationTest {

    @Test
    fun imcArredondadoAUmaCasa() {
        assertEquals(24.2, Hydration.bmi(70.0, 170.0), 0.0)
        assertEquals(22.8, Hydration.bmi(66.0, 170.0), 0.0)
    }

    @Test
    fun faixasDeAdultoDoMinisterio() {
        assertEquals(BmiClass.BAIXO_PESO, Hydration.classify(18.4, null))
        assertEquals(BmiClass.EUTROFICO, Hydration.classify(18.5, null))
        assertEquals(BmiClass.EUTROFICO, Hydration.classify(24.9, null))
        assertEquals(BmiClass.SOBREPESO, Hydration.classify(25.0, null))
        assertEquals(BmiClass.SOBREPESO, Hydration.classify(29.9, null))
        assertEquals(BmiClass.OBESIDADE_I, Hydration.classify(30.0, 40))
        assertEquals(BmiClass.OBESIDADE_II, Hydration.classify(35.0, 40))
        assertEquals(BmiClass.OBESIDADE_III, Hydration.classify(40.0, 40))
    }

    @Test
    fun faixasDeIdosoDoSisvan() {
        assertEquals(BmiClass.BAIXO_PESO, Hydration.classify(22.0, 60))
        assertEquals(BmiClass.EUTROFICO, Hydration.classify(22.1, 60))
        assertEquals(BmiClass.EUTROFICO, Hydration.classify(26.9, 75))
        assertEquals(BmiClass.SOBREPESO, Hydration.classify(27.0, 75))
        assertEquals(BmiClass.EUTROFICO, Hydration.classify(22.0, 59))
    }

    @Test
    fun aguaE35MlPorKgArredondadoA50() {
        val r = Hydration.calculate(70.0, 170.0, null)
        assertEquals(2450.0, r.rawMl, 0.0)
        assertEquals(2450, r.ml)
        assertFalse(r.limited)
        assertEquals(2450, Hydration.calculate(70.5, 170.0, 30).ml)
        assertEquals(2100, Hydration.calculate(60.0, 165.0, 30).ml)
    }

    @Test
    fun idosoTemMinimoDeDoisLitros() {
        val r = Hydration.calculate(50.0, 160.0, 70)
        assertEquals(1750.0, r.rawMl, 0.0)
        assertEquals(2000, r.ml)
        assertTrue(r.limited)
        assertEquals(1750, Hydration.calculate(50.0, 160.0, 40).ml)
    }

    @Test
    fun limitadoAFaixaDoApp() {
        val r = Hydration.calculate(200.0, 180.0, null)
        assertEquals(5000, r.ml)
        assertTrue(r.limited)
        assertEquals(1000, Hydration.calculate(25.0, 120.0, 18).ml)
    }

    @Test
    fun recusaValoresForaDaFaixa() {
        assertThrows(IllegalArgumentException::class.java) { Hydration.calculate(10.0, 170.0, null) }
        assertThrows(IllegalArgumentException::class.java) { Hydration.calculate(70.0, 50.0, null) }
        assertThrows(IllegalArgumentException::class.java) { Hydration.calculate(70.0, 170.0, 15) }
    }
}
