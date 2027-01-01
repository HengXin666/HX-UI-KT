package com.hengxin.hxui

// 桌面 (Skia 段落) 落到中文回退字体时每行多出约 1dp, 多行字的行高先减掉它, 行距才与安卓和新稿一致
internal actual const val MESSAGE_LINE_FIX_SP: Float = 1f
