package com.kitchen.app.domain

import android.content.res.Resources
import com.kitchen.app.R

/** «45 хв», «1 год», «1 год 20 хв». */
fun Resources.minutesText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> getString(R.string.time_min, m)
        m == 0 -> getString(R.string.time_hour, h)
        else -> getString(R.string.time_hour_min, h, m)
    }
}

/** «2 ст. л.», «за смаком», «3 зубчики»; порожній рядок, якщо кількості немає. */
fun Resources.amountText(quantity: Double?, unit: UnitType): String {
    if (unit == UnitType.TO_TASTE) return getString(unit.labelRes)
    if (quantity == null) return ""
    val number = formatQuantity(quantity)
    val whole = quantity == quantity.toLong().toDouble()
    val plural = unit.pluralRes
    return when {
        unit == UnitType.NONE -> number
        plural != null && whole -> number + " " + getQuantityString(plural, quantity.toInt())
        plural != null -> number + " " + getQuantityString(plural, 2)
        else -> number + " " + getString(unit.labelRes)
    }
}
