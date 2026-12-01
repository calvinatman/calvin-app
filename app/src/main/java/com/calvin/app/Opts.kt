package com.calvin.app

object Opts {
    val colorNames = listOf("Indigo","Red","Green","Blue","Orange","Pink","Teal","Purple","Black","White")
    val colors = listOf(0xFF3F51B5, 0xFFE53935, 0xFF43A047, 0xFF1E88E5, 0xFFFB8C00,
        0xFFEC407A, 0xFF00897B, 0xFF8E24AA, 0xFF212121, 0xFFFFFFFF).map { it.toInt() }
    val shapes = listOf("Circle", "Rounded square", "Square")
    val icons = listOf("⌨", "🎹", "✨", "⚡", "🌐", "Aa", "●")
    val anims = listOf("Off", "Pulse", "Breathing", "Bounce", "Rotate", "Wiggle", "Float", "Heartbeat")
    val pickerModes = listOf("Direct", "Backup (transparent screen)")
}
