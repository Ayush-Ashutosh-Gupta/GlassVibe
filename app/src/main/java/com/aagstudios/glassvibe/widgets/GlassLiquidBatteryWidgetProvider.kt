package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory

class GlassLiquidBatteryWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.BATTERY,
    defaultLayoutResId = R.layout.widget_hybrid_battery
)
