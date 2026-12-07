package com.genesisbjj.timer

const val CUSTOM_SLOTS = 10
const val MAX_NAME = 20

data class Workout(val name: String, val config: Config)

private fun clock(seconds: Int) = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

val Config.summary: String
    get() = "${clock(fightSeconds)} de round, ${clock(restSeconds)} de descanso, $rounds rounds" +
        if (warningSeconds > 0) ", aviso faltando $warningSeconds s" else ", sem aviso"
