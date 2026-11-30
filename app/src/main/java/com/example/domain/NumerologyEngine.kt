package com.example.domain

import com.example.data.IntentionCategory

data class NumerologyResult(
    val normalizedInput: String,
    val rawSum: Int,
    val digitalRoot: Int,
    val reductionSteps: List<String>,
    val isTeslaKey: Boolean,
    val archetypeTitle: String,
    val resonanceDescription: String,
    val tuningTip: String
)

data class IntentionTemplate(
    val title: String,
    val category: IntentionCategory,
    val recommendedDays: Long
)

data class VortexStep(
    val stepIndex: Int,
    val rawPower: Long,
    val digitalRoot: Int,
    val equation: String
)

object NumerologyEngine {

    val curatedTemplates: List<IntentionTemplate> = listOf(
        IntentionTemplate(
            title = "I effortlessly attract abundant opportunities and financial harmony.",
            category = IntentionCategory.ABUNDANCE,
            recommendedDays = 33L
        ),
        IntentionTemplate(
            title = "My mind is crystal clear, calm, and aligned with inspired action.",
            category = IntentionCategory.CLARITY,
            recommendedDays = 21L
        ),
        IntentionTemplate(
            title = "I radiate warmth and welcome deeply nourishing, authentic love.",
            category = IntentionCategory.LOVE,
            recommendedDays = 33L
        ),
        IntentionTemplate(
            title = "Every cell in my body vibrates with vitality, balance, and strength.",
            category = IntentionCategory.HEALTH,
            recommendedDays = 45L
        ),
        IntentionTemplate(
            title = "I step boldly into my creative purpose and serve with mastery.",
            category = IntentionCategory.PURPOSE,
            recommendedDays = 33L
        )
    )

    val doublingCircuitOrder: List<Int> = listOf(1, 2, 4, 8, 7, 5)

    fun vortexDoublingSequence(count: Int = 12): List<VortexStep> {
        val steps = mutableListOf<VortexStep>()
        var power = 1L
        for (i in 0 until count) {
            val root = reduceNumber(power)
            val eq = if (power < 10) {
                "2^$i = $power"
            } else {
                val sumDigits = power.toString().map { it.digitToInt() }.joinToString("+")
                "2^$i = $power ($sumDigits = $root)"
            }
            steps.add(VortexStep(stepIndex = i, rawPower = power, digitalRoot = root, equation = eq))
            power *= 2L
        }
        return steps
    }

    fun analyzeText(input: String): NumerologyResult {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) {
            return NumerologyResult(
                normalizedInput = "",
                rawSum = 0,
                digitalRoot = 9,
                reductionSteps = emptyList(),
                isTeslaKey = true,
                archetypeTitle = "9 · Universal Resonance",
                resonanceDescription = "Enter an intention, name, or date to decode its Pythagorean digital root and 3-6-9 harmonic alignment.",
                tuningTip = "Phrases reducing to 3, 6, or 9 align directly with Tesla's higher-order flux axis."
            )
        }

        val values = mutableListOf<Int>()
        for (ch in cleaned.uppercase()) {
            when {
                ch in 'A'..'Z' -> {
                    val pythagorean = ((ch - 'A') % 9) + 1
                    values.add(pythagorean)
                }
                ch in '0'..'9' -> {
                    val digit = ch.digitToInt()
                    if (digit > 0) values.add(digit)
                }
            }
        }

        if (values.isEmpty()) {
            return NumerologyResult(
                normalizedInput = cleaned,
                rawSum = 9,
                digitalRoot = 9,
                reductionSteps = listOf("Default harmonic = 9"),
                isTeslaKey = true,
                archetypeTitle = "9 · Universal Resonance",
                resonanceDescription = "Add letters or digits to compute the Pythagorean vibration of your phrase.",
                tuningTip = "Use clear present-tense words such as \"I am\", \"I attract\", or \"I radiate\"."
            )
        }

        val rawSum = values.sum()
        val steps = mutableListOf<String>()
        if (values.size <= 12) {
            steps.add("${values.joinToString(" + ")} = $rawSum")
        } else {
            steps.add("${values.size} characters summed = $rawSum")
        }

        var current = rawSum
        while (current >= 10) {
            val digits = current.toString().map { it.digitToInt() }
            val next = digits.sum()
            steps.add("${digits.joinToString(" + ")} = $next")
            current = next
        }

        val root = current.coerceIn(1, 9)
        val isKey = root == 3 || root == 6 || root == 9

        val (title, description, tip) = when (root) {
            1 -> Triple(
                "1 · Primal Spark",
                "Initiation, sovereignty, and singular willpower. Part of the 1-2-4-8-7-5 physical doubling circuit.",
                "To tune toward 3 or 9, add a present-tense feeling word like \"joyfully\" (+2 -> 3) or \"always\" (+8 -> 9)."
            )
            2 -> Triple(
                "2 · Polarity & Union",
                "Duality, intuition, and magnetic partnership within the material circuit.",
                "Adding a short resonant word like \"now\" (+1) shifts vibration into 3 · Creative Ignition."
            )
            3 -> Triple(
                "3 · Creative Ignition",
                "Tesla's Dawn Key! Expressive energy, manifestation seed, and joyful expansion.",
                "Aligned with Phase I (3 Morning Repetitions). Ideal for launching fresh intentions."
            )
            4 -> Triple(
                "4 · Structural Form",
                "Discipline, architecture, and grounded execution in the physical plane.",
                "Pair with \"flow\" or \"grace\" to bridge structure into 6 (Harmony) or 9 (Completion)."
            )
            5 -> Triple(
                "5 · Kinetic Catalyst",
                "Dynamic motion, freedom, and rapid transformation across the vortex loop.",
                "Add \"calm\" (+1) to settle kinetic energy into 6 · Magnetic Harmony."
            )
            6 -> Triple(
                "6 · Magnetic Harmony",
                "Tesla's Solar Key! Equilibrium, attraction, heart-centered abundance, and coherence.",
                "Aligned with Phase II (6 Afternoon Repetitions). Amplifies relational and material flow."
            )
            7 -> Triple(
                "7 · Inner Insight",
                "Deep contemplation, pattern recognition, and spiritual inquiry.",
                "Adding \"light\" or \"truth\" (+2) elevates insight straight to 9 · Universal Completion."
            )
            8 -> Triple(
                "8 · Infinite Momentum",
                "Mastery, stewardship, and cyclical abundance returning through action.",
                "Add \"I\" (+9 keeps 8) or \"am\" (+5 -> 4) or \"now\" (+1 -> 9) to lock into Tesla's apex 9."
            )
            else -> Triple(
                "9 · Universal Completion",
                "Tesla's Apex Key! All digits 1–8 sum to 36 (9), and 3+6 = 9. Represents wholeness and effortless synthesis.",
                "Aligned with Phase III (9 Evening Repetitions). Ready for your daily 3-6-9 sanctuary."
            )
        }

        return NumerologyResult(
            normalizedInput = cleaned,
            rawSum = rawSum,
            digitalRoot = root,
            reductionSteps = steps,
            isTeslaKey = isKey,
            archetypeTitle = title,
            resonanceDescription = description,
            tuningTip = tip
        )
    }

    private fun reduceNumber(number: Long): Int {
        var n = number
        while (n >= 10L) {
            n = n.toString().sumOf { it.digitToInt().toLong() }
        }
        return n.toInt().coerceIn(1, 9)
    }
}
