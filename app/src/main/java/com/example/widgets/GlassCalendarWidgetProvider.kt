package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassCalendarWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.CALENDAR,
    defaultLayoutResId = R.layout.widget_hybrid_calendar_prod
)
