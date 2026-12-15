package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassSystemStatsWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.SYSTEM,
    defaultLayoutResId = R.layout.widget_hybrid_system
)
