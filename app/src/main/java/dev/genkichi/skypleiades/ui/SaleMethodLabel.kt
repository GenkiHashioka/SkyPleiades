package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod

/**
 * 受付の方式を、画面に出力する文字にして返却する。
 *
 * 例 : [SaleMethod.LOTTERY] の場合は「抽選」。
 */
internal val SaleMethod.label: String
    get() = when (this) {
        SaleMethod.LOTTERY -> "抽選"
        SaleMethod.FIRST_COME -> "先着"
    }
