package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassLiquidBatteryWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.BATTERY,
    defaultLayoutResId = R.layout.widget_hybrid_battery
)
