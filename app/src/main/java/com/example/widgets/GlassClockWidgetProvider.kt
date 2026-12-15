package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassClockWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.CLOCKS,
    defaultLayoutResId = R.layout.widget_hybrid_clock
)
