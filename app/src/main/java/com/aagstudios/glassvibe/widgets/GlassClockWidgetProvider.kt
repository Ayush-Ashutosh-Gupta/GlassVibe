package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory

class GlassClockWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.CLOCKS,
    defaultLayoutResId = R.layout.widget_hybrid_clock
)
