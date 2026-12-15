package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassWeatherWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.WEATHER,
    defaultLayoutResId = R.layout.widget_hybrid_weather
)
