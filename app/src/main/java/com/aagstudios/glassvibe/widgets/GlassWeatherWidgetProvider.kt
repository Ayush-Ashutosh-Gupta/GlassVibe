package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory

class GlassWeatherWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.WEATHER,
    defaultLayoutResId = R.layout.widget_hybrid_weather
)
