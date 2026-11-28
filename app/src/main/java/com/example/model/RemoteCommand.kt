package com.example.model

/**
 * Standard remote commands supported by Android TV, Google TV,
 * Fire TV, Smart Displays, and Bluetooth HID receivers.
 */
sealed class RemoteCommand(val id: String, val label: String, val hidUsageCode: Int = 0) {
    // Navigation
    object Up : RemoteCommand("DPAD_UP", "Up", 0x52)
    object Down : RemoteCommand("DPAD_DOWN", "Down", 0x51)
    object Left : RemoteCommand("DPAD_LEFT", "Left", 0x50)
    object Right : RemoteCommand("DPAD_RIGHT", "Right", 0x4F)
    object Center : RemoteCommand("DPAD_CENTER", "OK / Select", 0x28)
    object Back : RemoteCommand("BACK", "Back", 0x29)
    object Home : RemoteCommand("HOME", "Home", 0x223)
    object Menu : RemoteCommand("MENU", "Menu", 0x76)
    object Exit : RemoteCommand("EXIT", "Exit", 0x224)

    // Power & Source
    object Power : RemoteCommand("POWER", "Power Toggle", 0x30)
    object Sleep : RemoteCommand("SLEEP", "Sleep TV", 0x32)
    object Source : RemoteCommand("SOURCE", "Input Source", 0x82)
    object Hdmi1 : RemoteCommand("HDMI_1", "HDMI 1", 0x83)
    object Hdmi2 : RemoteCommand("HDMI_2", "HDMI 2", 0x84)

    // Audio & Volume
    object VolumeUp : RemoteCommand("VOL_UP", "Vol +", 0xE9)
    object VolumeDown : RemoteCommand("VOL_DOWN", "Vol -", 0xEA)
    object Mute : RemoteCommand("MUTE", "Mute", 0xE2)

    // Channels
    object ChannelUp : RemoteCommand("CH_UP", "CH +", 0x9C)
    object ChannelDown : RemoteCommand("CH_DOWN", "CH -", 0x9D)
    object ChannelRecall : RemoteCommand("CH_PREV", "Last Channel", 0x9A)

    // Media Playback
    object PlayPause : RemoteCommand("PLAY_PAUSE", "Play / Pause", 0xCD)
    object Rewind : RemoteCommand("REWIND", "Rewind 10s", 0xB4)
    object FastForward : RemoteCommand("FAST_FORWARD", "Fast Forward 10s", 0xB3)
    object NextTrack : RemoteCommand("NEXT", "Next", 0xB5)
    object PrevTrack : RemoteCommand("PREV", "Previous", 0xB6)
    object Stop : RemoteCommand("STOP", "Stop", 0xB7)

    // Voice & Search
    object Assistant : RemoteCommand("VOICE", "Google Assistant", 0x221)
    object Search : RemoteCommand("SEARCH", "Search", 0x221)

    // Number Pad
    class Number(val num: Int) : RemoteCommand("NUM_$num", "$num", 0x1E + (if (num == 0) 9 else num - 1))
    object Dot : RemoteCommand("NUM_DOT", ".", 0x37)

    // 4 Iconic Android TV Color Buttons
    object ColorRed : RemoteCommand("COLOR_RED", "Red (A)", 0x69)
    object ColorGreen : RemoteCommand("COLOR_GREEN", "Green (B)", 0x6A)
    object ColorYellow : RemoteCommand("COLOR_YELLOW", "Yellow (C)", 0x6B)
    object ColorBlue : RemoteCommand("COLOR_BLUE", "Blue (D)", 0x6C)

    // Special TV Keys
    object Info : RemoteCommand("INFO", "Info / OSD", 0x209)
    object Guide : RemoteCommand("GUIDE", "TV Guide (EPG)", 0x8D)
    object Subtitles : RemoteCommand("SUBTITLES", "Subtitles / CC", 0x61)
    object AudioTrack : RemoteCommand("AUDIO_TRACK", "Audio Track", 0x62)
    object AspectRatio : RemoteCommand("ASPECT_RATIO", "Aspect Ratio", 0x63)

    // Quick App Shortcuts
    class LaunchApp(val appName: String, val packageHint: String) : 
        RemoteCommand("APP_$appName", appName, 0)

    // Keyboard and Pointer
    class SendText(val text: String) : RemoteCommand("SEND_TEXT", "Text: $text", 0)
    class MouseMove(val dx: Float, val dy: Float) : RemoteCommand("MOUSE_MOVE", "Mouse (${dx.toInt()}, ${dy.toInt()})", 0)
    class MouseClick(val isLeft: Boolean) : RemoteCommand("MOUSE_CLICK", if (isLeft) "Left Click" else "Right Click", 0)
    class MouseScroll(val dy: Float) : RemoteCommand("MOUSE_SCROLL", "Scroll ${dy.toInt()}", 0)
}
