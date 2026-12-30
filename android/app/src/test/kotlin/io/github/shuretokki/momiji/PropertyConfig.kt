package io.github.shuretokki.momiji

import io.kotest.common.ExperimentalKotest
import io.kotest.property.PropTestConfig

/**
 * Run one same set of generated cases on every machine.
 *
 * A failure prints its smallest case. Change this seed to try others.
 */
@OptIn(ExperimentalKotest::class)
internal val seeded =
    PropTestConfig(seed = 20261231, iterations = 500)
