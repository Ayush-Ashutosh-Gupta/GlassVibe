package com.example.widgets

import com.example.R
import com.example.model.WidgetCategory

class GlassMusicWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.MUSIC,
    defaultLayoutResId = R.layout.widget_hybrid_music
)
