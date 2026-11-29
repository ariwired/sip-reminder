package br.ari.agua

import kotlin.math.roundToInt

/**
 * Cálculo da meta de água e do IMC para adultos.
 *
 * Fontes:
 * - Água: peso (kg) × 35 ml, orientação citada pela EBSERH (Empresa Brasileira
 *   de Serviços Hospitalares, vinculada ao Ministério da Educação), "Dicas
 *   refrescantes para um verão mais saudável".
 * - Mínimo de 2 litros por dia para pessoas idosas: Ministério da Saúde,
 *   "Alimentação saudável para a pessoa idosa".
 * - IMC de adultos: Ministério da Saúde/Conitec, PCDT de Sobrepeso e Obesidade
 *   em Adultos (2020).
 * - IMC de pessoas com 60 anos ou mais: SISVAN/DATASUS (baixo peso ≤ 22,
 *   eutrófico > 22 e < 27, sobrepeso ≥ 27).
 *
 * É uma estimativa para pessoas saudáveis. Doença renal ou cardíaca e retenção
 * de líquidos exigem orientação médica, e o resultado é limitado à faixa de
 * meta aceita pelo app ([MIN_GOAL] a [MAX_GOAL]).
 */
object Hydration {
    const val ML_PER_KG = 35
    const val ELDERLY_AGE = 60
    const val ELDERLY_MIN_ML = 2000
    const val MIN_GOAL = 1000
    const val MAX_GOAL = 5000
    const val ROUND_TO_ML = 50

    val WEIGHT_RANGE = 20.0..300.0
    val HEIGHT_RANGE = 100.0..250.0
    val AGE_RANGE = 18..120

    enum class BmiClass(val label: String) {
        BAIXO_PESO("Baixo peso"),
        EUTROFICO("Peso adequado (eutrófico)"),
        SOBREPESO("Sobrepeso"),
        OBESIDADE_I("Obesidade grau I"),
        OBESIDADE_II("Obesidade grau II"),
        OBESIDADE_III("Obesidade grau III")
    }

    /**
     * Resultado do cálculo. [rawMl] é peso × 35 sem arredondar; [ml] é a meta
     * final, arredondada a 50 ml e limitada; [limited] indica que o limite
     * mínimo de idosos ou a faixa do app mudaram o valor.
     */
    data class Result(
        val bmi: Double,
        val bmiClass: BmiClass,
        val rawMl: Double,
        val ml: Int,
        val limited: Boolean
    )

    /** IMC arredondado a uma casa decimal, a mesma precisão usada na classificação. */
    fun bmi(weightKg: Double, heightCm: Double): Double {
        val m = heightCm / 100.0
        return (weightKg / (m * m) * 10).roundToInt() / 10.0
    }

    fun isElderly(age: Int?): Boolean = age != null && age >= ELDERLY_AGE

    fun classify(bmi: Double, age: Int?): BmiClass =
        if (isElderly(age)) {
            when {
                bmi <= 22.0 -> BmiClass.BAIXO_PESO
                bmi < 27.0 -> BmiClass.EUTROFICO
                else -> BmiClass.SOBREPESO
            }
        } else {
            when {
                bmi < 18.5 -> BmiClass.BAIXO_PESO
                bmi < 25.0 -> BmiClass.EUTROFICO
                bmi < 30.0 -> BmiClass.SOBREPESO
                bmi < 35.0 -> BmiClass.OBESIDADE_I
                bmi < 40.0 -> BmiClass.OBESIDADE_II
                else -> BmiClass.OBESIDADE_III
            }
        }

    /**
     * Calcula IMC e meta. Exige peso em [WEIGHT_RANGE], altura em
     * [HEIGHT_RANGE] e, se informada, idade em [AGE_RANGE].
     */
    fun calculate(weightKg: Double, heightCm: Double, age: Int?): Result {
        require(weightKg in WEIGHT_RANGE) { "peso fora da faixa" }
        require(heightCm in HEIGHT_RANGE) { "altura fora da faixa" }
        require(age == null || age in AGE_RANGE) { "idade fora da faixa" }

        val bmi = bmi(weightKg, heightCm)
        val raw = weightKg * ML_PER_KG
        var ml = (raw / ROUND_TO_ML).roundToInt() * ROUND_TO_ML
        val rounded = ml
        if (isElderly(age)) ml = maxOf(ml, ELDERLY_MIN_ML)
        ml = ml.coerceIn(MIN_GOAL, MAX_GOAL)
        return Result(bmi, classify(bmi, age), raw, ml, limited = ml != rounded)
    }
}
