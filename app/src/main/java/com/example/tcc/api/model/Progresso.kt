package com.example.tcc.api.model

import kotlin.math.roundToInt

data class Progresso(val concluidas: Int, val total: Int) {
    val percentual: Int
        get() = if (total == 0) 0 else (100.0 * concluidas / total).roundToInt()
}

fun calcularProgresso(metas: List<Meta>): Progresso =
    Progresso(concluidas = metas.count { it.concluido }, total = metas.size)
