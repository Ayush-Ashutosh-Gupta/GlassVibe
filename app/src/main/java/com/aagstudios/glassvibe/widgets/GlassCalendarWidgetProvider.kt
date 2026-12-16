package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory

class GlassCalendarWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.CALENDAR,
    defaultLayoutResId = R.layout.widget_hybrid_calendar_prod
)
