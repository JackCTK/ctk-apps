package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.annotation.StringRes
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaKitStatus

@StringRes
fun gunplaStatusLabel(status: String): Int = when (status) {
    GunplaKitStatus.BUILDING -> R.string.gunpla_status_building
    GunplaKitStatus.BUILT -> R.string.gunpla_status_built
    else -> R.string.gunpla_status_not_started
}
