package com.horivya.app.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.unit.dp

/**
 * Horivya's own icon set (1.1.0, «genera todos los iconos»): every glyph in the
 * app is drawn here, none comes from Material. One coherent language on a
 * 24-unit grid: rounded stroke caps and joins, simple geometric shapes and a
 * small leaf accent (the H-hoja logo) where it fits without forcing it.
 *
 * Two weights per glyph: outlined (1.8 stroke, no fill) for the resting
 * state and filled (2.25 stroke plus a soft tonal fill on closed shapes)
 * for the selected state, so navigation and toggles read at a glance.
 * Paths are compact strings parsed once per glyph (lazy), M/L/C/Q/A/Z only.
 */
object HorivyaGlyphs {

    object Filled {
        val AccessAlarm: ImageVector by lazy { glyph("AccessAlarm", true, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4") }
        val Add: ImageVector by lazy { glyph("Add", true, "M6.5 12 L17.5 12", "M12 6.5 L12 17.5") }
        val AddToHomeScreen: ImageVector by lazy { glyph("AddToHomeScreen", true, "M9.5 3.5 L14.5 3.5 Q17 3.5 17 6 L17 18 Q17 20.5 14.5 20.5 L9.5 20.5 Q7 20.5 7 18 L7 6 Q7 3.5 9.5 3.5 Z", "M10.5 17.8 L13.5 17.8", "M9.8 10 L14.2 10", "M12 7.8 L12 12.2") }
        val Alarm: ImageVector by lazy { glyph("Alarm", true, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4") }
        val AlarmAdd: ImageVector by lazy { glyph("AlarmAdd", true, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4", "M16.3 18.3 L20.3 18.3", "M18.3 16.3 L18.3 20.3") }
        val AlarmOff: ImageVector by lazy { glyph("AlarmOff", true, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4", "M4.5 19.5 L19.5 4.5") }
        val Archive: ImageVector by lazy { glyph("Archive", true, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5") }
        val ArchiveLeaf: ImageVector by lazy { glyph("ArchiveLeaf", true, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5") }
        val ArrowBack: ImageVector by lazy { glyph("ArrowBack", true, "M19.5 12 L5 12", "M10.5 6.5 L4.8 12 L10.5 17.5") }
        val ArrowDownward: ImageVector by lazy { glyph("ArrowDownward", true, "M12 4.5 L12 18.5", "M6.5 13.5 L12 19.2 L17.5 13.5") }
        val ArrowUpward: ImageVector by lazy { glyph("ArrowUpward", true, "M12 19.5 L12 5.5", "M6.5 10.5 L12 4.8 L17.5 10.5") }
        val Assessment: ImageVector by lazy { glyph("Assessment", true, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M8.5 12 L9.5 12 Q10.5 12 10.5 13 L10.5 18.5 Q10.5 19.5 9.5 19.5 L8.5 19.5 Q7.5 19.5 7.5 18.5 L7.5 13 Q7.5 12 8.5 12 Z", "M13 8 L14 8 Q15 8 15 9 L15 18.5 Q15 19.5 14 19.5 L13 19.5 Q12 19.5 12 18.5 L12 9 Q12 8 13 8 Z", "M17.5 5 L18.5 5 Q19.5 5 19.5 6 L19.5 18.5 Q19.5 19.5 18.5 19.5 L17.5 19.5 Q16.5 19.5 16.5 18.5 L16.5 6 Q16.5 5 17.5 5 Z") }
        val AutoAwesome: ImageVector by lazy { glyph("AutoAwesome", true, "M11 4.2 Q12.5 9.5 17.8 11", "M17.8 11 Q12.5 12.5 11 17.8", "M11 17.8 Q9.5 12.5 4.2 11", "M4.2 11 Q9.5 9.5 11 4.2", "M18.6 15.2 Q19.17 17.23 21.2 17.8", "M21.2 17.8 Q19.17 18.37 18.6 20.4", "M18.6 20.4 Q18.03 18.37 16 17.8", "M16 17.8 Q18.03 17.23 18.6 15.2") }
        val BackupLeaf: ImageVector by lazy { glyph("BackupLeaf", true, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val BatteryLeaf: ImageVector by lazy { glyph("BatteryLeaf", true, "M5.5 8.5 L16.5 8.5 Q18.5 8.5 18.5 10.5 L18.5 14 Q18.5 16 16.5 16 L5.5 16 Q3.5 16 3.5 14 L3.5 10.5 Q3.5 8.5 5.5 8.5 Z", "M21 11 L21 13.5", "M11.5 9.8 L9 12.8 L11.8 12.8 L10.3 15.2") }
        val BatterySaver: ImageVector by lazy { glyph("BatterySaver", true, "M5.5 8.5 L16.5 8.5 Q18.5 8.5 18.5 10.5 L18.5 14 Q18.5 16 16.5 16 L5.5 16 Q3.5 16 3.5 14 L3.5 10.5 Q3.5 8.5 5.5 8.5 Z", "M21 11 L21 13.5", "M11.5 9.8 L9 12.8 L11.8 12.8 L10.3 15.2") }
        val Bedtime: ImageVector by lazy { glyph("Bedtime", true, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "M18.3 3.6 Q18.78 5.32 20.5 5.8", "M20.5 5.8 Q18.78 6.28 18.3 8", "M18.3 8 Q17.82 6.28 16.1 5.8", "M16.1 5.8 Q17.82 5.32 18.3 3.6") }
        val BellLeaf: ImageVector by lazy { glyph("BellLeaf", true, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val BookLeaf: ImageVector by lazy { glyph("BookLeaf", true, "M6 4.5 L17 4.5 L17 19.5 L6 19.5 L6 4.5", "M9.5 4.5 L9.5 19.5", "M12.5 8.5 L15 8.5", "M12.5 12 L15 12", "M15.72 8.08 Q15.88 4.24 19.88 3.92", "M19.88 3.92 Q19.56 7.92 15.72 8.08", "M16.04 7.76 L19.4 4.4") }
        val BrainLeaf: ImageVector by lazy { glyph("BrainLeaf", true, "M12 5 C9 3.8 5.8 6 6.5 9.5", "M6.5 9.5 C4.2 11.5 5 15.5 8 16.5", "M8 16.5 C8.5 19.5 11 20.5 12 19", "M12 5 L12 19", "M12 5 C15 3.8 18.2 6 17.5 9.5", "M17.5 9.5 C19.8 11.5 19 15.5 16 16.5", "M16 16.5 C15.5 19.5 13 20.5 12 19") }
        val BugLeaf: ImageVector by lazy { glyph("BugLeaf", true, "M8 10 Q8 5.5 12 5.5", "M12 5.5 Q16 5.5 16 10", "M11.5 10 L12.5 10 Q16.5 10 16.5 14 L16.5 15.5 Q16.5 19.5 12.5 19.5 L11.5 19.5 Q7.5 19.5 7.5 15.5 L7.5 14 Q7.5 10 11.5 10 Z", "M12 10 L12 19.5", "M7.8 13 L4.5 11.5", "M7.8 16.5 L4.5 18", "M16.2 13 L19.5 11.5", "M16.2 16.5 L19.5 18", "M9.5 5.8 L7.5 3.8", "M14.5 5.8 L16.5 3.8") }
        val BugReport: ImageVector by lazy { glyph("BugReport", true, "M8 10 Q8 5.5 12 5.5", "M12 5.5 Q16 5.5 16 10", "M11.5 10 L12.5 10 Q16.5 10 16.5 14 L16.5 15.5 Q16.5 19.5 12.5 19.5 L11.5 19.5 Q7.5 19.5 7.5 15.5 L7.5 14 Q7.5 10 11.5 10 Z", "M12 10 L12 19.5", "M7.8 13 L4.5 11.5", "M7.8 16.5 L4.5 18", "M16.2 13 L19.5 11.5", "M16.2 16.5 L19.5 18", "M9.5 5.8 L7.5 3.8", "M14.5 5.8 L16.5 3.8") }
        val Build: ImageVector by lazy { glyph("Build", true, "M13.16 4.43 A4.6 4.6 0 1 1 15.4 12.78", "M18.6 11.6 L9.8 20.4", "M9.8 20.4 Q7.2 21.2 5.6 19.6", "M5.6 19.6 Q5 17 7 15.4", "M7 15.4 L12.2 10.2", "M15.8 8.2 L19.8 4.2") }
        val BulbLeaf: ImageVector by lazy { glyph("BulbLeaf", true, "M12 3.8 C16 3.8 18.5 6.8 18.5 10", "M18.5 10 C18.5 13.5 15.5 14.5 15 17", "M9 17 L15 17", "M9.8 20 L14.2 20", "M9 17 Q8.5 14.5 5.5 10", "M5.5 10 C5.5 6.8 8 3.8 12 3.8", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val CalendarLeaf: ImageVector by lazy { glyph("CalendarLeaf", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.01 18.29 Q9.24 12.77 14.99 12.31", "M14.99 12.31 Q14.53 18.06 9.01 18.29", "M9.47 17.83 L14.3 13") }
        val CalendarMonth: ImageVector by lazy { glyph("CalendarMonth", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.2 13.2 A1 1 0 1 0 9.2 13.2 A1 1 0 1 0 7.2 13.2 Z", "!M7.2 16.8 A1 1 0 1 0 9.2 16.8 A1 1 0 1 0 7.2 16.8 Z", "!M11 13.2 A1 1 0 1 0 13 13.2 A1 1 0 1 0 11 13.2 Z", "!M11 16.8 A1 1 0 1 0 13 16.8 A1 1 0 1 0 11 16.8 Z", "!M14.8 13.2 A1 1 0 1 0 16.8 13.2 A1 1 0 1 0 14.8 13.2 Z", "!M14.8 16.8 A1 1 0 1 0 16.8 16.8 A1 1 0 1 0 14.8 16.8 Z") }
        val CalendarToday: ImageVector by lazy { glyph("CalendarToday", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M10.4 15.2 A1.6 1.6 0 1 0 13.6 15.2 A1.6 1.6 0 1 0 10.4 15.2 Z") }
        val CalendarViewMonth: ImageVector by lazy { glyph("CalendarViewMonth", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.2 13.2 A1 1 0 1 0 9.2 13.2 A1 1 0 1 0 7.2 13.2 Z", "!M7.2 16.8 A1 1 0 1 0 9.2 16.8 A1 1 0 1 0 7.2 16.8 Z", "!M11 13.2 A1 1 0 1 0 13 13.2 A1 1 0 1 0 11 13.2 Z", "!M11 16.8 A1 1 0 1 0 13 16.8 A1 1 0 1 0 11 16.8 Z", "!M14.8 13.2 A1 1 0 1 0 16.8 13.2 A1 1 0 1 0 14.8 13.2 Z", "!M14.8 16.8 A1 1 0 1 0 16.8 16.8 A1 1 0 1 0 14.8 16.8 Z") }
        val CalendarViewWeek: ImageVector by lazy { glyph("CalendarViewWeek", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M4 14.5 L20 14.5", "M9.3 10 L9.3 20.5", "M14.7 10 L14.7 20.5") }
        val CameraLeaf: ImageVector by lazy { glyph("CameraLeaf", true, "M6 7.5 L18 7.5 Q20.5 7.5 20.5 10 L20.5 17 Q20.5 19.5 18 19.5 L6 19.5 Q3.5 19.5 3.5 17 L3.5 10 Q3.5 7.5 6 7.5 Z", "M8.5 7.5 L10 4.8 L14 4.8 L15.5 7.5", "M8.4 13.5 A3.6 3.6 0 1 0 15.6 13.5 A3.6 3.6 0 1 0 8.4 13.5 Z") }
        val CapLeaf: ImageVector by lazy { glyph("CapLeaf", true, "M12 6 L21 10.5 L12 15 L3 10.5 Z", "M7 12.8 Q7 17.5 12 17.5", "M12 17.5 Q17 17.5 17 12.8", "M21 10.5 L21 16", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val CartLeaf: ImageVector by lazy { glyph("CartLeaf", true, "M3 4.5 L5.6 4.5 L8 15.5 L18.5 15.5 L20.5 8 L6.8 8", "!M8.2 19.5 A1.3 1.3 0 1 0 10.8 19.5 A1.3 1.3 0 1 0 8.2 19.5 Z", "!M16.2 19.5 A1.3 1.3 0 1 0 18.8 19.5 A1.3 1.3 0 1 0 16.2 19.5 Z", "M16.39 7.41 Q16.56 3.33 20.81 2.99", "M20.81 2.99 Q20.47 7.24 16.39 7.41", "M16.73 7.07 L20.3 3.5") }
        val ChartLeaf: ImageVector by lazy { glyph("ChartLeaf", true, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M7.5 15 L11 10.5 L14 12.5 L18 6.5", "!M16.8 6.5 A1.2 1.2 0 1 0 19.2 6.5 A1.2 1.2 0 1 0 16.8 6.5 Z", "M16.32 7.68 Q16.48 3.84 20.48 3.52", "M20.48 3.52 Q20.16 7.52 16.32 7.68", "M16.64 7.36 L20 4") }
        val Chat: ImageVector by lazy { glyph("Chat", true, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
        val ChatLeaf: ImageVector by lazy { glyph("ChatLeaf", true, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
        val Check: ImageVector by lazy { glyph("Check", true, "M7.35 12.31 L10.45 15.41 L16.96 8.28") }
        val CheckCircle: ImageVector by lazy { glyph("CheckCircle", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M8.85 12.21 L10.95 14.31 L15.36 9.48") }
        val Checklist: ImageVector by lazy { glyph("Checklist", true, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M6.95 9.15 L8.45 10.65 L11.6 7.2", "M13.5 9 L17 9", "M6.95 14.95 L8.45 16.45 L11.6 13", "M13.5 14.8 L17 14.8") }
        val ChecklistLeaf: ImageVector by lazy { glyph("ChecklistLeaf", true, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M6.95 9.15 L8.45 10.65 L11.6 7.2", "M13.5 9 L17 9", "M6.95 14.95 L8.45 16.45 L11.6 13", "M13.5 14.8 L17 14.8", "M16.39 7.61 Q16.56 3.53 20.81 3.19", "M20.81 3.19 Q20.47 7.44 16.39 7.61", "M16.73 7.27 L20.3 3.7") }
        val ChipLeaf: ImageVector by lazy { glyph("ChipLeaf", true, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z", "M11.2 10.2 L12.8 10.2 Q13.8 10.2 13.8 11.2 L13.8 12.8 Q13.8 13.8 12.8 13.8 L11.2 13.8 Q10.2 13.8 10.2 12.8 L10.2 11.2 Q10.2 10.2 11.2 10.2 Z", "M9.5 7 L9.5 4", "M9.5 17 L9.5 20", "M7 9.5 L4 9.5", "M17 9.5 L20 9.5", "M12 7 L12 4", "M12 17 L12 20", "M7 12 L4 12", "M17 12 L20 12", "M14.5 7 L14.5 4", "M14.5 17 L14.5 20", "M7 14.5 L4 14.5", "M17 14.5 L20 14.5") }
        val ClockLeaf: ImageVector by lazy { glyph("ClockLeaf", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14", "M16.39 7.81 Q16.56 3.73 20.81 3.39", "M20.81 3.39 Q20.47 7.64 16.39 7.81", "M16.73 7.47 L20.3 3.9") }
        val Close: ImageVector by lazy { glyph("Close", true, "M7.4 7.4 L16.6 16.6", "M16.6 7.4 L7.4 16.6") }
        val CloudLeaf: ImageVector by lazy { glyph("CloudLeaf", true, "M7 18.5 Q3.8 18.2 4.2 14.8", "M4.2 14.8 Q4.6 11.6 8 11.2", "M9 6.8 Q14.8 6.2 16.4 10.4", "M20 10.8 Q20.6 15 18.6 17.4", "M17.6 18.5 Q15 18.5 12 18.5", "M12 18.5 L7 18.5", "M16.19 8.21 Q16.36 4.13 20.61 3.79", "M20.61 3.79 Q20.27 8.04 16.19 8.21", "M16.53 7.87 L20.1 4.3") }
        val CloudUpload: ImageVector by lazy { glyph("CloudUpload", true, "M7 18.5 Q3.8 18.2 4.2 14.8", "M4.2 14.8 Q4.6 11.6 8 11.2", "M9 6.8 Q14.8 6.2 16.4 10.4", "M20 10.8 Q20.6 15 18.6 17.4", "M17.6 18.5 Q15 18.5 12 18.5", "M12 18.5 L7 18.5", "M12 15.5 L12 5", "M7 9.5 L12 4.8 L17 9.5", "M5 19.5 L19 19.5") }
        val Code: ImageVector by lazy { glyph("Code", true, "M8.5 7 L4.5 12 L8.5 17", "M15.5 7 L19.5 12 L15.5 17", "M13.5 5 L10.5 19") }
        val CodeLeaf: ImageVector by lazy { glyph("CodeLeaf", true, "M8.5 7 L4.5 12 L8.5 17", "M15.5 7 L19.5 12 L15.5 17", "M13.5 5 L10.5 19") }
        val CoinLeaf: ImageVector by lazy { glyph("CoinLeaf", true, "M3.9 9 A4.6 4.6 0 1 0 13.1 9 A4.6 4.6 0 1 0 3.9 9 Z", "M15.5 7.5 L19 7.5", "M17.2 5.2 L19.5 7.5 L17.2 9.8", "M10.9 15.5 A4.6 4.6 0 1 0 20.1 15.5 A4.6 4.6 0 1 0 10.9 15.5 Z", "M8.5 17 L5 17", "M6.8 14.7 L4.5 17 L6.8 19.3") }
        val ContentCopy: ImageVector by lazy { glyph("ContentCopy", true, "M10.5 8.5 L18 8.5 Q20 8.5 20 10.5 L20 18.5 Q20 20.5 18 20.5 L10.5 20.5 Q8.5 20.5 8.5 18.5 L8.5 10.5 Q8.5 8.5 10.5 8.5 Z", "M15.5 8.5 L15.5 5.5 L6.5 5.5 L6.5 15.5 L8.5 15.5") }
        val Contrast: ImageVector by lazy { glyph("Contrast", true, "M4 12 A8 8 0 1 0 20 12 A8 8 0 1 0 4 12 Z", "M12 4 C16.5 6 16.5 18 12 20", "!M14.6 9 A1.2 1.2 0 1 0 17 9 A1.2 1.2 0 1 0 14.6 9 Z", "!M14.6 15 A1.2 1.2 0 1 0 17 15 A1.2 1.2 0 1 0 14.6 15 Z") }
        val CopyLeaf: ImageVector by lazy { glyph("CopyLeaf", true, "M10.5 8.5 L18 8.5 Q20 8.5 20 10.5 L20 18.5 Q20 20.5 18 20.5 L10.5 20.5 Q8.5 20.5 8.5 18.5 L8.5 10.5 Q8.5 8.5 10.5 8.5 Z", "M15.5 8.5 L15.5 5.5 L6.5 5.5 L6.5 15.5 L8.5 15.5") }
        val CurrencyExchange: ImageVector by lazy { glyph("CurrencyExchange", true, "M3.9 9 A4.6 4.6 0 1 0 13.1 9 A4.6 4.6 0 1 0 3.9 9 Z", "M15.5 7.5 L19 7.5", "M17.2 5.2 L19.5 7.5 L17.2 9.8", "M10.9 15.5 A4.6 4.6 0 1 0 20.1 15.5 A4.6 4.6 0 1 0 10.9 15.5 Z", "M8.5 17 L5 17", "M6.8 14.7 L4.5 17 L6.8 19.3") }
        val DarkMode: ImageVector by lazy { glyph("DarkMode", true, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5") }
        val DataUsage: ImageVector by lazy { glyph("DataUsage", true, "M4 14 A8 8 0 0 1 20 14", "M12 14 L16.5 8.5", "!M10.7 14 A1.3 1.3 0 1 0 13.3 14 A1.3 1.3 0 1 0 10.7 14 Z", "M5.5 18.5 L18.5 18.5") }
        val DatabaseLeaf: ImageVector by lazy { glyph("DatabaseLeaf", true, "M5 6 Q5 3.8 12 3.8", "M12 3.8 Q19 3.8 19 6", "M19 6 L19 18", "M19 18 Q19 20.2 12 20.2", "M12 20.2 Q5 20.2 5 18", "M5 18 L5 6", "M5 12 Q5 14.2 12 14.2", "M12 14.2 Q19 14.2 19 12") }
        val DateRange: ImageVector by lazy { glyph("DateRange", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.1 14 A1.1 1.1 0 1 0 9.3 14 A1.1 1.1 0 1 0 7.1 14 Z", "!M10.9 14 A1.1 1.1 0 1 0 13.1 14 A1.1 1.1 0 1 0 10.9 14 Z", "!M14.7 14 A1.1 1.1 0 1 0 16.9 14 A1.1 1.1 0 1 0 14.7 14 Z", "!M7.1 17.2 A1.1 1.1 0 1 0 9.3 17.2 A1.1 1.1 0 1 0 7.1 17.2 Z", "!M10.9 17.2 A1.1 1.1 0 1 0 13.1 17.2 A1.1 1.1 0 1 0 10.9 17.2 Z") }
        val Delete: ImageVector by lazy { glyph("Delete", true, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val DeleteForever: ImageVector by lazy { glyph("DeleteForever", true, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5", "M10.3 12.1 L13.7 15.5", "M13.7 12.1 L10.3 15.5") }
        val DeleteOutline: ImageVector by lazy { glyph("DeleteOutline", true, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val DeleteSweep: ImageVector by lazy { glyph("DeleteSweep", true, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5", "M3.5 20.5 L8 20.5") }
        val Description: ImageVector by lazy { glyph("Description", true, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M9.8 12 L15.2 12", "M9.8 15.5 L13.5 15.5") }
        val DocLeaf: ImageVector by lazy { glyph("DocLeaf", true, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5") }
        val DoneAll: ImageVector by lazy { glyph("DoneAll", true, "M6.04 12.98 L7.88 14.82 L11.74 10.59", "M12.44 12.98 L14.28 14.82 L18.14 10.59") }
        val Download: ImageVector by lazy { glyph("Download", true, "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val DownloadLeaf: ImageVector by lazy { glyph("DownloadLeaf", true, "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val DriveFileMove: ImageVector by lazy { glyph("DriveFileMove", true, "M4.5 7 L10 7 L12 9.5 L19.5 9.5 L19.5 18.5 L4.5 18.5 L4.5 7", "M9 14.5 L15.5 14.5", "M13.5 12.2 L15.8 14.5 L13.5 16.8") }
        val Edit: ImageVector by lazy { glyph("Edit", true, "M15.8 4.2 L19.8 8.2 L10 18 L5.2 19.6 L6.8 14.8 L15.8 4.2", "M13.8 6.2 L17.8 10.2") }
        val EqLeaf: ImageVector by lazy { glyph("EqLeaf", true, "M6 9 L6 15", "M10 5.5 L10 18.5", "M14 8 L14 16", "M18 6.5 L18 17.5") }
        val ErrorOutline: ImageVector by lazy { glyph("ErrorOutline", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9.2 9.2 L14.8 14.8", "M14.8 9.2 L9.2 14.8") }
        val Event: ImageVector by lazy { glyph("Event", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7") }
        val EventAvailable: ImageVector by lazy { glyph("EventAvailable", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.15 15.39 L11.05 17.29 L15.04 12.92") }
        val EventBusy: ImageVector by lazy { glyph("EventBusy", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.8 13 L14.2 17.4", "M14.2 13 L9.8 17.4") }
        val EventRepeat: ImageVector by lazy { glyph("EventRepeat", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.09 14.34 A3.1 3.1 0 1 1 14.81 16.71", "M12.5 14.53 L16 14.1 L14.7 16", "M14.91 16.46 A3.1 3.1 0 1 1 9.19 14.09", "M11.5 16.27 L8 16.7 L9.3 14.8") }
        val ExpandLess: ImageVector by lazy { glyph("ExpandLess", true, "M6 14.5 L12 8.5 L18 14.5") }
        val ExpandMore: ImageVector by lazy { glyph("ExpandMore", true, "M6 9.5 L12 15.5 L18 9.5") }
        val EyeLeaf: ImageVector by lazy { glyph("EyeLeaf", true, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z") }
        val Favorite: ImageVector by lazy { glyph("Favorite", true, "M12 20 C5 15.5 3.8 11 6.2 8", "M6.2 8 C8 5.8 11 6.2 12 8.6", "M12 8.6 C13 6.2 16 5.8 17.8 8", "M17.8 8 C20.2 11 19 15.5 12 20") }
        val FileDownload: ImageVector by lazy { glyph("FileDownload", true, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val FileUpload: ImageVector by lazy { glyph("FileUpload", true, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M12 15.5 L12 5", "M7 9.5 L12 4.8 L17 9.5", "M5 19.5 L19 19.5") }
        val FilterLeaf: ImageVector by lazy { glyph("FilterLeaf", true, "M4.5 5.5 L19.5 5.5 L14 12 L14 18.5 L10 20 L10 12 L4.5 5.5") }
        val FilterList: ImageVector by lazy { glyph("FilterList", true, "M4.5 5.5 L19.5 5.5 L14 12 L14 18.5 L10 20 L10 12 L4.5 5.5") }
        val Flag: ImageVector by lazy { glyph("Flag", true, "M6 21 L6 3.8", "M6 4.2 Q10.5 2.8 14 4.6", "M16.8 6 Q18.8 5.4 18.8 5.4", "M18.8 11.4 L18.8 11.4", "M18.8 11.4 Q15 13 11.8 11.2", "M8.8 9.6 Q6 10.4 6 10.4") }
        val FlagLeaf: ImageVector by lazy { glyph("FlagLeaf", true, "M6 21 L6 3.8", "M6 4.2 Q10.5 2.8 14 4.6", "M16.8 6 Q18.8 5.4 18.8 5.4", "M18.8 11.4 L18.8 11.4", "M18.8 11.4 Q15 13 11.8 11.2", "M8.8 9.6 Q6 10.4 6 10.4", "M16.19 20.01 Q16.36 15.93 20.61 15.59", "M20.61 15.59 Q20.27 19.84 16.19 20.01", "M16.53 19.67 L20.1 16.1") }
        val FlameLeaf: ImageVector by lazy { glyph("FlameLeaf", true, "M12 3.5 C13.5 7 17.5 9.5 17.5 13.5", "M17.5 13.5 C17.5 17.8 15 20.5 12 20.5", "M12 20.5 C9 20.5 6.5 17.8 6.5 13.8", "M6.5 13.8 C6.5 10.5 8.8 8.5 9.8 6.2", "M10.6 9 Q12.4 9.8 12.6 12", "M13.4 9.5 Q12.6 6.5 12 3.5") }
        val FolderLeaf: ImageVector by lazy { glyph("FolderLeaf", true, "M4 7 L10 7 L12 9.5 L20 9.5 L20 18.5 L4 18.5 L4 7", "M13.33 17.27 Q13.52 12.71 18.27 12.33", "M18.27 12.33 Q17.89 17.08 13.33 17.27", "M13.71 16.89 L17.7 12.9") }
        val FormatListBulleted: ImageVector by lazy { glyph("FormatListBulleted", true, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17") }
        val FullLeaf: ImageVector by lazy { glyph("FullLeaf", true, "M4.5 9 L4.5 4.5 L9 4.5", "M15 4.5 L19.5 4.5 L19.5 9", "M19.5 15 L19.5 19.5 L15 19.5", "M9 19.5 L4.5 19.5 L4.5 15") }
        val Fullscreen: ImageVector by lazy { glyph("Fullscreen", true, "M4.5 9 L4.5 4.5 L9 4.5", "M15 4.5 L19.5 4.5 L19.5 9", "M19.5 15 L19.5 19.5 L15 19.5", "M9 19.5 L4.5 19.5 L4.5 15") }
        val FullscreenExit: ImageVector by lazy { glyph("FullscreenExit", true, "M9 4.5 L9 9 L4.5 9", "M15 4.5 L15 9 L19.5 9", "M9 19.5 L9 15 L4.5 15", "M15 19.5 L15 15 L19.5 15") }
        val GaugeLeaf: ImageVector by lazy { glyph("GaugeLeaf", true, "M4 14 A8 8 0 0 1 20 14", "M12 14 L16.5 8.5", "!M10.7 14 A1.3 1.3 0 1 0 13.3 14 A1.3 1.3 0 1 0 10.7 14 Z", "M5.5 18.5 L18.5 18.5") }
        val GearLeaf: ImageVector by lazy { glyph("GearLeaf", true, "M7.6 12 A4.4 4.4 0 1 0 16.4 12 A4.4 4.4 0 1 0 7.6 12 Z", "!M10.7 12 A1.3 1.3 0 1 0 13.3 12 A1.3 1.3 0 1 0 10.7 12 Z", "M17.8 12 L20.2 12", "M16.1 16.1 L17.8 17.8", "M12 17.8 L12 20.2", "M7.9 16.1 L6.2 17.8", "M6.2 12 L3.8 12", "M7.9 7.9 L6.2 6.2", "M12 6.2 L12 3.8", "M16.1 7.9 L17.8 6.2", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val GlobeLeaf: ImageVector by lazy { glyph("GlobeLeaf", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 3.5 Q8.2 8 8.2 12", "M8.2 12 Q8.2 16 12 20.5", "M12 3.5 Q15.8 8 15.8 12", "M15.8 12 Q15.8 16 12 20.5", "M3.8 9.5 L20.2 9.5", "M3.8 14.5 L20.2 14.5") }
        val GraphicEq: ImageVector by lazy { glyph("GraphicEq", true, "M6 9 L6 15", "M10 5.5 L10 18.5", "M14 8 L14 16", "M18 6.5 L18 17.5") }
        val GridLeaf: ImageVector by lazy { glyph("GridLeaf", true, "M6.5 4.5 L9.3 4.5 Q11.3 4.5 11.3 6.5 L11.3 9.3 Q11.3 11.3 9.3 11.3 L6.5 11.3 Q4.5 11.3 4.5 9.3 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M14.7 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 9.3 Q19.5 11.3 17.5 11.3 L14.7 11.3 Q12.7 11.3 12.7 9.3 L12.7 6.5 Q12.7 4.5 14.7 4.5 Z", "M6.5 12.7 L9.3 12.7 Q11.3 12.7 11.3 14.7 L11.3 17.5 Q11.3 19.5 9.3 19.5 L6.5 19.5 Q4.5 19.5 4.5 17.5 L4.5 14.7 Q4.5 12.7 6.5 12.7 Z", "M14.7 12.7 L17.5 12.7 Q19.5 12.7 19.5 14.7 L19.5 17.5 Q19.5 19.5 17.5 19.5 L14.7 19.5 Q12.7 19.5 12.7 17.5 L12.7 14.7 Q12.7 12.7 14.7 12.7 Z", "M16.72 20.88 Q16.88 17.04 20.88 16.72", "M20.88 16.72 Q20.56 20.72 16.72 20.88", "M17.04 20.56 L20.4 17.2") }
        val GridView: ImageVector by lazy { glyph("GridView", true, "M6.5 4.5 L9.3 4.5 Q11.3 4.5 11.3 6.5 L11.3 9.3 Q11.3 11.3 9.3 11.3 L6.5 11.3 Q4.5 11.3 4.5 9.3 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M14.7 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 9.3 Q19.5 11.3 17.5 11.3 L14.7 11.3 Q12.7 11.3 12.7 9.3 L12.7 6.5 Q12.7 4.5 14.7 4.5 Z", "M6.5 12.7 L9.3 12.7 Q11.3 12.7 11.3 14.7 L11.3 17.5 Q11.3 19.5 9.3 19.5 L6.5 19.5 Q4.5 19.5 4.5 17.5 L4.5 14.7 Q4.5 12.7 6.5 12.7 Z", "M14.7 12.7 L17.5 12.7 Q19.5 12.7 19.5 14.7 L19.5 17.5 Q19.5 19.5 17.5 19.5 L14.7 19.5 Q12.7 19.5 12.7 17.5 L12.7 14.7 Q12.7 12.7 14.7 12.7 Z") }
        val HeartLeaf: ImageVector by lazy { glyph("HeartLeaf", true, "M12 20 C5 15.5 3.8 11 6.2 8", "M6.2 8 C8 5.8 11 6.2 12 8.6", "M12 8.6 C13 6.2 16 5.8 17.8 8", "M17.8 8 C20.2 11 19 15.5 12 20", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val History: ImageVector by lazy { glyph("History", true, "M5.87 17.14 A8 8 0 1 1 14.74 19.52", "M5.2 7.5 L4.2 11.5 L8.2 10.6", "M12 8 L12 12 L15 14") }
        val HistoryLeaf: ImageVector by lazy { glyph("HistoryLeaf", true, "M5.87 17.14 A8 8 0 1 1 14.74 19.52", "M5.2 7.5 L4.2 11.5 L8.2 10.6", "M12 8 L12 12 L15 14") }
        val HomeLeaf: ImageVector by lazy { glyph("HomeLeaf", true, "M4.5 11 L12 4.5 L19.5 11", "M6.5 9.5 L6.5 19.5 L17.5 19.5 L17.5 9.5", "M9.01 17.79 Q9.24 12.27 14.99 11.81", "M14.99 11.81 Q14.53 17.56 9.01 17.79", "M9.47 17.33 L14.3 12.5") }
        val HourglassEmpty: ImageVector by lazy { glyph("HourglassEmpty", true, "M6.5 3.5 L17.5 3.5", "M6.5 20.5 L17.5 20.5", "M8 3.5 L8 8 L12 11.5 L16 8 L16 3.5", "M8 20.5 L8 16 L12 12.5 L16 16 L16 20.5") }
        val HourglassLeaf: ImageVector by lazy { glyph("HourglassLeaf", true, "M6.5 3.5 L17.5 3.5", "M6.5 20.5 L17.5 20.5", "M8 3.5 L8 8 L12 11.5 L16 8 L16 3.5", "M8 20.5 L8 16 L12 12.5 L16 16 L16 20.5") }
        val Image: ImageVector by lazy { glyph("Image", true, "M6.5 5 L17.5 5 Q20 5 20 7.5 L20 16.5 Q20 19 17.5 19 L6.5 19 Q4 19 4 16.5 L4 7.5 Q4 5 6.5 5 Z", "M7.2 10 A1.8 1.8 0 1 0 10.8 10 A1.8 1.8 0 1 0 7.2 10 Z", "M4.8 17.5 L10 12.5 L13.5 15.5 L16 13 L19.2 16.5") }
        val ImageLeaf: ImageVector by lazy { glyph("ImageLeaf", true, "M6.5 5 L17.5 5 Q20 5 20 7.5 L20 16.5 Q20 19 17.5 19 L6.5 19 Q4 19 4 16.5 L4 7.5 Q4 5 6.5 5 Z", "M7.2 10 A1.8 1.8 0 1 0 10.8 10 A1.8 1.8 0 1 0 7.2 10 Z", "M4.8 17.5 L10 12.5 L13.5 15.5 L16 13 L19.2 16.5", "M16.72 7.48 Q16.88 3.64 20.88 3.32", "M20.88 3.32 Q20.56 7.32 16.72 7.48", "M17.04 7.16 L20.4 3.8") }
        val Inbox: ImageVector by lazy { glyph("Inbox", true, "M4 13.5 L7.5 5.5 L16.5 5.5 L20 13.5 L20 18.5 L4 18.5 L4 13.5", "M4 13.5 L9 13.5", "M9 13.5 Q10 15.8 12 15.8", "M12 15.8 Q14 15.8 15 13.5", "M15 13.5 L20 13.5") }
        val InboxLeaf: ImageVector by lazy { glyph("InboxLeaf", true, "M4 13.5 L7.5 5.5 L16.5 5.5 L20 13.5 L20 18.5 L4 18.5 L4 13.5", "M4 13.5 L9 13.5", "M9 13.5 Q10 15.8 12 15.8", "M12 15.8 Q14 15.8 15 13.5", "M15 13.5 L20 13.5") }
        val Info: ImageVector by lazy { glyph("Info", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 11 L12 16.5", "!M10.8 7.8 A1.2 1.2 0 1 0 13.2 7.8 A1.2 1.2 0 1 0 10.8 7.8 Z") }
        val InfoLeaf: ImageVector by lazy { glyph("InfoLeaf", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 11 L12 16.5", "!M10.8 7.8 A1.2 1.2 0 1 0 13.2 7.8 A1.2 1.2 0 1 0 10.8 7.8 Z") }
        val Insights: ImageVector by lazy { glyph("Insights", true, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M7.5 15 L11 10.5 L14 12.5 L18 6.5", "!M16.8 6.5 A1.2 1.2 0 1 0 19.2 6.5 A1.2 1.2 0 1 0 16.8 6.5 Z") }
        val Key: ImageVector by lazy { glyph("Key", true, "M3.4 15.5 A4.6 4.6 0 1 0 12.6 15.5 A4.6 4.6 0 1 0 3.4 15.5 Z", "M11.3 12.2 L19.5 4", "M16 7.5 L18.8 10.3", "M13.4 10.1 L15.8 12.5") }
        val KeyLeaf: ImageVector by lazy { glyph("KeyLeaf", true, "M3.4 15.5 A4.6 4.6 0 1 0 12.6 15.5 A4.6 4.6 0 1 0 3.4 15.5 Z", "M11.3 12.2 L19.5 4", "M16 7.5 L18.8 10.3", "M13.4 10.1 L15.8 12.5") }
        val KeyboardArrowDown: ImageVector by lazy { glyph("KeyboardArrowDown", true, "M6 9.5 L12 15.5 L18 9.5") }
        val KeyboardArrowLeft: ImageVector by lazy { glyph("KeyboardArrowLeft", true, "M14.5 6 L8.5 12 L14.5 18") }
        val KeyboardArrowRight: ImageVector by lazy { glyph("KeyboardArrowRight", true, "M9.5 6 L15.5 12 L9.5 18") }
        val KeyboardArrowUp: ImageVector by lazy { glyph("KeyboardArrowUp", true, "M6 14.5 L12 8.5 L18 14.5") }
        val Label: ImageVector by lazy { glyph("Label", true, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
        val Language: ImageVector by lazy { glyph("Language", true, "M3.2 10.5 A6.8 6.8 0 1 0 16.8 10.5 A6.8 6.8 0 1 0 3.2 10.5 Z", "M10 3.7 Q7.2 7 7.2 10.5", "M7.2 10.5 Q7.2 14 10 17.3", "M3.6 8.6 L16.4 8.6", "M3.6 12.4 L16.4 12.4", "M15.33 20.27 Q15.52 15.71 20.27 15.33", "M20.27 15.33 Q19.89 20.08 15.33 20.27", "M15.71 19.89 L19.7 15.9") }
        val LayersLeaf: ImageVector by lazy { glyph("LayersLeaf", true, "M12 4.5 L20 8.5 L12 12.5 L4 8.5 Z", "M4.5 12.5 L12 16.2 L19.5 12.5", "M4.5 16.5 L12 20.2 L19.5 16.5") }
        val Leaf: ImageVector by lazy { glyph("Leaf", true, "M5.24 18.76 Q5.76 6.28 18.76 5.24", "M18.76 5.24 Q17.72 18.24 5.24 18.76", "M6.28 17.72 L17.2 6.8") }
        val LeafCheck: ImageVector by lazy { glyph("LeafCheck", true, "M4.78 15.72 Q5.22 5.16 16.22 4.28", "M16.22 4.28 Q15.34 15.28 4.78 15.72", "M5.66 14.84 L14.9 5.6", "M14.1 16.66 L15.7 18.26 L19.06 14.58") }
        val LibraryAdd: ImageVector by lazy { glyph("LibraryAdd", true, "M6 4.5 L6 19.5", "M9.5 4.5 L9.5 19.5", "M13 5.2 L17.8 18.8", "M16.7 6.4 L20.5 6.4", "M18.6 4.5 L18.6 8.3") }
        val Lightbulb: ImageVector by lazy { glyph("Lightbulb", true, "M12 3.8 C16 3.8 18.5 6.8 18.5 10", "M18.5 10 C18.5 13.5 15.5 14.5 15 17", "M9 17 L15 17", "M9.8 20 L14.2 20", "M9 17 Q8.5 14.5 5.5 10", "M5.5 10 C5.5 6.8 8 3.8 12 3.8") }
        val ListLeaf: ImageVector by lazy { glyph("ListLeaf", true, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17", "M16.65 7.15 Q16.8 3.55 20.55 3.25", "M20.55 3.25 Q20.25 7 16.65 7.15", "M16.95 6.85 L20.1 3.7") }
        val LocalFireDepartment: ImageVector by lazy { glyph("LocalFireDepartment", true, "M12 3.5 C13.5 7 17.5 9.5 17.5 13.5", "M17.5 13.5 C17.5 17.8 15 20.5 12 20.5", "M12 20.5 C9 20.5 6.5 17.8 6.5 13.8", "M6.5 13.8 C6.5 10.5 8.8 8.5 9.8 6.2", "M10.6 9 Q12.4 9.8 12.6 12", "M13.4 9.5 Q12.6 6.5 12 3.5") }
        val Lock: ImageVector by lazy { glyph("Lock", true, "M7.5 10.5 L16.5 10.5 Q18.5 10.5 18.5 12.5 L18.5 18 Q18.5 20 16.5 20 L7.5 20 Q5.5 20 5.5 18 L5.5 12.5 Q5.5 10.5 7.5 10.5 Z", "M8.5 10.5 Q8.5 5 12 5", "M12 5 Q15.5 5 15.5 10.5", "!M10.6 15.2 A1.4 1.4 0 1 0 13.4 15.2 A1.4 1.4 0 1 0 10.6 15.2 Z") }
        val LockLeaf: ImageVector by lazy { glyph("LockLeaf", true, "M7.5 10.5 L16.5 10.5 Q18.5 10.5 18.5 12.5 L18.5 18 Q18.5 20 16.5 20 L7.5 20 Q5.5 20 5.5 18 L5.5 12.5 Q5.5 10.5 7.5 10.5 Z", "M8.5 10.5 Q8.5 5 12 5", "M12 5 Q15.5 5 15.5 10.5", "!M10.6 15.2 A1.4 1.4 0 1 0 13.4 15.2 A1.4 1.4 0 1 0 10.6 15.2 Z") }
        val LooksOne: ImageVector by lazy { glyph("LooksOne", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10 9 L12.8 7.5 L12.8 16.5", "M9.8 16.5 L15.5 16.5") }
        val Memory: ImageVector by lazy { glyph("Memory", true, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z", "M11.2 10.2 L12.8 10.2 Q13.8 10.2 13.8 11.2 L13.8 12.8 Q13.8 13.8 12.8 13.8 L11.2 13.8 Q10.2 13.8 10.2 12.8 L10.2 11.2 Q10.2 10.2 11.2 10.2 Z", "M9.5 7 L9.5 4", "M9.5 17 L9.5 20", "M7 9.5 L4 9.5", "M17 9.5 L20 9.5", "M12 7 L12 4", "M12 17 L12 20", "M7 12 L4 12", "M17 12 L20 12", "M14.5 7 L14.5 4", "M14.5 17 L14.5 20", "M7 14.5 L4 14.5", "M17 14.5 L20 14.5") }
        val MenuBook: ImageVector by lazy { glyph("MenuBook", true, "M12 6.5 Q8 4.8 4.5 5.2", "M4.5 5.2 L4.5 18.5", "M4.5 18.5 Q8.5 17.6 12 19.5", "M12 19.5 Q15.5 17.6 19.5 18.5", "M19.5 18.5 L19.5 5.2", "M19.5 5.2 Q16 4.8 12 6.5", "M12 6.5 L12 19.5") }
        val Mic: ImageVector by lazy { glyph("Mic", true, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5") }
        val MicLeaf: ImageVector by lazy { glyph("MicLeaf", true, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val MoonLeaf: ImageVector by lazy { glyph("MoonLeaf", true, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "M16.06 8.54 Q16.24 4.22 20.74 3.86", "M20.74 3.86 Q20.38 8.36 16.06 8.54", "M16.42 8.18 L20.2 4.4") }
        val MoreVert: ImageVector by lazy { glyph("MoreVert", true, "!M10.5 5.5 A1.5 1.5 0 1 0 13.5 5.5 A1.5 1.5 0 1 0 10.5 5.5 Z", "!M10.5 12 A1.5 1.5 0 1 0 13.5 12 A1.5 1.5 0 1 0 10.5 12 Z", "!M10.5 18.5 A1.5 1.5 0 1 0 13.5 18.5 A1.5 1.5 0 1 0 10.5 18.5 Z") }
        val NewReleases: ImageVector by lazy { glyph("NewReleases", true, "M12 4.5 Q13.43 9.57 18.5 11", "M18.5 11 Q13.43 12.43 12 17.5", "M12 17.5 Q10.57 12.43 5.5 11", "M5.5 11 Q10.57 9.57 12 4.5", "!M17.2 18 A1.3 1.3 0 1 0 19.8 18 A1.3 1.3 0 1 0 17.2 18 Z", "!M4.5 18.5 A1 1 0 1 0 6.5 18.5 A1 1 0 1 0 4.5 18.5 Z") }
        val Nightlight: ImageVector by lazy { glyph("Nightlight", true, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "!M16.8 6 A1.2 1.2 0 1 0 19.2 6 A1.2 1.2 0 1 0 16.8 6 Z") }
        val Notes: ImageVector by lazy { glyph("Notes", true, "M8 4 L16 4 Q18.5 4 18.5 6.5 L18.5 18 Q18.5 20.5 16 20.5 L8 20.5 Q5.5 20.5 5.5 18 L5.5 6.5 Q5.5 4 8 4 Z", "M9 8.5 L15 8.5", "M9 12 L15 12", "M9 15.5 L13 15.5") }
        val NotificationsActive: ImageVector by lazy { glyph("NotificationsActive", true, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M4.8 5.5 Q3.6 8 4.4 10.5", "M19.2 5.5 Q20.4 8 19.6 10.5") }
        val NotificationsOff: ImageVector by lazy { glyph("NotificationsOff", true, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M4.5 19.5 L19.5 4.5") }
        val OneLeaf: ImageVector by lazy { glyph("OneLeaf", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10 9 L12.8 7.5 L12.8 16.5", "M9.8 16.5 L15.5 16.5") }
        val OpenInNew: ImageVector by lazy { glyph("OpenInNew", true, "M10 5 L5 5 L5 19 L19 19 L19 14", "M14 5 L19 5 L19 10", "M19 5 L11.5 12.5") }
        val Palette: ImageVector by lazy { glyph("Palette", true, "M12 4 C17 4 20 7.5 20 11.5", "M20 11.5 C20 15 17.5 16 15 16", "M15 16 C13.5 16 13 17.5 13.8 19", "M13.8 19 C12.5 20.3 9 20.3 6.8 18", "M6.8 18 C4.6 15.8 4 10 6 7", "M6 7 C7.8 5 9.5 4 12 4", "!M7.1 9.5 A1.2 1.2 0 1 0 9.5 9.5 A1.2 1.2 0 1 0 7.1 9.5 Z", "!M11.3 7.8 A1.2 1.2 0 1 0 13.7 7.8 A1.2 1.2 0 1 0 11.3 7.8 Z", "!M15.1 10.3 A1.2 1.2 0 1 0 17.5 10.3 A1.2 1.2 0 1 0 15.1 10.3 Z") }
        val PaletteLeaf: ImageVector by lazy { glyph("PaletteLeaf", true, "M12 4 C17 4 20 7.5 20 11.5", "M20 11.5 C20 15 17.5 16 15 16", "M15 16 C13.5 16 13 17.5 13.8 19", "M13.8 19 C12.5 20.3 9 20.3 6.8 18", "M6.8 18 C4.6 15.8 4 10 6 7", "M6 7 C7.8 5 9.5 4 12 4", "!M7.1 9.5 A1.2 1.2 0 1 0 9.5 9.5 A1.2 1.2 0 1 0 7.1 9.5 Z", "!M11.3 7.8 A1.2 1.2 0 1 0 13.7 7.8 A1.2 1.2 0 1 0 11.3 7.8 Z", "!M15.1 10.3 A1.2 1.2 0 1 0 17.5 10.3 A1.2 1.2 0 1 0 15.1 10.3 Z") }
        val Pause: ImageVector by lazy { glyph("Pause", true, "M9 7 L9 17", "M15 7 L15 17") }
        val PauseCircle: ImageVector by lazy { glyph("PauseCircle", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9 7 L9 17", "M15 7 L15 17") }
        val Payments: ImageVector by lazy { glyph("Payments", true, "M6.5 6 L18 6 Q20.5 6 20.5 8.5 L20.5 16 Q20.5 18.5 18 18.5 L6.5 18.5 Q4 18.5 4 16 L4 8.5 Q4 6 6.5 6 Z", "M16.5 10.5 L20 10.5 L20 15 L16.5 15", "!M15.9 12.8 A1.1 1.1 0 1 0 18.1 12.8 A1.1 1.1 0 1 0 15.9 12.8 Z", "M6 6 L17 6") }
        val PencilLeaf: ImageVector by lazy { glyph("PencilLeaf", true, "M15.8 4.2 L19.8 8.2 L10 18 L5.2 19.6 L6.8 14.8 L15.8 4.2", "M13.8 6.2 L17.8 10.2") }
        val Person: ImageVector by lazy { glyph("Person", true, "M8.2 8.2 A3.8 3.8 0 1 0 15.8 8.2 A3.8 3.8 0 1 0 8.2 8.2 Z", "M5 20.5 Q5.8 15 12 15", "M12 15 Q18.2 15 19 20.5") }
        val PersonLeaf: ImageVector by lazy { glyph("PersonLeaf", true, "M8.2 8.2 A3.8 3.8 0 1 0 15.8 8.2 A3.8 3.8 0 1 0 8.2 8.2 Z", "M5 20.5 Q5.8 15 12 15", "M12 15 Q18.2 15 19 20.5", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val PhotoCamera: ImageVector by lazy { glyph("PhotoCamera", true, "M6 7.5 L18 7.5 Q20.5 7.5 20.5 10 L20.5 17 Q20.5 19.5 18 19.5 L6 19.5 Q3.5 19.5 3.5 17 L3.5 10 Q3.5 7.5 6 7.5 Z", "M8.5 7.5 L10 4.8 L14 4.8 L15.5 7.5", "M8.4 13.5 A3.6 3.6 0 1 0 15.6 13.5 A3.6 3.6 0 1 0 8.4 13.5 Z") }
        val PinLeaf: ImageVector by lazy { glyph("PinLeaf", true, "M14 3.8 L20.2 10 L16.8 13.4 L10.6 7.2 L14 3.8", "M12.8 12.2 L8.6 16.4", "M6.2 14 L10 17.8", "M8.6 16.4 L4.2 20.8") }
        val PlayArrow: ImageVector by lazy { glyph("PlayArrow", true, "M8.3 6.5 L17.5 12 L8.3 17.5 Z") }
        val PlayCircle: ImageVector by lazy { glyph("PlayCircle", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9.24 7.6 L16.6 12 L9.24 16.4 Z") }
        val Psychology: ImageVector by lazy { glyph("Psychology", true, "M12 5 C9 3.8 5.8 6 6.5 9.5", "M6.5 9.5 C4.2 11.5 5 15.5 8 16.5", "M8 16.5 C8.5 19.5 11 20.5 12 19", "M12 5 L12 19", "M12 5 C15 3.8 18.2 6 17.5 9.5", "M17.5 9.5 C19.8 11.5 19 15.5 16 16.5", "M16 16.5 C15.5 19.5 13 20.5 12 19") }
        val Public: ImageVector by lazy { glyph("Public", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 3.5 Q8.2 8 8.2 12", "M8.2 12 Q8.2 16 12 20.5", "M12 3.5 Q15.8 8 15.8 12", "M15.8 12 Q15.8 16 12 20.5", "M3.8 9.5 L20.2 9.5", "M3.8 14.5 L20.2 14.5") }
        val PushPin: ImageVector by lazy { glyph("PushPin", true, "M14 3.8 L20.2 10 L16.8 13.4 L10.6 7.2 L14 3.8", "M12.8 12.2 L8.6 16.4", "M6.2 14 L10 17.8", "M8.6 16.4 L4.2 20.8") }
        val RadioButtonUnchecked: ImageVector by lazy { glyph("RadioButtonUnchecked", true, "M4 12 A8 8 0 1 0 20 12 A8 8 0 1 0 4 12 Z") }
        val Refresh: ImageVector by lazy { glyph("Refresh", true, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val Remove: ImageVector by lazy { glyph("Remove", true, "M6 12 L18 12") }
        val RemoveDone: ImageVector by lazy { glyph("RemoveDone", true, "M3.5 11 A7.5 7.5 0 1 0 18.5 11 A7.5 7.5 0 1 0 3.5 11 Z", "M8.3 11.18 L10.1 12.98 L13.88 8.84", "M15.8 15.8 L20.3 20.3") }
        val Repeat: ImageVector by lazy { glyph("Repeat", true, "M5.61 9.67 A6.8 6.8 0 1 1 18.16 14.87", "M16.2 10.1 L19.7 9.14 L18.4 12.6", "M18.39 14.33 A6.8 6.8 0 1 1 5.84 9.13", "M7.8 13.9 L4.3 14.86 L5.6 11.4") }
        val Replay: ImageVector by lazy { glyph("Replay", true, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val RestartAlt: ImageVector by lazy { glyph("RestartAlt", true, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2", "!M10.6 12 A1.4 1.4 0 1 0 13.4 12 A1.4 1.4 0 1 0 10.6 12 Z") }
        val Restore: ImageVector by lazy { glyph("Restore", true, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val Schedule: ImageVector by lazy { glyph("Schedule", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14") }
        val School: ImageVector by lazy { glyph("School", true, "M12 6 L21 10.5 L12 15 L3 10.5 Z", "M7 12.8 Q7 17.5 12 17.5", "M12 17.5 Q17 17.5 17 12.8", "M21 10.5 L21 16") }
        val Search: ImageVector by lazy { glyph("Search", true, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3") }
        val SearchLeaf: ImageVector by lazy { glyph("SearchLeaf", true, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3", "M16.52 7.48 Q16.68 3.64 20.68 3.32", "M20.68 3.32 Q20.36 7.32 16.52 7.48", "M16.84 7.16 L20.2 3.8") }
        val SearchOff: ImageVector by lazy { glyph("SearchOff", true, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3", "M8.6 8.6 L13 13", "M13 8.6 L8.6 13") }
        val Security: ImageVector by lazy { glyph("Security", true, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5", "M9.45 11.97 L11.15 13.67 L14.72 9.76") }
        val SelectAll: ImageVector by lazy { glyph("SelectAll", true, "M8.5 5 L5 5 L5 8.5", "M15.5 5 L19 5 L19 8.5", "M19 15.5 L19 19 L15.5 19", "M8.5 19 L5 19 L5 15.5", "M9.15 12.19 L11.05 14.09 L15.04 9.72") }
        val SelectLeaf: ImageVector by lazy { glyph("SelectLeaf", true, "M8.5 5 L5 5 L5 8.5", "M15.5 5 L19 5 L19 8.5", "M19 15.5 L19 19 L15.5 19", "M8.5 19 L5 19 L5 15.5", "M9.15 12.19 L11.05 14.09 L15.04 9.72") }
        val SelfImprovement: ImageVector by lazy { glyph("SelfImprovement", true, "M9.4 5.6 A2.6 2.6 0 1 0 14.6 5.6 A2.6 2.6 0 1 0 9.4 5.6 Z", "M12 9 Q8.5 11 6.5 14.5", "M12 9 Q15.5 11 17.5 14.5", "M4.5 19.5 Q8 16.8 12 16.8", "M12 16.8 Q16 16.8 19.5 19.5", "M12 9 L12 16.8") }
        val Send: ImageVector by lazy { glyph("Send", true, "M20.5 4 L10.5 14", "M20.5 4 L14.5 20 L10.5 14 L4 10.5 L20.5 4") }
        val Settings: ImageVector by lazy { glyph("Settings", true, "M7.6 12 A4.4 4.4 0 1 0 16.4 12 A4.4 4.4 0 1 0 7.6 12 Z", "!M10.7 12 A1.3 1.3 0 1 0 13.3 12 A1.3 1.3 0 1 0 10.7 12 Z", "M17.8 12 L20.2 12", "M16.1 16.1 L17.8 17.8", "M12 17.8 L12 20.2", "M7.9 16.1 L6.2 17.8", "M6.2 12 L3.8 12", "M7.9 7.9 L6.2 6.2", "M12 6.2 L12 3.8", "M16.1 7.9 L17.8 6.2") }
        val SettingsBackupRestore: ImageVector by lazy { glyph("SettingsBackupRestore", true, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val SettingsVoice: ImageVector by lazy { glyph("SettingsVoice", true, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5", "M19 8.5 Q20.6 12 19 15.5") }
        val Share: ImageVector by lazy { glyph("Share", true, "M3.7 12 A2.8 2.8 0 1 0 9.3 12 A2.8 2.8 0 1 0 3.7 12 Z", "M14.7 5.8 A2.8 2.8 0 1 0 20.3 5.8 A2.8 2.8 0 1 0 14.7 5.8 Z", "M14.7 18.2 A2.8 2.8 0 1 0 20.3 18.2 A2.8 2.8 0 1 0 14.7 18.2 Z", "M9 10.6 L15 7.2", "M9 13.4 L15 16.8") }
        val ShareLeaf: ImageVector by lazy { glyph("ShareLeaf", true, "M3.7 12 A2.8 2.8 0 1 0 9.3 12 A2.8 2.8 0 1 0 3.7 12 Z", "M14.7 5.8 A2.8 2.8 0 1 0 20.3 5.8 A2.8 2.8 0 1 0 14.7 5.8 Z", "M14.7 18.2 A2.8 2.8 0 1 0 20.3 18.2 A2.8 2.8 0 1 0 14.7 18.2 Z", "M9 10.6 L15 7.2", "M9 13.4 L15 16.8") }
        val Shield: ImageVector by lazy { glyph("Shield", true, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5") }
        val ShieldLeaf: ImageVector by lazy { glyph("ShieldLeaf", true, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5", "M8.75 15.05 Q9 9.05 15.25 8.55", "M15.25 8.55 Q14.75 14.8 8.75 15.05", "M9.25 14.55 L14.5 9.3") }
        val ShoppingBag: ImageVector by lazy { glyph("ShoppingBag", true, "M5.5 8 L18.5 8 L17.6 20.5 L6.4 20.5 L5.5 8", "M9 8 Q9 4.2 12 4.2", "M12 4.2 Q15 4.2 15 8") }
        val ShoppingCart: ImageVector by lazy { glyph("ShoppingCart", true, "M3 4.5 L5.6 4.5 L8 15.5 L18.5 15.5 L20.5 8 L6.8 8", "!M8.2 19.5 A1.3 1.3 0 1 0 10.8 19.5 A1.3 1.3 0 1 0 8.2 19.5 Z", "!M16.2 19.5 A1.3 1.3 0 1 0 18.8 19.5 A1.3 1.3 0 1 0 16.2 19.5 Z") }
        val SkipNext: ImageVector by lazy { glyph("SkipNext", true, "M6.51 6.78 L15.25 12 L6.51 17.23 Z", "M17.5 6.5 L17.5 17.5") }
        val Sort: ImageVector by lazy { glyph("Sort", true, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
        val SortLeaf: ImageVector by lazy { glyph("SortLeaf", true, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
        val Spa: ImageVector by lazy { glyph("Spa", true, "M12 19 Q7.5 15.5 7.8 9.5", "M7.8 9.5 Q10.5 11 12 13.5", "M12 13.5 Q13.5 11 16.2 9.5", "M16.2 9.5 Q16.5 15.5 12 19", "M4.5 13.5 Q5 18 9 19.6", "M19.5 13.5 Q19 18 15 19.6") }
        val SpaLeaf: ImageVector by lazy { glyph("SpaLeaf", true, "M12 19 Q7.5 15.5 7.8 9.5", "M7.8 9.5 Q10.5 11 12 13.5", "M12 13.5 Q13.5 11 16.2 9.5", "M16.2 9.5 Q16.5 15.5 12 19", "M4.5 13.5 Q5 18 9 19.6", "M19.5 13.5 Q19 18 15 19.6") }
        val SparkleLeaf: ImageVector by lazy { glyph("SparkleLeaf", true, "M10.5 5.3 Q11.86 10.14 16.7 11.5", "M16.7 11.5 Q11.86 12.86 10.5 17.7", "M10.5 17.7 Q9.14 12.86 4.3 11.5", "M4.3 11.5 Q9.14 10.14 10.5 5.3", "M15.6 20.2 Q15.8 15.4 20.8 15", "M20.8 15 Q20.4 20 15.6 20.2", "M16 19.8 L20.2 15.6") }
        val Star: ImageVector by lazy { glyph("Star", true, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z") }
        val StarLeaf: ImageVector by lazy { glyph("StarLeaf", true, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val StarOutline: ImageVector by lazy { glyph("StarOutline", true, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z") }
        val Stop: ImageVector by lazy { glyph("Stop", true, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z") }
        val StopCircle: ImageVector by lazy { glyph("StopCircle", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10.2 9 L13.8 9 Q15 9 15 10.2 L15 13.8 Q15 15 13.8 15 L10.2 15 Q9 15 9 13.8 L9 10.2 Q9 9 10.2 9 Z") }
        val Storage: ImageVector by lazy { glyph("Storage", true, "M5 6 Q5 3.8 12 3.8", "M12 3.8 Q19 3.8 19 6", "M19 6 L19 18", "M19 18 Q19 20.2 12 20.2", "M12 20.2 Q5 20.2 5 18", "M5 18 L5 6", "M5 12 Q5 14.2 12 14.2", "M12 14.2 Q19 14.2 19 12") }
        val SunLeaf: ImageVector by lazy { glyph("SunLeaf", true, "M7.2 12 A3.8 3.8 0 1 0 14.8 12 A3.8 3.8 0 1 0 7.2 12 Z", "M16.17 14.14 L17.84 14.83", "M13.14 17.17 L13.83 18.84", "M8.86 17.17 L8.17 18.84", "M5.83 14.14 L4.16 14.83", "M5.83 9.86 L4.16 9.17", "M8.86 6.83 L8.17 5.16", "M13.14 6.83 L13.83 5.16", "M16.17 9.86 L17.84 9.17", "M16.06 7.94 Q16.24 3.62 20.74 3.26", "M20.74 3.26 Q20.38 7.76 16.06 7.94", "M16.42 7.58 L20.2 3.8") }
        val SwapVert: ImageVector by lazy { glyph("SwapVert", true, "M8.5 5 L8.5 17", "M5.8 8 L8.5 5 L11.2 8", "M15.5 19 L15.5 7", "M12.8 16 L15.5 19 L18.2 16") }
        val SystemUpdate: ImageVector by lazy { glyph("SystemUpdate", true, "M9.5 3.5 L14.5 3.5 Q17 3.5 17 6 L17 18 Q17 20.5 14.5 20.5 L9.5 20.5 Q7 20.5 7 18 L7 6 Q7 3.5 9.5 3.5 Z", "M10.5 17.8 L13.5 17.8", "M12 14 L12 7.5", "M9.2 10 L12 7.2 L14.8 10") }
        val TagLeaf: ImageVector by lazy { glyph("TagLeaf", true, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
        val TaskAlt: ImageVector by lazy { glyph("TaskAlt", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M8.85 12.21 L10.95 14.31 L15.36 9.48") }
        val Timer: ImageVector by lazy { glyph("Timer", true, "M5 13.5 A7 7 0 1 0 19 13.5 A7 7 0 1 0 5 13.5 Z", "M12 10 L12 13.5 L15 15.5", "M9.5 3.5 L14.5 3.5", "M12 3.5 L12 6.5") }
        val TimerLeaf: ImageVector by lazy { glyph("TimerLeaf", true, "M5 13.5 A7 7 0 1 0 19 13.5 A7 7 0 1 0 5 13.5 Z", "M12 10 L12 13.5 L15 15.5", "M9.5 3.5 L14.5 3.5", "M12 3.5 L12 6.5", "M16.72 7.48 Q16.88 3.64 20.88 3.32", "M20.88 3.32 Q20.56 7.32 16.72 7.48", "M17.04 7.16 L20.4 3.8") }
        val Today: ImageVector by lazy { glyph("Today", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M10.4 15.2 A1.6 1.6 0 1 0 13.6 15.2 A1.6 1.6 0 1 0 10.4 15.2 Z") }
        val TrashLeaf: ImageVector by lazy { glyph("TrashLeaf", true, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val TrendingUp: ImageVector by lazy { glyph("TrendingUp", true, "M4 16.5 L9.5 11 L13.5 13.5 L19 7", "M14.5 6.8 L19.2 6.8 L19.2 11.5") }
        val Tune: ImageVector by lazy { glyph("Tune", true, "M5 7 L19 7", "M12.8 7 A2.2 2.2 0 1 0 17.2 7 A2.2 2.2 0 1 0 12.8 7 Z", "M5 12 L19 12", "M6.3 12 A2.2 2.2 0 1 0 10.7 12 A2.2 2.2 0 1 0 6.3 12 Z", "M5 17 L19 17", "M10.8 17 A2.2 2.2 0 1 0 15.2 17 A2.2 2.2 0 1 0 10.8 17 Z") }
        val TuneLeaf: ImageVector by lazy { glyph("TuneLeaf", true, "M5 7 L19 7", "M12.8 7 A2.2 2.2 0 1 0 17.2 7 A2.2 2.2 0 1 0 12.8 7 Z", "M5 12 L19 12", "M6.3 12 A2.2 2.2 0 1 0 10.7 12 A2.2 2.2 0 1 0 6.3 12 Z", "M5 17 L19 17", "M10.8 17 A2.2 2.2 0 1 0 15.2 17 A2.2 2.2 0 1 0 10.8 17 Z") }
        val Unarchive: ImageVector by lazy { glyph("Unarchive", true, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5", "M12 19.5 L12 5.5", "M6.5 10.5 L12 4.8 L17.5 10.5") }
        val Upcoming: ImageVector by lazy { glyph("Upcoming", true, "M8 18.93 A8 8 0 1 1 16 18.93", "M17.5 5.5 L18.8 9.5 L14.8 8.8", "M12 8 L12 12 L15 14") }
        val Update: ImageVector by lazy { glyph("Update", true, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14", "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val ViewAgenda: ImageVector by lazy { glyph("ViewAgenda", true, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M8.5 4 L8.5 20.5", "M11.5 8.5 L16.5 8.5", "M11.5 12.5 L16.5 12.5", "M11.5 16.5 L14.5 16.5") }
        val Visibility: ImageVector by lazy { glyph("Visibility", true, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z") }
        val VisibilityOff: ImageVector by lazy { glyph("VisibilityOff", true, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z", "M4.5 19.5 L19.5 4.5") }
        val VolumeLeaf: ImageVector by lazy { glyph("VolumeLeaf", true, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
        val VolumeUp: ImageVector by lazy { glyph("VolumeUp", true, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
        val WalletLeaf: ImageVector by lazy { glyph("WalletLeaf", true, "M6.5 6 L18 6 Q20.5 6 20.5 8.5 L20.5 16 Q20.5 18.5 18 18.5 L6.5 18.5 Q4 18.5 4 16 L4 8.5 Q4 6 6.5 6 Z", "M16.5 10.5 L20 10.5 L20 15 L16.5 15", "!M15.9 12.8 A1.1 1.1 0 1 0 18.1 12.8 A1.1 1.1 0 1 0 15.9 12.8 Z", "M6 6 L17 6") }
        val Wallpaper: ImageVector by lazy { glyph("Wallpaper", true, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M7.5 9.5 A1.7 1.7 0 1 0 10.9 9.5 A1.7 1.7 0 1 0 7.5 9.5 Z", "M5.2 17.5 L10.5 12.5 L13.8 15.5 L16 13.5 L18.8 16.5") }
        val WarningAmber: ImageVector by lazy { glyph("WarningAmber", true, "M12 4.5 L20.5 19.5 L3.5 19.5 L12 4.5", "M12 10 L12 14.5", "!M10.9 17.2 A1.1 1.1 0 1 0 13.1 17.2 A1.1 1.1 0 1 0 10.9 17.2 Z") }
        val WbSunny: ImageVector by lazy { glyph("WbSunny", true, "M7.8 12 A4.2 4.2 0 1 0 16.2 12 A4.2 4.2 0 1 0 7.8 12 Z", "M17.54 14.3 L19.21 14.98", "M14.3 17.54 L14.98 19.21", "M9.7 17.54 L9.02 19.21", "M6.46 14.3 L4.79 14.98", "M6.46 9.7 L4.79 9.02", "M9.7 6.46 L9.02 4.79", "M14.3 6.46 L14.98 4.79", "M17.54 9.7 L19.21 9.02") }
        val WbTwilight: ImageVector by lazy { glyph("WbTwilight", true, "M6.5 15 A5.5 5.5 0 0 1 17.5 15", "M3.5 15 L20.5 15", "M5.5 18.8 L18.5 18.8", "M12 5 L12 7.2", "M5.8 7.8 L7.4 9.4", "M18.2 7.8 L16.6 9.4") }
        val WeekLeaf: ImageVector by lazy { glyph("WeekLeaf", true, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M4 14.5 L20 14.5", "M9.3 10 L9.3 20.5", "M14.7 10 L14.7 20.5") }
        val Widgets: ImageVector by lazy { glyph("Widgets", true, "M6.5 4.5 L9.5 4.5 Q11.5 4.5 11.5 6.5 L11.5 12.5 Q11.5 14.5 9.5 14.5 L6.5 14.5 Q4.5 14.5 4.5 12.5 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M15.5 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 8.5 Q19.5 10.5 17.5 10.5 L15.5 10.5 Q13.5 10.5 13.5 8.5 L13.5 6.5 Q13.5 4.5 15.5 4.5 Z", "M15.5 12.5 L17.5 12.5 Q19.5 12.5 19.5 14.5 L19.5 17.5 Q19.5 19.5 17.5 19.5 L15.5 19.5 Q13.5 19.5 13.5 17.5 L13.5 14.5 Q13.5 12.5 15.5 12.5 Z", "M6 16.5 L10 16.5 Q11.5 16.5 11.5 18 L11.5 18.5 Q11.5 20 10 20 L6 20 Q4.5 20 4.5 18.5 L4.5 18 Q4.5 16.5 6 16.5 Z") }
        val WidgetsLeaf: ImageVector by lazy { glyph("WidgetsLeaf", true, "M6.5 4.5 L9.5 4.5 Q11.5 4.5 11.5 6.5 L11.5 12.5 Q11.5 14.5 9.5 14.5 L6.5 14.5 Q4.5 14.5 4.5 12.5 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M15.5 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 8.5 Q19.5 10.5 17.5 10.5 L15.5 10.5 Q13.5 10.5 13.5 8.5 L13.5 6.5 Q13.5 4.5 15.5 4.5 Z", "M15.5 12.5 L17.5 12.5 Q19.5 12.5 19.5 14.5 L19.5 17.5 Q19.5 19.5 17.5 19.5 L15.5 19.5 Q13.5 19.5 13.5 17.5 L13.5 14.5 Q13.5 12.5 15.5 12.5 Z", "M6 16.5 L10 16.5 Q11.5 16.5 11.5 18 L11.5 18.5 Q11.5 20 10 20 L6 20 Q4.5 20 4.5 18.5 L4.5 18 Q4.5 16.5 6 16.5 Z") }
        val WrenchLeaf: ImageVector by lazy { glyph("WrenchLeaf", true, "M13.16 4.43 A4.6 4.6 0 1 1 15.4 12.78", "M18.6 11.6 L9.8 20.4", "M9.8 20.4 Q7.2 21.2 5.6 19.6", "M5.6 19.6 Q5 17 7 15.4", "M7 15.4 L12.2 10.2", "M15.8 8.2 L19.8 4.2") }
    }

    object Outlined {
        val AccessAlarm: ImageVector by lazy { glyph("AccessAlarm", false, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4") }
        val Add: ImageVector by lazy { glyph("Add", false, "M6.5 12 L17.5 12", "M12 6.5 L12 17.5") }
        val AddToHomeScreen: ImageVector by lazy { glyph("AddToHomeScreen", false, "M9.5 3.5 L14.5 3.5 Q17 3.5 17 6 L17 18 Q17 20.5 14.5 20.5 L9.5 20.5 Q7 20.5 7 18 L7 6 Q7 3.5 9.5 3.5 Z", "M10.5 17.8 L13.5 17.8", "M9.8 10 L14.2 10", "M12 7.8 L12 12.2") }
        val Alarm: ImageVector by lazy { glyph("Alarm", false, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4") }
        val AlarmAdd: ImageVector by lazy { glyph("AlarmAdd", false, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4", "M16.3 18.3 L20.3 18.3", "M18.3 16.3 L18.3 20.3") }
        val AlarmOff: ImageVector by lazy { glyph("AlarmOff", false, "M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z", "M12 9.5 L12 13 L14.8 14.6", "M5.2 4.2 L3.4 6.4", "M18.8 4.2 L20.6 6.4", "M4.5 19.5 L19.5 4.5") }
        val Archive: ImageVector by lazy { glyph("Archive", false, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5") }
        val ArchiveLeaf: ImageVector by lazy { glyph("ArchiveLeaf", false, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5") }
        val ArrowBack: ImageVector by lazy { glyph("ArrowBack", false, "M19.5 12 L5 12", "M10.5 6.5 L4.8 12 L10.5 17.5") }
        val ArrowDownward: ImageVector by lazy { glyph("ArrowDownward", false, "M12 4.5 L12 18.5", "M6.5 13.5 L12 19.2 L17.5 13.5") }
        val ArrowUpward: ImageVector by lazy { glyph("ArrowUpward", false, "M12 19.5 L12 5.5", "M6.5 10.5 L12 4.8 L17.5 10.5") }
        val Assessment: ImageVector by lazy { glyph("Assessment", false, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M8.5 12 L9.5 12 Q10.5 12 10.5 13 L10.5 18.5 Q10.5 19.5 9.5 19.5 L8.5 19.5 Q7.5 19.5 7.5 18.5 L7.5 13 Q7.5 12 8.5 12 Z", "M13 8 L14 8 Q15 8 15 9 L15 18.5 Q15 19.5 14 19.5 L13 19.5 Q12 19.5 12 18.5 L12 9 Q12 8 13 8 Z", "M17.5 5 L18.5 5 Q19.5 5 19.5 6 L19.5 18.5 Q19.5 19.5 18.5 19.5 L17.5 19.5 Q16.5 19.5 16.5 18.5 L16.5 6 Q16.5 5 17.5 5 Z") }
        val AutoAwesome: ImageVector by lazy { glyph("AutoAwesome", false, "M11 4.2 Q12.5 9.5 17.8 11", "M17.8 11 Q12.5 12.5 11 17.8", "M11 17.8 Q9.5 12.5 4.2 11", "M4.2 11 Q9.5 9.5 11 4.2", "M18.6 15.2 Q19.17 17.23 21.2 17.8", "M21.2 17.8 Q19.17 18.37 18.6 20.4", "M18.6 20.4 Q18.03 18.37 16 17.8", "M16 17.8 Q18.03 17.23 18.6 15.2") }
        val BackupLeaf: ImageVector by lazy { glyph("BackupLeaf", false, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val BatteryLeaf: ImageVector by lazy { glyph("BatteryLeaf", false, "M5.5 8.5 L16.5 8.5 Q18.5 8.5 18.5 10.5 L18.5 14 Q18.5 16 16.5 16 L5.5 16 Q3.5 16 3.5 14 L3.5 10.5 Q3.5 8.5 5.5 8.5 Z", "M21 11 L21 13.5", "M11.5 9.8 L9 12.8 L11.8 12.8 L10.3 15.2") }
        val BatterySaver: ImageVector by lazy { glyph("BatterySaver", false, "M5.5 8.5 L16.5 8.5 Q18.5 8.5 18.5 10.5 L18.5 14 Q18.5 16 16.5 16 L5.5 16 Q3.5 16 3.5 14 L3.5 10.5 Q3.5 8.5 5.5 8.5 Z", "M21 11 L21 13.5", "M11.5 9.8 L9 12.8 L11.8 12.8 L10.3 15.2") }
        val Bedtime: ImageVector by lazy { glyph("Bedtime", false, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "M18.3 3.6 Q18.78 5.32 20.5 5.8", "M20.5 5.8 Q18.78 6.28 18.3 8", "M18.3 8 Q17.82 6.28 16.1 5.8", "M16.1 5.8 Q17.82 5.32 18.3 3.6") }
        val BellLeaf: ImageVector by lazy { glyph("BellLeaf", false, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val BookLeaf: ImageVector by lazy { glyph("BookLeaf", false, "M6 4.5 L17 4.5 L17 19.5 L6 19.5 L6 4.5", "M9.5 4.5 L9.5 19.5", "M12.5 8.5 L15 8.5", "M12.5 12 L15 12", "M15.72 8.08 Q15.88 4.24 19.88 3.92", "M19.88 3.92 Q19.56 7.92 15.72 8.08", "M16.04 7.76 L19.4 4.4") }
        val BrainLeaf: ImageVector by lazy { glyph("BrainLeaf", false, "M12 5 C9 3.8 5.8 6 6.5 9.5", "M6.5 9.5 C4.2 11.5 5 15.5 8 16.5", "M8 16.5 C8.5 19.5 11 20.5 12 19", "M12 5 L12 19", "M12 5 C15 3.8 18.2 6 17.5 9.5", "M17.5 9.5 C19.8 11.5 19 15.5 16 16.5", "M16 16.5 C15.5 19.5 13 20.5 12 19") }
        val BugLeaf: ImageVector by lazy { glyph("BugLeaf", false, "M8 10 Q8 5.5 12 5.5", "M12 5.5 Q16 5.5 16 10", "M11.5 10 L12.5 10 Q16.5 10 16.5 14 L16.5 15.5 Q16.5 19.5 12.5 19.5 L11.5 19.5 Q7.5 19.5 7.5 15.5 L7.5 14 Q7.5 10 11.5 10 Z", "M12 10 L12 19.5", "M7.8 13 L4.5 11.5", "M7.8 16.5 L4.5 18", "M16.2 13 L19.5 11.5", "M16.2 16.5 L19.5 18", "M9.5 5.8 L7.5 3.8", "M14.5 5.8 L16.5 3.8") }
        val BugReport: ImageVector by lazy { glyph("BugReport", false, "M8 10 Q8 5.5 12 5.5", "M12 5.5 Q16 5.5 16 10", "M11.5 10 L12.5 10 Q16.5 10 16.5 14 L16.5 15.5 Q16.5 19.5 12.5 19.5 L11.5 19.5 Q7.5 19.5 7.5 15.5 L7.5 14 Q7.5 10 11.5 10 Z", "M12 10 L12 19.5", "M7.8 13 L4.5 11.5", "M7.8 16.5 L4.5 18", "M16.2 13 L19.5 11.5", "M16.2 16.5 L19.5 18", "M9.5 5.8 L7.5 3.8", "M14.5 5.8 L16.5 3.8") }
        val Build: ImageVector by lazy { glyph("Build", false, "M13.16 4.43 A4.6 4.6 0 1 1 15.4 12.78", "M18.6 11.6 L9.8 20.4", "M9.8 20.4 Q7.2 21.2 5.6 19.6", "M5.6 19.6 Q5 17 7 15.4", "M7 15.4 L12.2 10.2", "M15.8 8.2 L19.8 4.2") }
        val BulbLeaf: ImageVector by lazy { glyph("BulbLeaf", false, "M12 3.8 C16 3.8 18.5 6.8 18.5 10", "M18.5 10 C18.5 13.5 15.5 14.5 15 17", "M9 17 L15 17", "M9.8 20 L14.2 20", "M9 17 Q8.5 14.5 5.5 10", "M5.5 10 C5.5 6.8 8 3.8 12 3.8", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val CalendarLeaf: ImageVector by lazy { glyph("CalendarLeaf", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.01 18.29 Q9.24 12.77 14.99 12.31", "M14.99 12.31 Q14.53 18.06 9.01 18.29", "M9.47 17.83 L14.3 13") }
        val CalendarMonth: ImageVector by lazy { glyph("CalendarMonth", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.2 13.2 A1 1 0 1 0 9.2 13.2 A1 1 0 1 0 7.2 13.2 Z", "!M7.2 16.8 A1 1 0 1 0 9.2 16.8 A1 1 0 1 0 7.2 16.8 Z", "!M11 13.2 A1 1 0 1 0 13 13.2 A1 1 0 1 0 11 13.2 Z", "!M11 16.8 A1 1 0 1 0 13 16.8 A1 1 0 1 0 11 16.8 Z", "!M14.8 13.2 A1 1 0 1 0 16.8 13.2 A1 1 0 1 0 14.8 13.2 Z", "!M14.8 16.8 A1 1 0 1 0 16.8 16.8 A1 1 0 1 0 14.8 16.8 Z") }
        val CalendarToday: ImageVector by lazy { glyph("CalendarToday", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M10.4 15.2 A1.6 1.6 0 1 0 13.6 15.2 A1.6 1.6 0 1 0 10.4 15.2 Z") }
        val CalendarViewMonth: ImageVector by lazy { glyph("CalendarViewMonth", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.2 13.2 A1 1 0 1 0 9.2 13.2 A1 1 0 1 0 7.2 13.2 Z", "!M7.2 16.8 A1 1 0 1 0 9.2 16.8 A1 1 0 1 0 7.2 16.8 Z", "!M11 13.2 A1 1 0 1 0 13 13.2 A1 1 0 1 0 11 13.2 Z", "!M11 16.8 A1 1 0 1 0 13 16.8 A1 1 0 1 0 11 16.8 Z", "!M14.8 13.2 A1 1 0 1 0 16.8 13.2 A1 1 0 1 0 14.8 13.2 Z", "!M14.8 16.8 A1 1 0 1 0 16.8 16.8 A1 1 0 1 0 14.8 16.8 Z") }
        val CalendarViewWeek: ImageVector by lazy { glyph("CalendarViewWeek", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M4 14.5 L20 14.5", "M9.3 10 L9.3 20.5", "M14.7 10 L14.7 20.5") }
        val CameraLeaf: ImageVector by lazy { glyph("CameraLeaf", false, "M6 7.5 L18 7.5 Q20.5 7.5 20.5 10 L20.5 17 Q20.5 19.5 18 19.5 L6 19.5 Q3.5 19.5 3.5 17 L3.5 10 Q3.5 7.5 6 7.5 Z", "M8.5 7.5 L10 4.8 L14 4.8 L15.5 7.5", "M8.4 13.5 A3.6 3.6 0 1 0 15.6 13.5 A3.6 3.6 0 1 0 8.4 13.5 Z") }
        val CapLeaf: ImageVector by lazy { glyph("CapLeaf", false, "M12 6 L21 10.5 L12 15 L3 10.5 Z", "M7 12.8 Q7 17.5 12 17.5", "M12 17.5 Q17 17.5 17 12.8", "M21 10.5 L21 16", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val CartLeaf: ImageVector by lazy { glyph("CartLeaf", false, "M3 4.5 L5.6 4.5 L8 15.5 L18.5 15.5 L20.5 8 L6.8 8", "!M8.2 19.5 A1.3 1.3 0 1 0 10.8 19.5 A1.3 1.3 0 1 0 8.2 19.5 Z", "!M16.2 19.5 A1.3 1.3 0 1 0 18.8 19.5 A1.3 1.3 0 1 0 16.2 19.5 Z", "M16.39 7.41 Q16.56 3.33 20.81 2.99", "M20.81 2.99 Q20.47 7.24 16.39 7.41", "M16.73 7.07 L20.3 3.5") }
        val ChartLeaf: ImageVector by lazy { glyph("ChartLeaf", false, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M7.5 15 L11 10.5 L14 12.5 L18 6.5", "!M16.8 6.5 A1.2 1.2 0 1 0 19.2 6.5 A1.2 1.2 0 1 0 16.8 6.5 Z", "M16.32 7.68 Q16.48 3.84 20.48 3.52", "M20.48 3.52 Q20.16 7.52 16.32 7.68", "M16.64 7.36 L20 4") }
        val Chat: ImageVector by lazy { glyph("Chat", false, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
        val ChatLeaf: ImageVector by lazy { glyph("ChatLeaf", false, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
        val Check: ImageVector by lazy { glyph("Check", false, "M7.35 12.31 L10.45 15.41 L16.96 8.28") }
        val CheckCircle: ImageVector by lazy { glyph("CheckCircle", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M8.85 12.21 L10.95 14.31 L15.36 9.48") }
        val Checklist: ImageVector by lazy { glyph("Checklist", false, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M6.95 9.15 L8.45 10.65 L11.6 7.2", "M13.5 9 L17 9", "M6.95 14.95 L8.45 16.45 L11.6 13", "M13.5 14.8 L17 14.8") }
        val ChecklistLeaf: ImageVector by lazy { glyph("ChecklistLeaf", false, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M6.95 9.15 L8.45 10.65 L11.6 7.2", "M13.5 9 L17 9", "M6.95 14.95 L8.45 16.45 L11.6 13", "M13.5 14.8 L17 14.8", "M16.39 7.61 Q16.56 3.53 20.81 3.19", "M20.81 3.19 Q20.47 7.44 16.39 7.61", "M16.73 7.27 L20.3 3.7") }
        val ChipLeaf: ImageVector by lazy { glyph("ChipLeaf", false, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z", "M11.2 10.2 L12.8 10.2 Q13.8 10.2 13.8 11.2 L13.8 12.8 Q13.8 13.8 12.8 13.8 L11.2 13.8 Q10.2 13.8 10.2 12.8 L10.2 11.2 Q10.2 10.2 11.2 10.2 Z", "M9.5 7 L9.5 4", "M9.5 17 L9.5 20", "M7 9.5 L4 9.5", "M17 9.5 L20 9.5", "M12 7 L12 4", "M12 17 L12 20", "M7 12 L4 12", "M17 12 L20 12", "M14.5 7 L14.5 4", "M14.5 17 L14.5 20", "M7 14.5 L4 14.5", "M17 14.5 L20 14.5") }
        val ClockLeaf: ImageVector by lazy { glyph("ClockLeaf", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14", "M16.39 7.81 Q16.56 3.73 20.81 3.39", "M20.81 3.39 Q20.47 7.64 16.39 7.81", "M16.73 7.47 L20.3 3.9") }
        val Close: ImageVector by lazy { glyph("Close", false, "M7.4 7.4 L16.6 16.6", "M16.6 7.4 L7.4 16.6") }
        val CloudLeaf: ImageVector by lazy { glyph("CloudLeaf", false, "M7 18.5 Q3.8 18.2 4.2 14.8", "M4.2 14.8 Q4.6 11.6 8 11.2", "M9 6.8 Q14.8 6.2 16.4 10.4", "M20 10.8 Q20.6 15 18.6 17.4", "M17.6 18.5 Q15 18.5 12 18.5", "M12 18.5 L7 18.5", "M16.19 8.21 Q16.36 4.13 20.61 3.79", "M20.61 3.79 Q20.27 8.04 16.19 8.21", "M16.53 7.87 L20.1 4.3") }
        val CloudUpload: ImageVector by lazy { glyph("CloudUpload", false, "M7 18.5 Q3.8 18.2 4.2 14.8", "M4.2 14.8 Q4.6 11.6 8 11.2", "M9 6.8 Q14.8 6.2 16.4 10.4", "M20 10.8 Q20.6 15 18.6 17.4", "M17.6 18.5 Q15 18.5 12 18.5", "M12 18.5 L7 18.5", "M12 15.5 L12 5", "M7 9.5 L12 4.8 L17 9.5", "M5 19.5 L19 19.5") }
        val Code: ImageVector by lazy { glyph("Code", false, "M8.5 7 L4.5 12 L8.5 17", "M15.5 7 L19.5 12 L15.5 17", "M13.5 5 L10.5 19") }
        val CodeLeaf: ImageVector by lazy { glyph("CodeLeaf", false, "M8.5 7 L4.5 12 L8.5 17", "M15.5 7 L19.5 12 L15.5 17", "M13.5 5 L10.5 19") }
        val CoinLeaf: ImageVector by lazy { glyph("CoinLeaf", false, "M3.9 9 A4.6 4.6 0 1 0 13.1 9 A4.6 4.6 0 1 0 3.9 9 Z", "M15.5 7.5 L19 7.5", "M17.2 5.2 L19.5 7.5 L17.2 9.8", "M10.9 15.5 A4.6 4.6 0 1 0 20.1 15.5 A4.6 4.6 0 1 0 10.9 15.5 Z", "M8.5 17 L5 17", "M6.8 14.7 L4.5 17 L6.8 19.3") }
        val ContentCopy: ImageVector by lazy { glyph("ContentCopy", false, "M10.5 8.5 L18 8.5 Q20 8.5 20 10.5 L20 18.5 Q20 20.5 18 20.5 L10.5 20.5 Q8.5 20.5 8.5 18.5 L8.5 10.5 Q8.5 8.5 10.5 8.5 Z", "M15.5 8.5 L15.5 5.5 L6.5 5.5 L6.5 15.5 L8.5 15.5") }
        val Contrast: ImageVector by lazy { glyph("Contrast", false, "M4 12 A8 8 0 1 0 20 12 A8 8 0 1 0 4 12 Z", "M12 4 C16.5 6 16.5 18 12 20", "!M14.6 9 A1.2 1.2 0 1 0 17 9 A1.2 1.2 0 1 0 14.6 9 Z", "!M14.6 15 A1.2 1.2 0 1 0 17 15 A1.2 1.2 0 1 0 14.6 15 Z") }
        val CopyLeaf: ImageVector by lazy { glyph("CopyLeaf", false, "M10.5 8.5 L18 8.5 Q20 8.5 20 10.5 L20 18.5 Q20 20.5 18 20.5 L10.5 20.5 Q8.5 20.5 8.5 18.5 L8.5 10.5 Q8.5 8.5 10.5 8.5 Z", "M15.5 8.5 L15.5 5.5 L6.5 5.5 L6.5 15.5 L8.5 15.5") }
        val CurrencyExchange: ImageVector by lazy { glyph("CurrencyExchange", false, "M3.9 9 A4.6 4.6 0 1 0 13.1 9 A4.6 4.6 0 1 0 3.9 9 Z", "M15.5 7.5 L19 7.5", "M17.2 5.2 L19.5 7.5 L17.2 9.8", "M10.9 15.5 A4.6 4.6 0 1 0 20.1 15.5 A4.6 4.6 0 1 0 10.9 15.5 Z", "M8.5 17 L5 17", "M6.8 14.7 L4.5 17 L6.8 19.3") }
        val DarkMode: ImageVector by lazy { glyph("DarkMode", false, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5") }
        val DataUsage: ImageVector by lazy { glyph("DataUsage", false, "M4 14 A8 8 0 0 1 20 14", "M12 14 L16.5 8.5", "!M10.7 14 A1.3 1.3 0 1 0 13.3 14 A1.3 1.3 0 1 0 10.7 14 Z", "M5.5 18.5 L18.5 18.5") }
        val DatabaseLeaf: ImageVector by lazy { glyph("DatabaseLeaf", false, "M5 6 Q5 3.8 12 3.8", "M12 3.8 Q19 3.8 19 6", "M19 6 L19 18", "M19 18 Q19 20.2 12 20.2", "M12 20.2 Q5 20.2 5 18", "M5 18 L5 6", "M5 12 Q5 14.2 12 14.2", "M12 14.2 Q19 14.2 19 12") }
        val DateRange: ImageVector by lazy { glyph("DateRange", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M7.1 14 A1.1 1.1 0 1 0 9.3 14 A1.1 1.1 0 1 0 7.1 14 Z", "!M10.9 14 A1.1 1.1 0 1 0 13.1 14 A1.1 1.1 0 1 0 10.9 14 Z", "!M14.7 14 A1.1 1.1 0 1 0 16.9 14 A1.1 1.1 0 1 0 14.7 14 Z", "!M7.1 17.2 A1.1 1.1 0 1 0 9.3 17.2 A1.1 1.1 0 1 0 7.1 17.2 Z", "!M10.9 17.2 A1.1 1.1 0 1 0 13.1 17.2 A1.1 1.1 0 1 0 10.9 17.2 Z") }
        val Delete: ImageVector by lazy { glyph("Delete", false, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val DeleteForever: ImageVector by lazy { glyph("DeleteForever", false, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5", "M10.3 12.1 L13.7 15.5", "M13.7 12.1 L10.3 15.5") }
        val DeleteOutline: ImageVector by lazy { glyph("DeleteOutline", false, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val DeleteSweep: ImageVector by lazy { glyph("DeleteSweep", false, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5", "M3.5 20.5 L8 20.5") }
        val Description: ImageVector by lazy { glyph("Description", false, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M9.8 12 L15.2 12", "M9.8 15.5 L13.5 15.5") }
        val DocLeaf: ImageVector by lazy { glyph("DocLeaf", false, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5") }
        val DoneAll: ImageVector by lazy { glyph("DoneAll", false, "M6.04 12.98 L7.88 14.82 L11.74 10.59", "M12.44 12.98 L14.28 14.82 L18.14 10.59") }
        val Download: ImageVector by lazy { glyph("Download", false, "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val DownloadLeaf: ImageVector by lazy { glyph("DownloadLeaf", false, "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val DriveFileMove: ImageVector by lazy { glyph("DriveFileMove", false, "M4.5 7 L10 7 L12 9.5 L19.5 9.5 L19.5 18.5 L4.5 18.5 L4.5 7", "M9 14.5 L15.5 14.5", "M13.5 12.2 L15.8 14.5 L13.5 16.8") }
        val Edit: ImageVector by lazy { glyph("Edit", false, "M15.8 4.2 L19.8 8.2 L10 18 L5.2 19.6 L6.8 14.8 L15.8 4.2", "M13.8 6.2 L17.8 10.2") }
        val EqLeaf: ImageVector by lazy { glyph("EqLeaf", false, "M6 9 L6 15", "M10 5.5 L10 18.5", "M14 8 L14 16", "M18 6.5 L18 17.5") }
        val ErrorOutline: ImageVector by lazy { glyph("ErrorOutline", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9.2 9.2 L14.8 14.8", "M14.8 9.2 L9.2 14.8") }
        val Event: ImageVector by lazy { glyph("Event", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7") }
        val EventAvailable: ImageVector by lazy { glyph("EventAvailable", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.15 15.39 L11.05 17.29 L15.04 12.92") }
        val EventBusy: ImageVector by lazy { glyph("EventBusy", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.8 13 L14.2 17.4", "M14.2 13 L9.8 17.4") }
        val EventRepeat: ImageVector by lazy { glyph("EventRepeat", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M9.09 14.34 A3.1 3.1 0 1 1 14.81 16.71", "M12.5 14.53 L16 14.1 L14.7 16", "M14.91 16.46 A3.1 3.1 0 1 1 9.19 14.09", "M11.5 16.27 L8 16.7 L9.3 14.8") }
        val ExpandLess: ImageVector by lazy { glyph("ExpandLess", false, "M6 14.5 L12 8.5 L18 14.5") }
        val ExpandMore: ImageVector by lazy { glyph("ExpandMore", false, "M6 9.5 L12 15.5 L18 9.5") }
        val EyeLeaf: ImageVector by lazy { glyph("EyeLeaf", false, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z") }
        val Favorite: ImageVector by lazy { glyph("Favorite", false, "M12 20 C5 15.5 3.8 11 6.2 8", "M6.2 8 C8 5.8 11 6.2 12 8.6", "M12 8.6 C13 6.2 16 5.8 17.8 8", "M17.8 8 C20.2 11 19 15.5 12 20") }
        val FileDownload: ImageVector by lazy { glyph("FileDownload", false, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M12 4.5 L12 14.5", "M7 10.5 L12 15.2 L17 10.5", "M5 19.5 L19 19.5") }
        val FileUpload: ImageVector by lazy { glyph("FileUpload", false, "M7 3.5 L14 3.5 L18 7.5 L18 20.5 L7 20.5 L7 3.5", "M14 3.5 L14 7.5 L18 7.5", "M12 15.5 L12 5", "M7 9.5 L12 4.8 L17 9.5", "M5 19.5 L19 19.5") }
        val FilterLeaf: ImageVector by lazy { glyph("FilterLeaf", false, "M4.5 5.5 L19.5 5.5 L14 12 L14 18.5 L10 20 L10 12 L4.5 5.5") }
        val FilterList: ImageVector by lazy { glyph("FilterList", false, "M4.5 5.5 L19.5 5.5 L14 12 L14 18.5 L10 20 L10 12 L4.5 5.5") }
        val Flag: ImageVector by lazy { glyph("Flag", false, "M6 21 L6 3.8", "M6 4.2 Q10.5 2.8 14 4.6", "M16.8 6 Q18.8 5.4 18.8 5.4", "M18.8 11.4 L18.8 11.4", "M18.8 11.4 Q15 13 11.8 11.2", "M8.8 9.6 Q6 10.4 6 10.4") }
        val FlagLeaf: ImageVector by lazy { glyph("FlagLeaf", false, "M6 21 L6 3.8", "M6 4.2 Q10.5 2.8 14 4.6", "M16.8 6 Q18.8 5.4 18.8 5.4", "M18.8 11.4 L18.8 11.4", "M18.8 11.4 Q15 13 11.8 11.2", "M8.8 9.6 Q6 10.4 6 10.4", "M16.19 20.01 Q16.36 15.93 20.61 15.59", "M20.61 15.59 Q20.27 19.84 16.19 20.01", "M16.53 19.67 L20.1 16.1") }
        val FlameLeaf: ImageVector by lazy { glyph("FlameLeaf", false, "M12 3.5 C13.5 7 17.5 9.5 17.5 13.5", "M17.5 13.5 C17.5 17.8 15 20.5 12 20.5", "M12 20.5 C9 20.5 6.5 17.8 6.5 13.8", "M6.5 13.8 C6.5 10.5 8.8 8.5 9.8 6.2", "M10.6 9 Q12.4 9.8 12.6 12", "M13.4 9.5 Q12.6 6.5 12 3.5") }
        val FolderLeaf: ImageVector by lazy { glyph("FolderLeaf", false, "M4 7 L10 7 L12 9.5 L20 9.5 L20 18.5 L4 18.5 L4 7", "M13.33 17.27 Q13.52 12.71 18.27 12.33", "M18.27 12.33 Q17.89 17.08 13.33 17.27", "M13.71 16.89 L17.7 12.9") }
        val FormatListBulleted: ImageVector by lazy { glyph("FormatListBulleted", false, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17") }
        val FullLeaf: ImageVector by lazy { glyph("FullLeaf", false, "M4.5 9 L4.5 4.5 L9 4.5", "M15 4.5 L19.5 4.5 L19.5 9", "M19.5 15 L19.5 19.5 L15 19.5", "M9 19.5 L4.5 19.5 L4.5 15") }
        val Fullscreen: ImageVector by lazy { glyph("Fullscreen", false, "M4.5 9 L4.5 4.5 L9 4.5", "M15 4.5 L19.5 4.5 L19.5 9", "M19.5 15 L19.5 19.5 L15 19.5", "M9 19.5 L4.5 19.5 L4.5 15") }
        val FullscreenExit: ImageVector by lazy { glyph("FullscreenExit", false, "M9 4.5 L9 9 L4.5 9", "M15 4.5 L15 9 L19.5 9", "M9 19.5 L9 15 L4.5 15", "M15 19.5 L15 15 L19.5 15") }
        val GaugeLeaf: ImageVector by lazy { glyph("GaugeLeaf", false, "M4 14 A8 8 0 0 1 20 14", "M12 14 L16.5 8.5", "!M10.7 14 A1.3 1.3 0 1 0 13.3 14 A1.3 1.3 0 1 0 10.7 14 Z", "M5.5 18.5 L18.5 18.5") }
        val GearLeaf: ImageVector by lazy { glyph("GearLeaf", false, "M7.6 12 A4.4 4.4 0 1 0 16.4 12 A4.4 4.4 0 1 0 7.6 12 Z", "!M10.7 12 A1.3 1.3 0 1 0 13.3 12 A1.3 1.3 0 1 0 10.7 12 Z", "M17.8 12 L20.2 12", "M16.1 16.1 L17.8 17.8", "M12 17.8 L12 20.2", "M7.9 16.1 L6.2 17.8", "M6.2 12 L3.8 12", "M7.9 7.9 L6.2 6.2", "M12 6.2 L12 3.8", "M16.1 7.9 L17.8 6.2", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val GlobeLeaf: ImageVector by lazy { glyph("GlobeLeaf", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 3.5 Q8.2 8 8.2 12", "M8.2 12 Q8.2 16 12 20.5", "M12 3.5 Q15.8 8 15.8 12", "M15.8 12 Q15.8 16 12 20.5", "M3.8 9.5 L20.2 9.5", "M3.8 14.5 L20.2 14.5") }
        val GraphicEq: ImageVector by lazy { glyph("GraphicEq", false, "M6 9 L6 15", "M10 5.5 L10 18.5", "M14 8 L14 16", "M18 6.5 L18 17.5") }
        val GridLeaf: ImageVector by lazy { glyph("GridLeaf", false, "M6.5 4.5 L9.3 4.5 Q11.3 4.5 11.3 6.5 L11.3 9.3 Q11.3 11.3 9.3 11.3 L6.5 11.3 Q4.5 11.3 4.5 9.3 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M14.7 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 9.3 Q19.5 11.3 17.5 11.3 L14.7 11.3 Q12.7 11.3 12.7 9.3 L12.7 6.5 Q12.7 4.5 14.7 4.5 Z", "M6.5 12.7 L9.3 12.7 Q11.3 12.7 11.3 14.7 L11.3 17.5 Q11.3 19.5 9.3 19.5 L6.5 19.5 Q4.5 19.5 4.5 17.5 L4.5 14.7 Q4.5 12.7 6.5 12.7 Z", "M14.7 12.7 L17.5 12.7 Q19.5 12.7 19.5 14.7 L19.5 17.5 Q19.5 19.5 17.5 19.5 L14.7 19.5 Q12.7 19.5 12.7 17.5 L12.7 14.7 Q12.7 12.7 14.7 12.7 Z", "M16.72 20.88 Q16.88 17.04 20.88 16.72", "M20.88 16.72 Q20.56 20.72 16.72 20.88", "M17.04 20.56 L20.4 17.2") }
        val GridView: ImageVector by lazy { glyph("GridView", false, "M6.5 4.5 L9.3 4.5 Q11.3 4.5 11.3 6.5 L11.3 9.3 Q11.3 11.3 9.3 11.3 L6.5 11.3 Q4.5 11.3 4.5 9.3 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M14.7 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 9.3 Q19.5 11.3 17.5 11.3 L14.7 11.3 Q12.7 11.3 12.7 9.3 L12.7 6.5 Q12.7 4.5 14.7 4.5 Z", "M6.5 12.7 L9.3 12.7 Q11.3 12.7 11.3 14.7 L11.3 17.5 Q11.3 19.5 9.3 19.5 L6.5 19.5 Q4.5 19.5 4.5 17.5 L4.5 14.7 Q4.5 12.7 6.5 12.7 Z", "M14.7 12.7 L17.5 12.7 Q19.5 12.7 19.5 14.7 L19.5 17.5 Q19.5 19.5 17.5 19.5 L14.7 19.5 Q12.7 19.5 12.7 17.5 L12.7 14.7 Q12.7 12.7 14.7 12.7 Z") }
        val HeartLeaf: ImageVector by lazy { glyph("HeartLeaf", false, "M12 20 C5 15.5 3.8 11 6.2 8", "M6.2 8 C8 5.8 11 6.2 12 8.6", "M12 8.6 C13 6.2 16 5.8 17.8 8", "M17.8 8 C20.2 11 19 15.5 12 20", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val History: ImageVector by lazy { glyph("History", false, "M5.87 17.14 A8 8 0 1 1 14.74 19.52", "M5.2 7.5 L4.2 11.5 L8.2 10.6", "M12 8 L12 12 L15 14") }
        val HistoryLeaf: ImageVector by lazy { glyph("HistoryLeaf", false, "M5.87 17.14 A8 8 0 1 1 14.74 19.52", "M5.2 7.5 L4.2 11.5 L8.2 10.6", "M12 8 L12 12 L15 14") }
        val HomeLeaf: ImageVector by lazy { glyph("HomeLeaf", false, "M4.5 11 L12 4.5 L19.5 11", "M6.5 9.5 L6.5 19.5 L17.5 19.5 L17.5 9.5", "M9.01 17.79 Q9.24 12.27 14.99 11.81", "M14.99 11.81 Q14.53 17.56 9.01 17.79", "M9.47 17.33 L14.3 12.5") }
        val HourglassEmpty: ImageVector by lazy { glyph("HourglassEmpty", false, "M6.5 3.5 L17.5 3.5", "M6.5 20.5 L17.5 20.5", "M8 3.5 L8 8 L12 11.5 L16 8 L16 3.5", "M8 20.5 L8 16 L12 12.5 L16 16 L16 20.5") }
        val HourglassLeaf: ImageVector by lazy { glyph("HourglassLeaf", false, "M6.5 3.5 L17.5 3.5", "M6.5 20.5 L17.5 20.5", "M8 3.5 L8 8 L12 11.5 L16 8 L16 3.5", "M8 20.5 L8 16 L12 12.5 L16 16 L16 20.5") }
        val Image: ImageVector by lazy { glyph("Image", false, "M6.5 5 L17.5 5 Q20 5 20 7.5 L20 16.5 Q20 19 17.5 19 L6.5 19 Q4 19 4 16.5 L4 7.5 Q4 5 6.5 5 Z", "M7.2 10 A1.8 1.8 0 1 0 10.8 10 A1.8 1.8 0 1 0 7.2 10 Z", "M4.8 17.5 L10 12.5 L13.5 15.5 L16 13 L19.2 16.5") }
        val ImageLeaf: ImageVector by lazy { glyph("ImageLeaf", false, "M6.5 5 L17.5 5 Q20 5 20 7.5 L20 16.5 Q20 19 17.5 19 L6.5 19 Q4 19 4 16.5 L4 7.5 Q4 5 6.5 5 Z", "M7.2 10 A1.8 1.8 0 1 0 10.8 10 A1.8 1.8 0 1 0 7.2 10 Z", "M4.8 17.5 L10 12.5 L13.5 15.5 L16 13 L19.2 16.5", "M16.72 7.48 Q16.88 3.64 20.88 3.32", "M20.88 3.32 Q20.56 7.32 16.72 7.48", "M17.04 7.16 L20.4 3.8") }
        val Inbox: ImageVector by lazy { glyph("Inbox", false, "M4 13.5 L7.5 5.5 L16.5 5.5 L20 13.5 L20 18.5 L4 18.5 L4 13.5", "M4 13.5 L9 13.5", "M9 13.5 Q10 15.8 12 15.8", "M12 15.8 Q14 15.8 15 13.5", "M15 13.5 L20 13.5") }
        val InboxLeaf: ImageVector by lazy { glyph("InboxLeaf", false, "M4 13.5 L7.5 5.5 L16.5 5.5 L20 13.5 L20 18.5 L4 18.5 L4 13.5", "M4 13.5 L9 13.5", "M9 13.5 Q10 15.8 12 15.8", "M12 15.8 Q14 15.8 15 13.5", "M15 13.5 L20 13.5") }
        val Info: ImageVector by lazy { glyph("Info", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 11 L12 16.5", "!M10.8 7.8 A1.2 1.2 0 1 0 13.2 7.8 A1.2 1.2 0 1 0 10.8 7.8 Z") }
        val InfoLeaf: ImageVector by lazy { glyph("InfoLeaf", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 11 L12 16.5", "!M10.8 7.8 A1.2 1.2 0 1 0 13.2 7.8 A1.2 1.2 0 1 0 10.8 7.8 Z") }
        val Insights: ImageVector by lazy { glyph("Insights", false, "M4.5 4 L4.5 19.5", "M4.5 19.5 L20 19.5", "M7.5 15 L11 10.5 L14 12.5 L18 6.5", "!M16.8 6.5 A1.2 1.2 0 1 0 19.2 6.5 A1.2 1.2 0 1 0 16.8 6.5 Z") }
        val Key: ImageVector by lazy { glyph("Key", false, "M3.4 15.5 A4.6 4.6 0 1 0 12.6 15.5 A4.6 4.6 0 1 0 3.4 15.5 Z", "M11.3 12.2 L19.5 4", "M16 7.5 L18.8 10.3", "M13.4 10.1 L15.8 12.5") }
        val KeyLeaf: ImageVector by lazy { glyph("KeyLeaf", false, "M3.4 15.5 A4.6 4.6 0 1 0 12.6 15.5 A4.6 4.6 0 1 0 3.4 15.5 Z", "M11.3 12.2 L19.5 4", "M16 7.5 L18.8 10.3", "M13.4 10.1 L15.8 12.5") }
        val KeyboardArrowDown: ImageVector by lazy { glyph("KeyboardArrowDown", false, "M6 9.5 L12 15.5 L18 9.5") }
        val KeyboardArrowLeft: ImageVector by lazy { glyph("KeyboardArrowLeft", false, "M14.5 6 L8.5 12 L14.5 18") }
        val KeyboardArrowRight: ImageVector by lazy { glyph("KeyboardArrowRight", false, "M9.5 6 L15.5 12 L9.5 18") }
        val KeyboardArrowUp: ImageVector by lazy { glyph("KeyboardArrowUp", false, "M6 14.5 L12 8.5 L18 14.5") }
        val Label: ImageVector by lazy { glyph("Label", false, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
        val Language: ImageVector by lazy { glyph("Language", false, "M3.2 10.5 A6.8 6.8 0 1 0 16.8 10.5 A6.8 6.8 0 1 0 3.2 10.5 Z", "M10 3.7 Q7.2 7 7.2 10.5", "M7.2 10.5 Q7.2 14 10 17.3", "M3.6 8.6 L16.4 8.6", "M3.6 12.4 L16.4 12.4", "M15.33 20.27 Q15.52 15.71 20.27 15.33", "M20.27 15.33 Q19.89 20.08 15.33 20.27", "M15.71 19.89 L19.7 15.9") }
        val LayersLeaf: ImageVector by lazy { glyph("LayersLeaf", false, "M12 4.5 L20 8.5 L12 12.5 L4 8.5 Z", "M4.5 12.5 L12 16.2 L19.5 12.5", "M4.5 16.5 L12 20.2 L19.5 16.5") }
        val Leaf: ImageVector by lazy { glyph("Leaf", false, "M5.24 18.76 Q5.76 6.28 18.76 5.24", "M18.76 5.24 Q17.72 18.24 5.24 18.76", "M6.28 17.72 L17.2 6.8") }
        val LeafCheck: ImageVector by lazy { glyph("LeafCheck", false, "M4.78 15.72 Q5.22 5.16 16.22 4.28", "M16.22 4.28 Q15.34 15.28 4.78 15.72", "M5.66 14.84 L14.9 5.6", "M14.1 16.66 L15.7 18.26 L19.06 14.58") }
        val LibraryAdd: ImageVector by lazy { glyph("LibraryAdd", false, "M6 4.5 L6 19.5", "M9.5 4.5 L9.5 19.5", "M13 5.2 L17.8 18.8", "M16.7 6.4 L20.5 6.4", "M18.6 4.5 L18.6 8.3") }
        val Lightbulb: ImageVector by lazy { glyph("Lightbulb", false, "M12 3.8 C16 3.8 18.5 6.8 18.5 10", "M18.5 10 C18.5 13.5 15.5 14.5 15 17", "M9 17 L15 17", "M9.8 20 L14.2 20", "M9 17 Q8.5 14.5 5.5 10", "M5.5 10 C5.5 6.8 8 3.8 12 3.8") }
        val ListLeaf: ImageVector by lazy { glyph("ListLeaf", false, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17", "M16.65 7.15 Q16.8 3.55 20.55 3.25", "M20.55 3.25 Q20.25 7 16.65 7.15", "M16.95 6.85 L20.1 3.7") }
        val LocalFireDepartment: ImageVector by lazy { glyph("LocalFireDepartment", false, "M12 3.5 C13.5 7 17.5 9.5 17.5 13.5", "M17.5 13.5 C17.5 17.8 15 20.5 12 20.5", "M12 20.5 C9 20.5 6.5 17.8 6.5 13.8", "M6.5 13.8 C6.5 10.5 8.8 8.5 9.8 6.2", "M10.6 9 Q12.4 9.8 12.6 12", "M13.4 9.5 Q12.6 6.5 12 3.5") }
        val Lock: ImageVector by lazy { glyph("Lock", false, "M7.5 10.5 L16.5 10.5 Q18.5 10.5 18.5 12.5 L18.5 18 Q18.5 20 16.5 20 L7.5 20 Q5.5 20 5.5 18 L5.5 12.5 Q5.5 10.5 7.5 10.5 Z", "M8.5 10.5 Q8.5 5 12 5", "M12 5 Q15.5 5 15.5 10.5", "!M10.6 15.2 A1.4 1.4 0 1 0 13.4 15.2 A1.4 1.4 0 1 0 10.6 15.2 Z") }
        val LockLeaf: ImageVector by lazy { glyph("LockLeaf", false, "M7.5 10.5 L16.5 10.5 Q18.5 10.5 18.5 12.5 L18.5 18 Q18.5 20 16.5 20 L7.5 20 Q5.5 20 5.5 18 L5.5 12.5 Q5.5 10.5 7.5 10.5 Z", "M8.5 10.5 Q8.5 5 12 5", "M12 5 Q15.5 5 15.5 10.5", "!M10.6 15.2 A1.4 1.4 0 1 0 13.4 15.2 A1.4 1.4 0 1 0 10.6 15.2 Z") }
        val LooksOne: ImageVector by lazy { glyph("LooksOne", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10 9 L12.8 7.5 L12.8 16.5", "M9.8 16.5 L15.5 16.5") }
        val Memory: ImageVector by lazy { glyph("Memory", false, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z", "M11.2 10.2 L12.8 10.2 Q13.8 10.2 13.8 11.2 L13.8 12.8 Q13.8 13.8 12.8 13.8 L11.2 13.8 Q10.2 13.8 10.2 12.8 L10.2 11.2 Q10.2 10.2 11.2 10.2 Z", "M9.5 7 L9.5 4", "M9.5 17 L9.5 20", "M7 9.5 L4 9.5", "M17 9.5 L20 9.5", "M12 7 L12 4", "M12 17 L12 20", "M7 12 L4 12", "M17 12 L20 12", "M14.5 7 L14.5 4", "M14.5 17 L14.5 20", "M7 14.5 L4 14.5", "M17 14.5 L20 14.5") }
        val MenuBook: ImageVector by lazy { glyph("MenuBook", false, "M12 6.5 Q8 4.8 4.5 5.2", "M4.5 5.2 L4.5 18.5", "M4.5 18.5 Q8.5 17.6 12 19.5", "M12 19.5 Q15.5 17.6 19.5 18.5", "M19.5 18.5 L19.5 5.2", "M19.5 5.2 Q16 4.8 12 6.5", "M12 6.5 L12 19.5") }
        val Mic: ImageVector by lazy { glyph("Mic", false, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5") }
        val MicLeaf: ImageVector by lazy { glyph("MicLeaf", false, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val MoonLeaf: ImageVector by lazy { glyph("MoonLeaf", false, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "M16.06 8.54 Q16.24 4.22 20.74 3.86", "M20.74 3.86 Q20.38 8.36 16.06 8.54", "M16.42 8.18 L20.2 4.4") }
        val MoreVert: ImageVector by lazy { glyph("MoreVert", false, "!M10.5 5.5 A1.5 1.5 0 1 0 13.5 5.5 A1.5 1.5 0 1 0 10.5 5.5 Z", "!M10.5 12 A1.5 1.5 0 1 0 13.5 12 A1.5 1.5 0 1 0 10.5 12 Z", "!M10.5 18.5 A1.5 1.5 0 1 0 13.5 18.5 A1.5 1.5 0 1 0 10.5 18.5 Z") }
        val NewReleases: ImageVector by lazy { glyph("NewReleases", false, "M12 4.5 Q13.43 9.57 18.5 11", "M18.5 11 Q13.43 12.43 12 17.5", "M12 17.5 Q10.57 12.43 5.5 11", "M5.5 11 Q10.57 9.57 12 4.5", "!M17.2 18 A1.3 1.3 0 1 0 19.8 18 A1.3 1.3 0 1 0 17.2 18 Z", "!M4.5 18.5 A1 1 0 1 0 6.5 18.5 A1 1 0 1 0 4.5 18.5 Z") }
        val Nightlight: ImageVector by lazy { glyph("Nightlight", false, "M19.5 15.5 C15 18.5 8.5 18 6 13", "M6 13 C3.8 8.5 7 4.2 12.5 3.8", "M12.5 3.8 C9.5 7.5 10 12 12.8 14.6", "M12.8 14.6 C15 16.8 17.5 16.5 19.5 15.5", "!M16.8 6 A1.2 1.2 0 1 0 19.2 6 A1.2 1.2 0 1 0 16.8 6 Z") }
        val Notes: ImageVector by lazy { glyph("Notes", false, "M8 4 L16 4 Q18.5 4 18.5 6.5 L18.5 18 Q18.5 20.5 16 20.5 L8 20.5 Q5.5 20.5 5.5 18 L5.5 6.5 Q5.5 4 8 4 Z", "M9 8.5 L15 8.5", "M9 12 L15 12", "M9 15.5 L13 15.5") }
        val NotificationsActive: ImageVector by lazy { glyph("NotificationsActive", false, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M4.8 5.5 Q3.6 8 4.4 10.5", "M19.2 5.5 Q20.4 8 19.6 10.5") }
        val NotificationsOff: ImageVector by lazy { glyph("NotificationsOff", false, "M6 17 Q6 8.5 12 5", "M12 5 Q18 8.5 18 17", "M4.5 17 L19.5 17", "M9.8 19.8 Q12 21.2 14.2 19.8", "M4.5 19.5 L19.5 4.5") }
        val OneLeaf: ImageVector by lazy { glyph("OneLeaf", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10 9 L12.8 7.5 L12.8 16.5", "M9.8 16.5 L15.5 16.5") }
        val OpenInNew: ImageVector by lazy { glyph("OpenInNew", false, "M10 5 L5 5 L5 19 L19 19 L19 14", "M14 5 L19 5 L19 10", "M19 5 L11.5 12.5") }
        val Palette: ImageVector by lazy { glyph("Palette", false, "M12 4 C17 4 20 7.5 20 11.5", "M20 11.5 C20 15 17.5 16 15 16", "M15 16 C13.5 16 13 17.5 13.8 19", "M13.8 19 C12.5 20.3 9 20.3 6.8 18", "M6.8 18 C4.6 15.8 4 10 6 7", "M6 7 C7.8 5 9.5 4 12 4", "!M7.1 9.5 A1.2 1.2 0 1 0 9.5 9.5 A1.2 1.2 0 1 0 7.1 9.5 Z", "!M11.3 7.8 A1.2 1.2 0 1 0 13.7 7.8 A1.2 1.2 0 1 0 11.3 7.8 Z", "!M15.1 10.3 A1.2 1.2 0 1 0 17.5 10.3 A1.2 1.2 0 1 0 15.1 10.3 Z") }
        val PaletteLeaf: ImageVector by lazy { glyph("PaletteLeaf", false, "M12 4 C17 4 20 7.5 20 11.5", "M20 11.5 C20 15 17.5 16 15 16", "M15 16 C13.5 16 13 17.5 13.8 19", "M13.8 19 C12.5 20.3 9 20.3 6.8 18", "M6.8 18 C4.6 15.8 4 10 6 7", "M6 7 C7.8 5 9.5 4 12 4", "!M7.1 9.5 A1.2 1.2 0 1 0 9.5 9.5 A1.2 1.2 0 1 0 7.1 9.5 Z", "!M11.3 7.8 A1.2 1.2 0 1 0 13.7 7.8 A1.2 1.2 0 1 0 11.3 7.8 Z", "!M15.1 10.3 A1.2 1.2 0 1 0 17.5 10.3 A1.2 1.2 0 1 0 15.1 10.3 Z") }
        val Pause: ImageVector by lazy { glyph("Pause", false, "M9 7 L9 17", "M15 7 L15 17") }
        val PauseCircle: ImageVector by lazy { glyph("PauseCircle", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9 7 L9 17", "M15 7 L15 17") }
        val Payments: ImageVector by lazy { glyph("Payments", false, "M6.5 6 L18 6 Q20.5 6 20.5 8.5 L20.5 16 Q20.5 18.5 18 18.5 L6.5 18.5 Q4 18.5 4 16 L4 8.5 Q4 6 6.5 6 Z", "M16.5 10.5 L20 10.5 L20 15 L16.5 15", "!M15.9 12.8 A1.1 1.1 0 1 0 18.1 12.8 A1.1 1.1 0 1 0 15.9 12.8 Z", "M6 6 L17 6") }
        val PencilLeaf: ImageVector by lazy { glyph("PencilLeaf", false, "M15.8 4.2 L19.8 8.2 L10 18 L5.2 19.6 L6.8 14.8 L15.8 4.2", "M13.8 6.2 L17.8 10.2") }
        val Person: ImageVector by lazy { glyph("Person", false, "M8.2 8.2 A3.8 3.8 0 1 0 15.8 8.2 A3.8 3.8 0 1 0 8.2 8.2 Z", "M5 20.5 Q5.8 15 12 15", "M12 15 Q18.2 15 19 20.5") }
        val PersonLeaf: ImageVector by lazy { glyph("PersonLeaf", false, "M8.2 8.2 A3.8 3.8 0 1 0 15.8 8.2 A3.8 3.8 0 1 0 8.2 8.2 Z", "M5 20.5 Q5.8 15 12 15", "M12 15 Q18.2 15 19 20.5", "M16.39 8.21 Q16.56 4.13 20.81 3.79", "M20.81 3.79 Q20.47 8.04 16.39 8.21", "M16.73 7.87 L20.3 4.3") }
        val PhotoCamera: ImageVector by lazy { glyph("PhotoCamera", false, "M6 7.5 L18 7.5 Q20.5 7.5 20.5 10 L20.5 17 Q20.5 19.5 18 19.5 L6 19.5 Q3.5 19.5 3.5 17 L3.5 10 Q3.5 7.5 6 7.5 Z", "M8.5 7.5 L10 4.8 L14 4.8 L15.5 7.5", "M8.4 13.5 A3.6 3.6 0 1 0 15.6 13.5 A3.6 3.6 0 1 0 8.4 13.5 Z") }
        val PinLeaf: ImageVector by lazy { glyph("PinLeaf", false, "M14 3.8 L20.2 10 L16.8 13.4 L10.6 7.2 L14 3.8", "M12.8 12.2 L8.6 16.4", "M6.2 14 L10 17.8", "M8.6 16.4 L4.2 20.8") }
        val PlayArrow: ImageVector by lazy { glyph("PlayArrow", false, "M8.3 6.5 L17.5 12 L8.3 17.5 Z") }
        val PlayCircle: ImageVector by lazy { glyph("PlayCircle", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M9.24 7.6 L16.6 12 L9.24 16.4 Z") }
        val Psychology: ImageVector by lazy { glyph("Psychology", false, "M12 5 C9 3.8 5.8 6 6.5 9.5", "M6.5 9.5 C4.2 11.5 5 15.5 8 16.5", "M8 16.5 C8.5 19.5 11 20.5 12 19", "M12 5 L12 19", "M12 5 C15 3.8 18.2 6 17.5 9.5", "M17.5 9.5 C19.8 11.5 19 15.5 16 16.5", "M16 16.5 C15.5 19.5 13 20.5 12 19") }
        val Public: ImageVector by lazy { glyph("Public", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 3.5 Q8.2 8 8.2 12", "M8.2 12 Q8.2 16 12 20.5", "M12 3.5 Q15.8 8 15.8 12", "M15.8 12 Q15.8 16 12 20.5", "M3.8 9.5 L20.2 9.5", "M3.8 14.5 L20.2 14.5") }
        val PushPin: ImageVector by lazy { glyph("PushPin", false, "M14 3.8 L20.2 10 L16.8 13.4 L10.6 7.2 L14 3.8", "M12.8 12.2 L8.6 16.4", "M6.2 14 L10 17.8", "M8.6 16.4 L4.2 20.8") }
        val RadioButtonUnchecked: ImageVector by lazy { glyph("RadioButtonUnchecked", false, "M4 12 A8 8 0 1 0 20 12 A8 8 0 1 0 4 12 Z") }
        val Refresh: ImageVector by lazy { glyph("Refresh", false, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val Remove: ImageVector by lazy { glyph("Remove", false, "M6 12 L18 12") }
        val RemoveDone: ImageVector by lazy { glyph("RemoveDone", false, "M3.5 11 A7.5 7.5 0 1 0 18.5 11 A7.5 7.5 0 1 0 3.5 11 Z", "M8.3 11.18 L10.1 12.98 L13.88 8.84", "M15.8 15.8 L20.3 20.3") }
        val Repeat: ImageVector by lazy { glyph("Repeat", false, "M5.61 9.67 A6.8 6.8 0 1 1 18.16 14.87", "M16.2 10.1 L19.7 9.14 L18.4 12.6", "M18.39 14.33 A6.8 6.8 0 1 1 5.84 9.13", "M7.8 13.9 L4.3 14.86 L5.6 11.4") }
        val Replay: ImageVector by lazy { glyph("Replay", false, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val RestartAlt: ImageVector by lazy { glyph("RestartAlt", false, "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2", "!M10.6 12 A1.4 1.4 0 1 0 13.4 12 A1.4 1.4 0 1 0 10.6 12 Z") }
        val Restore: ImageVector by lazy { glyph("Restore", false, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val Schedule: ImageVector by lazy { glyph("Schedule", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14") }
        val School: ImageVector by lazy { glyph("School", false, "M12 6 L21 10.5 L12 15 L3 10.5 Z", "M7 12.8 Q7 17.5 12 17.5", "M12 17.5 Q17 17.5 17 12.8", "M21 10.5 L21 16") }
        val Search: ImageVector by lazy { glyph("Search", false, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3") }
        val SearchLeaf: ImageVector by lazy { glyph("SearchLeaf", false, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3", "M16.52 7.48 Q16.68 3.64 20.68 3.32", "M20.68 3.32 Q20.36 7.32 16.52 7.48", "M16.84 7.16 L20.2 3.8") }
        val SearchOff: ImageVector by lazy { glyph("SearchOff", false, "M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z", "M15.5 15.5 L20.3 20.3", "M8.6 8.6 L13 13", "M13 8.6 L8.6 13") }
        val Security: ImageVector by lazy { glyph("Security", false, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5", "M9.45 11.97 L11.15 13.67 L14.72 9.76") }
        val SelectAll: ImageVector by lazy { glyph("SelectAll", false, "M8.5 5 L5 5 L5 8.5", "M15.5 5 L19 5 L19 8.5", "M19 15.5 L19 19 L15.5 19", "M8.5 19 L5 19 L5 15.5", "M9.15 12.19 L11.05 14.09 L15.04 9.72") }
        val SelectLeaf: ImageVector by lazy { glyph("SelectLeaf", false, "M8.5 5 L5 5 L5 8.5", "M15.5 5 L19 5 L19 8.5", "M19 15.5 L19 19 L15.5 19", "M8.5 19 L5 19 L5 15.5", "M9.15 12.19 L11.05 14.09 L15.04 9.72") }
        val SelfImprovement: ImageVector by lazy { glyph("SelfImprovement", false, "M9.4 5.6 A2.6 2.6 0 1 0 14.6 5.6 A2.6 2.6 0 1 0 9.4 5.6 Z", "M12 9 Q8.5 11 6.5 14.5", "M12 9 Q15.5 11 17.5 14.5", "M4.5 19.5 Q8 16.8 12 16.8", "M12 16.8 Q16 16.8 19.5 19.5", "M12 9 L12 16.8") }
        val Send: ImageVector by lazy { glyph("Send", false, "M20.5 4 L10.5 14", "M20.5 4 L14.5 20 L10.5 14 L4 10.5 L20.5 4") }
        val Settings: ImageVector by lazy { glyph("Settings", false, "M7.6 12 A4.4 4.4 0 1 0 16.4 12 A4.4 4.4 0 1 0 7.6 12 Z", "!M10.7 12 A1.3 1.3 0 1 0 13.3 12 A1.3 1.3 0 1 0 10.7 12 Z", "M17.8 12 L20.2 12", "M16.1 16.1 L17.8 17.8", "M12 17.8 L12 20.2", "M7.9 16.1 L6.2 17.8", "M6.2 12 L3.8 12", "M7.9 7.9 L6.2 6.2", "M12 6.2 L12 3.8", "M16.1 7.9 L17.8 6.2") }
        val SettingsBackupRestore: ImageVector by lazy { glyph("SettingsBackupRestore", false, "M15.8 5.92 A7.6 7.6 0 1 1 7.64 6.27", "M17.2 6.2 L19.2 10 L15.4 9.8", "M9.6 12.96 L11.2 14.56 L14.56 10.88") }
        val SettingsVoice: ImageVector by lazy { glyph("SettingsVoice", false, "M12 3.5 L12 3.5 Q14.8 3.5 14.8 6.3 L14.8 11.2 Q14.8 14 12 14 L12 14 Q9.2 14 9.2 11.2 L9.2 6.3 Q9.2 3.5 12 3.5 Z", "M5.8 11 Q6 17.5 12 17.5", "M12 17.5 Q18 17.5 18.2 11", "M12 17.5 L12 20.5", "M8.8 20.5 L15.2 20.5", "M19 8.5 Q20.6 12 19 15.5") }
        val Share: ImageVector by lazy { glyph("Share", false, "M3.7 12 A2.8 2.8 0 1 0 9.3 12 A2.8 2.8 0 1 0 3.7 12 Z", "M14.7 5.8 A2.8 2.8 0 1 0 20.3 5.8 A2.8 2.8 0 1 0 14.7 5.8 Z", "M14.7 18.2 A2.8 2.8 0 1 0 20.3 18.2 A2.8 2.8 0 1 0 14.7 18.2 Z", "M9 10.6 L15 7.2", "M9 13.4 L15 16.8") }
        val ShareLeaf: ImageVector by lazy { glyph("ShareLeaf", false, "M3.7 12 A2.8 2.8 0 1 0 9.3 12 A2.8 2.8 0 1 0 3.7 12 Z", "M14.7 5.8 A2.8 2.8 0 1 0 20.3 5.8 A2.8 2.8 0 1 0 14.7 5.8 Z", "M14.7 18.2 A2.8 2.8 0 1 0 20.3 18.2 A2.8 2.8 0 1 0 14.7 18.2 Z", "M9 10.6 L15 7.2", "M9 13.4 L15 16.8") }
        val Shield: ImageVector by lazy { glyph("Shield", false, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5") }
        val ShieldLeaf: ImageVector by lazy { glyph("ShieldLeaf", false, "M12 3.5 L19 6 L19 11.5", "M19 11.5 Q18.6 17 12 20.5", "M12 20.5 Q5.4 17 5 11.5", "M5 11.5 L5 6 L12 3.5", "M8.75 15.05 Q9 9.05 15.25 8.55", "M15.25 8.55 Q14.75 14.8 8.75 15.05", "M9.25 14.55 L14.5 9.3") }
        val ShoppingBag: ImageVector by lazy { glyph("ShoppingBag", false, "M5.5 8 L18.5 8 L17.6 20.5 L6.4 20.5 L5.5 8", "M9 8 Q9 4.2 12 4.2", "M12 4.2 Q15 4.2 15 8") }
        val ShoppingCart: ImageVector by lazy { glyph("ShoppingCart", false, "M3 4.5 L5.6 4.5 L8 15.5 L18.5 15.5 L20.5 8 L6.8 8", "!M8.2 19.5 A1.3 1.3 0 1 0 10.8 19.5 A1.3 1.3 0 1 0 8.2 19.5 Z", "!M16.2 19.5 A1.3 1.3 0 1 0 18.8 19.5 A1.3 1.3 0 1 0 16.2 19.5 Z") }
        val SkipNext: ImageVector by lazy { glyph("SkipNext", false, "M6.51 6.78 L15.25 12 L6.51 17.23 Z", "M17.5 6.5 L17.5 17.5") }
        val Sort: ImageVector by lazy { glyph("Sort", false, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
        val SortLeaf: ImageVector by lazy { glyph("SortLeaf", false, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
        val Spa: ImageVector by lazy { glyph("Spa", false, "M12 19 Q7.5 15.5 7.8 9.5", "M7.8 9.5 Q10.5 11 12 13.5", "M12 13.5 Q13.5 11 16.2 9.5", "M16.2 9.5 Q16.5 15.5 12 19", "M4.5 13.5 Q5 18 9 19.6", "M19.5 13.5 Q19 18 15 19.6") }
        val SpaLeaf: ImageVector by lazy { glyph("SpaLeaf", false, "M12 19 Q7.5 15.5 7.8 9.5", "M7.8 9.5 Q10.5 11 12 13.5", "M12 13.5 Q13.5 11 16.2 9.5", "M16.2 9.5 Q16.5 15.5 12 19", "M4.5 13.5 Q5 18 9 19.6", "M19.5 13.5 Q19 18 15 19.6") }
        val SparkleLeaf: ImageVector by lazy { glyph("SparkleLeaf", false, "M10.5 5.3 Q11.86 10.14 16.7 11.5", "M16.7 11.5 Q11.86 12.86 10.5 17.7", "M10.5 17.7 Q9.14 12.86 4.3 11.5", "M4.3 11.5 Q9.14 10.14 10.5 5.3", "M15.6 20.2 Q15.8 15.4 20.8 15", "M20.8 15 Q20.4 20 15.6 20.2", "M16 19.8 L20.2 15.6") }
        val Star: ImageVector by lazy { glyph("Star", false, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z") }
        val StarLeaf: ImageVector by lazy { glyph("StarLeaf", false, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z", "M16.72 7.68 Q16.88 3.84 20.88 3.52", "M20.88 3.52 Q20.56 7.52 16.72 7.68", "M17.04 7.36 L20.4 4") }
        val StarOutline: ImageVector by lazy { glyph("StarOutline", false, "M12 3.5 L14.25 8.91 L20.08 9.37 L15.64 13.18 L17 18.88 L12 15.82 L7 18.88 L8.36 13.18 L3.92 9.37 L9.75 8.91 Z") }
        val Stop: ImageVector by lazy { glyph("Stop", false, "M9 7 L15 7 Q17 7 17 9 L17 15 Q17 17 15 17 L9 17 Q7 17 7 15 L7 9 Q7 7 9 7 Z") }
        val StopCircle: ImageVector by lazy { glyph("StopCircle", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M10.2 9 L13.8 9 Q15 9 15 10.2 L15 13.8 Q15 15 13.8 15 L10.2 15 Q9 15 9 13.8 L9 10.2 Q9 9 10.2 9 Z") }
        val Storage: ImageVector by lazy { glyph("Storage", false, "M5 6 Q5 3.8 12 3.8", "M12 3.8 Q19 3.8 19 6", "M19 6 L19 18", "M19 18 Q19 20.2 12 20.2", "M12 20.2 Q5 20.2 5 18", "M5 18 L5 6", "M5 12 Q5 14.2 12 14.2", "M12 14.2 Q19 14.2 19 12") }
        val SunLeaf: ImageVector by lazy { glyph("SunLeaf", false, "M7.2 12 A3.8 3.8 0 1 0 14.8 12 A3.8 3.8 0 1 0 7.2 12 Z", "M16.17 14.14 L17.84 14.83", "M13.14 17.17 L13.83 18.84", "M8.86 17.17 L8.17 18.84", "M5.83 14.14 L4.16 14.83", "M5.83 9.86 L4.16 9.17", "M8.86 6.83 L8.17 5.16", "M13.14 6.83 L13.83 5.16", "M16.17 9.86 L17.84 9.17", "M16.06 7.94 Q16.24 3.62 20.74 3.26", "M20.74 3.26 Q20.38 7.76 16.06 7.94", "M16.42 7.58 L20.2 3.8") }
        val SwapVert: ImageVector by lazy { glyph("SwapVert", false, "M8.5 5 L8.5 17", "M5.8 8 L8.5 5 L11.2 8", "M15.5 19 L15.5 7", "M12.8 16 L15.5 19 L18.2 16") }
        val SystemUpdate: ImageVector by lazy { glyph("SystemUpdate", false, "M9.5 3.5 L14.5 3.5 Q17 3.5 17 6 L17 18 Q17 20.5 14.5 20.5 L9.5 20.5 Q7 20.5 7 18 L7 6 Q7 3.5 9.5 3.5 Z", "M10.5 17.8 L13.5 17.8", "M12 14 L12 7.5", "M9.2 10 L12 7.2 L14.8 10") }
        val TagLeaf: ImageVector by lazy { glyph("TagLeaf", false, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
        val TaskAlt: ImageVector by lazy { glyph("TaskAlt", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M8.85 12.21 L10.95 14.31 L15.36 9.48") }
        val Timer: ImageVector by lazy { glyph("Timer", false, "M5 13.5 A7 7 0 1 0 19 13.5 A7 7 0 1 0 5 13.5 Z", "M12 10 L12 13.5 L15 15.5", "M9.5 3.5 L14.5 3.5", "M12 3.5 L12 6.5") }
        val TimerLeaf: ImageVector by lazy { glyph("TimerLeaf", false, "M5 13.5 A7 7 0 1 0 19 13.5 A7 7 0 1 0 5 13.5 Z", "M12 10 L12 13.5 L15 15.5", "M9.5 3.5 L14.5 3.5", "M12 3.5 L12 6.5", "M16.72 7.48 Q16.88 3.64 20.88 3.32", "M20.88 3.32 Q20.56 7.32 16.72 7.48", "M17.04 7.16 L20.4 3.8") }
        val Today: ImageVector by lazy { glyph("Today", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "!M10.4 15.2 A1.6 1.6 0 1 0 13.6 15.2 A1.6 1.6 0 1 0 10.4 15.2 Z") }
        val TrashLeaf: ImageVector by lazy { glyph("TrashLeaf", false, "M4.5 6.5 L19.5 6.5", "M9.5 6.5 L9.5 4 L14.5 4 L14.5 6.5", "M6.5 6.5 L7.3 20 L16.7 20 L17.5 6.5", "M10 10 L10.3 16.5", "M14 10 L13.7 16.5") }
        val TrendingUp: ImageVector by lazy { glyph("TrendingUp", false, "M4 16.5 L9.5 11 L13.5 13.5 L19 7", "M14.5 6.8 L19.2 6.8 L19.2 11.5") }
        val Tune: ImageVector by lazy { glyph("Tune", false, "M5 7 L19 7", "M12.8 7 A2.2 2.2 0 1 0 17.2 7 A2.2 2.2 0 1 0 12.8 7 Z", "M5 12 L19 12", "M6.3 12 A2.2 2.2 0 1 0 10.7 12 A2.2 2.2 0 1 0 6.3 12 Z", "M5 17 L19 17", "M10.8 17 A2.2 2.2 0 1 0 15.2 17 A2.2 2.2 0 1 0 10.8 17 Z") }
        val TuneLeaf: ImageVector by lazy { glyph("TuneLeaf", false, "M5 7 L19 7", "M12.8 7 A2.2 2.2 0 1 0 17.2 7 A2.2 2.2 0 1 0 12.8 7 Z", "M5 12 L19 12", "M6.3 12 A2.2 2.2 0 1 0 10.7 12 A2.2 2.2 0 1 0 6.3 12 Z", "M5 17 L19 17", "M10.8 17 A2.2 2.2 0 1 0 15.2 17 A2.2 2.2 0 1 0 10.8 17 Z") }
        val Unarchive: ImageVector by lazy { glyph("Unarchive", false, "M5.2 5 L18.8 5 Q20 5 20 6.2 L20 8.3 Q20 9.5 18.8 9.5 L5.2 9.5 Q4 9.5 4 8.3 L4 6.2 Q4 5 5.2 5 Z", "M5.5 9.5 L5.5 19.5 L18.5 19.5 L18.5 9.5", "M9.5 13.5 L14.5 13.5", "M12 19.5 L12 5.5", "M6.5 10.5 L12 4.8 L17.5 10.5") }
        val Upcoming: ImageVector by lazy { glyph("Upcoming", false, "M8 18.93 A8 8 0 1 1 16 18.93", "M17.5 5.5 L18.8 9.5 L14.8 8.8", "M12 8 L12 12 L15 14") }
        val Update: ImageVector by lazy { glyph("Update", false, "M3.5 12 A8.5 8.5 0 1 0 20.5 12 A8.5 8.5 0 1 0 3.5 12 Z", "M12 7.5 L12 12 L15.5 14", "M11.32 4.23 A7.8 7.8 0 1 1 7.53 5.61", "M17.8 4.6 L19.6 8.6 L15.6 8.2") }
        val ViewAgenda: ImageVector by lazy { glyph("ViewAgenda", false, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M8.5 4 L8.5 20.5", "M11.5 8.5 L16.5 8.5", "M11.5 12.5 L16.5 12.5", "M11.5 16.5 L14.5 16.5") }
        val Visibility: ImageVector by lazy { glyph("Visibility", false, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z") }
        val VisibilityOff: ImageVector by lazy { glyph("VisibilityOff", false, "M3 12 Q7.5 5.8 12 5.8", "M12 5.8 Q16.5 5.8 21 12", "M21 12 Q16.5 18.2 12 18.2", "M12 18.2 Q7.5 18.2 3 12", "M8.9 12 A3.1 3.1 0 1 0 15.1 12 A3.1 3.1 0 1 0 8.9 12 Z", "M4.5 19.5 L19.5 4.5") }
        val VolumeLeaf: ImageVector by lazy { glyph("VolumeLeaf", false, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
        val VolumeUp: ImageVector by lazy { glyph("VolumeUp", false, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
        val WalletLeaf: ImageVector by lazy { glyph("WalletLeaf", false, "M6.5 6 L18 6 Q20.5 6 20.5 8.5 L20.5 16 Q20.5 18.5 18 18.5 L6.5 18.5 Q4 18.5 4 16 L4 8.5 Q4 6 6.5 6 Z", "M16.5 10.5 L20 10.5 L20 15 L16.5 15", "!M15.9 12.8 A1.1 1.1 0 1 0 18.1 12.8 A1.1 1.1 0 1 0 15.9 12.8 Z", "M6 6 L17 6") }
        val Wallpaper: ImageVector by lazy { glyph("Wallpaper", false, "M7 4 L17 4 Q19.5 4 19.5 6.5 L19.5 18 Q19.5 20.5 17 20.5 L7 20.5 Q4.5 20.5 4.5 18 L4.5 6.5 Q4.5 4 7 4 Z", "M7.5 9.5 A1.7 1.7 0 1 0 10.9 9.5 A1.7 1.7 0 1 0 7.5 9.5 Z", "M5.2 17.5 L10.5 12.5 L13.8 15.5 L16 13.5 L18.8 16.5") }
        val WarningAmber: ImageVector by lazy { glyph("WarningAmber", false, "M12 4.5 L20.5 19.5 L3.5 19.5 L12 4.5", "M12 10 L12 14.5", "!M10.9 17.2 A1.1 1.1 0 1 0 13.1 17.2 A1.1 1.1 0 1 0 10.9 17.2 Z") }
        val WbSunny: ImageVector by lazy { glyph("WbSunny", false, "M7.8 12 A4.2 4.2 0 1 0 16.2 12 A4.2 4.2 0 1 0 7.8 12 Z", "M17.54 14.3 L19.21 14.98", "M14.3 17.54 L14.98 19.21", "M9.7 17.54 L9.02 19.21", "M6.46 14.3 L4.79 14.98", "M6.46 9.7 L4.79 9.02", "M9.7 6.46 L9.02 4.79", "M14.3 6.46 L14.98 4.79", "M17.54 9.7 L19.21 9.02") }
        val WbTwilight: ImageVector by lazy { glyph("WbTwilight", false, "M6.5 15 A5.5 5.5 0 0 1 17.5 15", "M3.5 15 L20.5 15", "M5.5 18.8 L18.5 18.8", "M12 5 L12 7.2", "M5.8 7.8 L7.4 9.4", "M18.2 7.8 L16.6 9.4") }
        val WeekLeaf: ImageVector by lazy { glyph("WeekLeaf", false, "M6.5 5.5 L17.5 5.5 Q20 5.5 20 8 L20 18 Q20 20.5 17.5 20.5 L6.5 20.5 Q4 20.5 4 18 L4 8 Q4 5.5 6.5 5.5 Z", "M4 10 L20 10", "M8.5 3.5 L8.5 7", "M15.5 3.5 L15.5 7", "M4 14.5 L20 14.5", "M9.3 10 L9.3 20.5", "M14.7 10 L14.7 20.5") }
        val Widgets: ImageVector by lazy { glyph("Widgets", false, "M6.5 4.5 L9.5 4.5 Q11.5 4.5 11.5 6.5 L11.5 12.5 Q11.5 14.5 9.5 14.5 L6.5 14.5 Q4.5 14.5 4.5 12.5 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M15.5 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 8.5 Q19.5 10.5 17.5 10.5 L15.5 10.5 Q13.5 10.5 13.5 8.5 L13.5 6.5 Q13.5 4.5 15.5 4.5 Z", "M15.5 12.5 L17.5 12.5 Q19.5 12.5 19.5 14.5 L19.5 17.5 Q19.5 19.5 17.5 19.5 L15.5 19.5 Q13.5 19.5 13.5 17.5 L13.5 14.5 Q13.5 12.5 15.5 12.5 Z", "M6 16.5 L10 16.5 Q11.5 16.5 11.5 18 L11.5 18.5 Q11.5 20 10 20 L6 20 Q4.5 20 4.5 18.5 L4.5 18 Q4.5 16.5 6 16.5 Z") }
        val WidgetsLeaf: ImageVector by lazy { glyph("WidgetsLeaf", false, "M6.5 4.5 L9.5 4.5 Q11.5 4.5 11.5 6.5 L11.5 12.5 Q11.5 14.5 9.5 14.5 L6.5 14.5 Q4.5 14.5 4.5 12.5 L4.5 6.5 Q4.5 4.5 6.5 4.5 Z", "M15.5 4.5 L17.5 4.5 Q19.5 4.5 19.5 6.5 L19.5 8.5 Q19.5 10.5 17.5 10.5 L15.5 10.5 Q13.5 10.5 13.5 8.5 L13.5 6.5 Q13.5 4.5 15.5 4.5 Z", "M15.5 12.5 L17.5 12.5 Q19.5 12.5 19.5 14.5 L19.5 17.5 Q19.5 19.5 17.5 19.5 L15.5 19.5 Q13.5 19.5 13.5 17.5 L13.5 14.5 Q13.5 12.5 15.5 12.5 Z", "M6 16.5 L10 16.5 Q11.5 16.5 11.5 18 L11.5 18.5 Q11.5 20 10 20 L6 20 Q4.5 20 4.5 18.5 L4.5 18 Q4.5 16.5 6 16.5 Z") }
        val WrenchLeaf: ImageVector by lazy { glyph("WrenchLeaf", false, "M13.16 4.43 A4.6 4.6 0 1 1 15.4 12.78", "M18.6 11.6 L9.8 20.4", "M9.8 20.4 Q7.2 21.2 5.6 19.6", "M5.6 19.6 Q5 17 7 15.4", "M7 15.4 L12.2 10.2", "M15.8 8.2 L19.8 4.2") }
    }

    /** Directional glyphs; same drawings (the app ships es/en, both LTR). */
    object AutoMirrored {
        object Filled {
            val ArrowBack: ImageVector by lazy { glyph("ArrowBack", true, "M19.5 12 L5 12", "M10.5 6.5 L4.8 12 L10.5 17.5") }
            val Chat: ImageVector by lazy { glyph("Chat", true, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
            val FormatListBulleted: ImageVector by lazy { glyph("FormatListBulleted", true, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17") }
            val Send: ImageVector by lazy { glyph("Send", true, "M20.5 4 L10.5 14", "M20.5 4 L14.5 20 L10.5 14 L4 10.5 L20.5 4") }
            val VolumeUp: ImageVector by lazy { glyph("VolumeUp", true, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
            val DriveFileMove: ImageVector by lazy { glyph("DriveFileMove", true, "M4.5 7 L10 7 L12 9.5 L19.5 9.5 L19.5 18.5 L4.5 18.5 L4.5 7", "M9 14.5 L15.5 14.5", "M13.5 12.2 L15.8 14.5 L13.5 16.8") }
            val KeyboardArrowLeft: ImageVector by lazy { glyph("KeyboardArrowLeft", true, "M14.5 6 L8.5 12 L14.5 18") }
            val KeyboardArrowRight: ImageVector by lazy { glyph("KeyboardArrowRight", true, "M9.5 6 L15.5 12 L9.5 18") }
            val Label: ImageVector by lazy { glyph("Label", true, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
            val Notes: ImageVector by lazy { glyph("Notes", true, "M8 4 L16 4 Q18.5 4 18.5 6.5 L18.5 18 Q18.5 20.5 16 20.5 L8 20.5 Q5.5 20.5 5.5 18 L5.5 6.5 Q5.5 4 8 4 Z", "M9 8.5 L15 8.5", "M9 12 L15 12", "M9 15.5 L13 15.5") }
            val OpenInNew: ImageVector by lazy { glyph("OpenInNew", true, "M10 5 L5 5 L5 19 L19 19 L19 14", "M14 5 L19 5 L19 10", "M19 5 L11.5 12.5") }
            val Sort: ImageVector by lazy { glyph("Sort", true, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
            val TrendingUp: ImageVector by lazy { glyph("TrendingUp", true, "M4 16.5 L9.5 11 L13.5 13.5 L19 7", "M14.5 6.8 L19.2 6.8 L19.2 11.5") }
        }

        object Outlined {
            val ArrowBack: ImageVector by lazy { glyph("ArrowBack", false, "M19.5 12 L5 12", "M10.5 6.5 L4.8 12 L10.5 17.5") }
            val Chat: ImageVector by lazy { glyph("Chat", false, "M7 5 L17 5 Q20 5 20 8 L20 13.5 Q20 16.5 17 16.5 L7 16.5 Q4 16.5 4 13.5 L4 8 Q4 5 7 5 Z", "M8 16.5 L8 20.5 L13 16.5", "!M7.4 10.8 A1.1 1.1 0 1 0 9.6 10.8 A1.1 1.1 0 1 0 7.4 10.8 Z", "!M10.9 10.8 A1.1 1.1 0 1 0 13.1 10.8 A1.1 1.1 0 1 0 10.9 10.8 Z", "!M14.4 10.8 A1.1 1.1 0 1 0 16.6 10.8 A1.1 1.1 0 1 0 14.4 10.8 Z") }
            val FormatListBulleted: ImageVector by lazy { glyph("FormatListBulleted", false, "!M3.95 7 A1.25 1.25 0 1 0 6.45 7 A1.25 1.25 0 1 0 3.95 7 Z", "!M3.95 12 A1.25 1.25 0 1 0 6.45 12 A1.25 1.25 0 1 0 3.95 12 Z", "!M3.95 17 A1.25 1.25 0 1 0 6.45 17 A1.25 1.25 0 1 0 3.95 17 Z", "M9.5 7 L20 7", "M9.5 12 L20 12", "M9.5 17 L20 17") }
            val Send: ImageVector by lazy { glyph("Send", false, "M20.5 4 L10.5 14", "M20.5 4 L14.5 20 L10.5 14 L4 10.5 L20.5 4") }
            val VolumeUp: ImageVector by lazy { glyph("VolumeUp", false, "M4.5 10 L8 10 L13 5.5 L13 18.5 L8 14 L4.5 14 L4.5 10", "M15.8 9 Q17.8 12 15.8 15", "M18.3 6.8 Q21.3 12 18.3 17.2") }
            val DriveFileMove: ImageVector by lazy { glyph("DriveFileMove", false, "M4.5 7 L10 7 L12 9.5 L19.5 9.5 L19.5 18.5 L4.5 18.5 L4.5 7", "M9 14.5 L15.5 14.5", "M13.5 12.2 L15.8 14.5 L13.5 16.8") }
            val KeyboardArrowLeft: ImageVector by lazy { glyph("KeyboardArrowLeft", false, "M14.5 6 L8.5 12 L14.5 18") }
            val KeyboardArrowRight: ImageVector by lazy { glyph("KeyboardArrowRight", false, "M9.5 6 L15.5 12 L9.5 18") }
            val Label: ImageVector by lazy { glyph("Label", false, "M4.5 4.5 L12 4.5 L19.5 12 L12 19.5 L4.5 12 L4.5 4.5", "!M7 8.3 A1.3 1.3 0 1 0 9.6 8.3 A1.3 1.3 0 1 0 7 8.3 Z") }
            val Notes: ImageVector by lazy { glyph("Notes", false, "M8 4 L16 4 Q18.5 4 18.5 6.5 L18.5 18 Q18.5 20.5 16 20.5 L8 20.5 Q5.5 20.5 5.5 18 L5.5 6.5 Q5.5 4 8 4 Z", "M9 8.5 L15 8.5", "M9 12 L15 12", "M9 15.5 L13 15.5") }
            val OpenInNew: ImageVector by lazy { glyph("OpenInNew", false, "M10 5 L5 5 L5 19 L19 19 L19 14", "M14 5 L19 5 L19 10", "M19 5 L11.5 12.5") }
            val Sort: ImageVector by lazy { glyph("Sort", false, "M6 5 L6 16", "M3.8 13.8 L6 16.5 L8.2 13.8", "M11 8 L19 8", "M11 12 L17 12", "M11 16 L15 16") }
            val TrendingUp: ImageVector by lazy { glyph("TrendingUp", false, "M4 16.5 L9.5 11 L13.5 13.5 L19 7", "M14.5 6.8 L19.2 6.8 L19.2 11.5") }
        }
    }

    /** Alias kept for the one call site that used the default weight. */
    object Default {
        val Close: ImageVector get() = Outlined.Close
    }

    /** Every glyph, both weights, for tests and the design catalogue. */
    val all: List<ImageVector> by lazy {
        listOf(
            Filled.AccessAlarm, Outlined.AccessAlarm,
            Filled.Add, Outlined.Add,
            Filled.AddToHomeScreen, Outlined.AddToHomeScreen,
            Filled.Alarm, Outlined.Alarm,
            Filled.AlarmAdd, Outlined.AlarmAdd,
            Filled.AlarmOff, Outlined.AlarmOff,
            Filled.Archive, Outlined.Archive,
            Filled.ArchiveLeaf, Outlined.ArchiveLeaf,
            Filled.ArrowBack, Outlined.ArrowBack,
            Filled.ArrowDownward, Outlined.ArrowDownward,
            Filled.ArrowUpward, Outlined.ArrowUpward,
            Filled.Assessment, Outlined.Assessment,
            Filled.AutoAwesome, Outlined.AutoAwesome,
            Filled.BackupLeaf, Outlined.BackupLeaf,
            Filled.BatteryLeaf, Outlined.BatteryLeaf,
            Filled.BatterySaver, Outlined.BatterySaver,
            Filled.Bedtime, Outlined.Bedtime,
            Filled.BellLeaf, Outlined.BellLeaf,
            Filled.BookLeaf, Outlined.BookLeaf,
            Filled.BrainLeaf, Outlined.BrainLeaf,
            Filled.BugLeaf, Outlined.BugLeaf,
            Filled.BugReport, Outlined.BugReport,
            Filled.Build, Outlined.Build,
            Filled.BulbLeaf, Outlined.BulbLeaf,
            Filled.CalendarLeaf, Outlined.CalendarLeaf,
            Filled.CalendarMonth, Outlined.CalendarMonth,
            Filled.CalendarToday, Outlined.CalendarToday,
            Filled.CalendarViewMonth, Outlined.CalendarViewMonth,
            Filled.CalendarViewWeek, Outlined.CalendarViewWeek,
            Filled.CameraLeaf, Outlined.CameraLeaf,
            Filled.CapLeaf, Outlined.CapLeaf,
            Filled.CartLeaf, Outlined.CartLeaf,
            Filled.ChartLeaf, Outlined.ChartLeaf,
            Filled.Chat, Outlined.Chat,
            Filled.ChatLeaf, Outlined.ChatLeaf,
            Filled.Check, Outlined.Check,
            Filled.CheckCircle, Outlined.CheckCircle,
            Filled.Checklist, Outlined.Checklist,
            Filled.ChecklistLeaf, Outlined.ChecklistLeaf,
            Filled.ChipLeaf, Outlined.ChipLeaf,
            Filled.ClockLeaf, Outlined.ClockLeaf,
            Filled.Close, Outlined.Close,
            Filled.CloudLeaf, Outlined.CloudLeaf,
            Filled.CloudUpload, Outlined.CloudUpload,
            Filled.Code, Outlined.Code,
            Filled.CodeLeaf, Outlined.CodeLeaf,
            Filled.CoinLeaf, Outlined.CoinLeaf,
            Filled.ContentCopy, Outlined.ContentCopy,
            Filled.Contrast, Outlined.Contrast,
            Filled.CopyLeaf, Outlined.CopyLeaf,
            Filled.CurrencyExchange, Outlined.CurrencyExchange,
            Filled.DarkMode, Outlined.DarkMode,
            Filled.DataUsage, Outlined.DataUsage,
            Filled.DatabaseLeaf, Outlined.DatabaseLeaf,
            Filled.DateRange, Outlined.DateRange,
            Filled.Delete, Outlined.Delete,
            Filled.DeleteForever, Outlined.DeleteForever,
            Filled.DeleteOutline, Outlined.DeleteOutline,
            Filled.DeleteSweep, Outlined.DeleteSweep,
            Filled.Description, Outlined.Description,
            Filled.DocLeaf, Outlined.DocLeaf,
            Filled.DoneAll, Outlined.DoneAll,
            Filled.Download, Outlined.Download,
            Filled.DownloadLeaf, Outlined.DownloadLeaf,
            Filled.DriveFileMove, Outlined.DriveFileMove,
            Filled.Edit, Outlined.Edit,
            Filled.EqLeaf, Outlined.EqLeaf,
            Filled.ErrorOutline, Outlined.ErrorOutline,
            Filled.Event, Outlined.Event,
            Filled.EventAvailable, Outlined.EventAvailable,
            Filled.EventBusy, Outlined.EventBusy,
            Filled.EventRepeat, Outlined.EventRepeat,
            Filled.ExpandLess, Outlined.ExpandLess,
            Filled.ExpandMore, Outlined.ExpandMore,
            Filled.EyeLeaf, Outlined.EyeLeaf,
            Filled.Favorite, Outlined.Favorite,
            Filled.FileDownload, Outlined.FileDownload,
            Filled.FileUpload, Outlined.FileUpload,
            Filled.FilterLeaf, Outlined.FilterLeaf,
            Filled.FilterList, Outlined.FilterList,
            Filled.Flag, Outlined.Flag,
            Filled.FlagLeaf, Outlined.FlagLeaf,
            Filled.FlameLeaf, Outlined.FlameLeaf,
            Filled.FolderLeaf, Outlined.FolderLeaf,
            Filled.FormatListBulleted, Outlined.FormatListBulleted,
            Filled.FullLeaf, Outlined.FullLeaf,
            Filled.Fullscreen, Outlined.Fullscreen,
            Filled.FullscreenExit, Outlined.FullscreenExit,
            Filled.GaugeLeaf, Outlined.GaugeLeaf,
            Filled.GearLeaf, Outlined.GearLeaf,
            Filled.GlobeLeaf, Outlined.GlobeLeaf,
            Filled.GraphicEq, Outlined.GraphicEq,
            Filled.GridLeaf, Outlined.GridLeaf,
            Filled.GridView, Outlined.GridView,
            Filled.HeartLeaf, Outlined.HeartLeaf,
            Filled.History, Outlined.History,
            Filled.HistoryLeaf, Outlined.HistoryLeaf,
            Filled.HomeLeaf, Outlined.HomeLeaf,
            Filled.HourglassEmpty, Outlined.HourglassEmpty,
            Filled.HourglassLeaf, Outlined.HourglassLeaf,
            Filled.Image, Outlined.Image,
            Filled.ImageLeaf, Outlined.ImageLeaf,
            Filled.Inbox, Outlined.Inbox,
            Filled.InboxLeaf, Outlined.InboxLeaf,
            Filled.Info, Outlined.Info,
            Filled.InfoLeaf, Outlined.InfoLeaf,
            Filled.Insights, Outlined.Insights,
            Filled.Key, Outlined.Key,
            Filled.KeyLeaf, Outlined.KeyLeaf,
            Filled.KeyboardArrowDown, Outlined.KeyboardArrowDown,
            Filled.KeyboardArrowLeft, Outlined.KeyboardArrowLeft,
            Filled.KeyboardArrowRight, Outlined.KeyboardArrowRight,
            Filled.KeyboardArrowUp, Outlined.KeyboardArrowUp,
            Filled.Label, Outlined.Label,
            Filled.Language, Outlined.Language,
            Filled.LayersLeaf, Outlined.LayersLeaf,
            Filled.Leaf, Outlined.Leaf,
            Filled.LeafCheck, Outlined.LeafCheck,
            Filled.LibraryAdd, Outlined.LibraryAdd,
            Filled.Lightbulb, Outlined.Lightbulb,
            Filled.ListLeaf, Outlined.ListLeaf,
            Filled.LocalFireDepartment, Outlined.LocalFireDepartment,
            Filled.Lock, Outlined.Lock,
            Filled.LockLeaf, Outlined.LockLeaf,
            Filled.LooksOne, Outlined.LooksOne,
            Filled.Memory, Outlined.Memory,
            Filled.MenuBook, Outlined.MenuBook,
            Filled.Mic, Outlined.Mic,
            Filled.MicLeaf, Outlined.MicLeaf,
            Filled.MoonLeaf, Outlined.MoonLeaf,
            Filled.MoreVert, Outlined.MoreVert,
            Filled.NewReleases, Outlined.NewReleases,
            Filled.Nightlight, Outlined.Nightlight,
            Filled.Notes, Outlined.Notes,
            Filled.NotificationsActive, Outlined.NotificationsActive,
            Filled.NotificationsOff, Outlined.NotificationsOff,
            Filled.OneLeaf, Outlined.OneLeaf,
            Filled.OpenInNew, Outlined.OpenInNew,
            Filled.Palette, Outlined.Palette,
            Filled.PaletteLeaf, Outlined.PaletteLeaf,
            Filled.Pause, Outlined.Pause,
            Filled.PauseCircle, Outlined.PauseCircle,
            Filled.Payments, Outlined.Payments,
            Filled.PencilLeaf, Outlined.PencilLeaf,
            Filled.Person, Outlined.Person,
            Filled.PersonLeaf, Outlined.PersonLeaf,
            Filled.PhotoCamera, Outlined.PhotoCamera,
            Filled.PinLeaf, Outlined.PinLeaf,
            Filled.PlayArrow, Outlined.PlayArrow,
            Filled.PlayCircle, Outlined.PlayCircle,
            Filled.Psychology, Outlined.Psychology,
            Filled.Public, Outlined.Public,
            Filled.PushPin, Outlined.PushPin,
            Filled.RadioButtonUnchecked, Outlined.RadioButtonUnchecked,
            Filled.Refresh, Outlined.Refresh,
            Filled.Remove, Outlined.Remove,
            Filled.RemoveDone, Outlined.RemoveDone,
            Filled.Repeat, Outlined.Repeat,
            Filled.Replay, Outlined.Replay,
            Filled.RestartAlt, Outlined.RestartAlt,
            Filled.Restore, Outlined.Restore,
            Filled.Schedule, Outlined.Schedule,
            Filled.School, Outlined.School,
            Filled.Search, Outlined.Search,
            Filled.SearchLeaf, Outlined.SearchLeaf,
            Filled.SearchOff, Outlined.SearchOff,
            Filled.Security, Outlined.Security,
            Filled.SelectAll, Outlined.SelectAll,
            Filled.SelectLeaf, Outlined.SelectLeaf,
            Filled.SelfImprovement, Outlined.SelfImprovement,
            Filled.Send, Outlined.Send,
            Filled.Settings, Outlined.Settings,
            Filled.SettingsBackupRestore, Outlined.SettingsBackupRestore,
            Filled.SettingsVoice, Outlined.SettingsVoice,
            Filled.Share, Outlined.Share,
            Filled.ShareLeaf, Outlined.ShareLeaf,
            Filled.Shield, Outlined.Shield,
            Filled.ShieldLeaf, Outlined.ShieldLeaf,
            Filled.ShoppingBag, Outlined.ShoppingBag,
            Filled.ShoppingCart, Outlined.ShoppingCart,
            Filled.SkipNext, Outlined.SkipNext,
            Filled.Sort, Outlined.Sort,
            Filled.SortLeaf, Outlined.SortLeaf,
            Filled.Spa, Outlined.Spa,
            Filled.SpaLeaf, Outlined.SpaLeaf,
            Filled.SparkleLeaf, Outlined.SparkleLeaf,
            Filled.Star, Outlined.Star,
            Filled.StarLeaf, Outlined.StarLeaf,
            Filled.StarOutline, Outlined.StarOutline,
            Filled.Stop, Outlined.Stop,
            Filled.StopCircle, Outlined.StopCircle,
            Filled.Storage, Outlined.Storage,
            Filled.SunLeaf, Outlined.SunLeaf,
            Filled.SwapVert, Outlined.SwapVert,
            Filled.SystemUpdate, Outlined.SystemUpdate,
            Filled.TagLeaf, Outlined.TagLeaf,
            Filled.TaskAlt, Outlined.TaskAlt,
            Filled.Timer, Outlined.Timer,
            Filled.TimerLeaf, Outlined.TimerLeaf,
            Filled.Today, Outlined.Today,
            Filled.TrashLeaf, Outlined.TrashLeaf,
            Filled.TrendingUp, Outlined.TrendingUp,
            Filled.Tune, Outlined.Tune,
            Filled.TuneLeaf, Outlined.TuneLeaf,
            Filled.Unarchive, Outlined.Unarchive,
            Filled.Upcoming, Outlined.Upcoming,
            Filled.Update, Outlined.Update,
            Filled.ViewAgenda, Outlined.ViewAgenda,
            Filled.Visibility, Outlined.Visibility,
            Filled.VisibilityOff, Outlined.VisibilityOff,
            Filled.VolumeLeaf, Outlined.VolumeLeaf,
            Filled.VolumeUp, Outlined.VolumeUp,
            Filled.WalletLeaf, Outlined.WalletLeaf,
            Filled.Wallpaper, Outlined.Wallpaper,
            Filled.WarningAmber, Outlined.WarningAmber,
            Filled.WbSunny, Outlined.WbSunny,
            Filled.WbTwilight, Outlined.WbTwilight,
            Filled.WeekLeaf, Outlined.WeekLeaf,
            Filled.Widgets, Outlined.Widgets,
            Filled.WidgetsLeaf, Outlined.WidgetsLeaf,
            Filled.WrenchLeaf, Outlined.WrenchLeaf
        )
    }
}

private val tokenRegex = Regex("[MLCQAZ]|-?\\d*\\.?\\d+")

/** Parses one compact subpath (absolute M/L/C/Q/A/Z) into vector nodes. */
private fun parseSubpath(spec: String): List<PathNode> {
    val tokens = tokenRegex.findAll(spec).map { it.value }.toList()
    val nodes = mutableListOf<PathNode>()
    var i = 0
    var command = "M"
    fun next(): Float = tokens[i++].toFloat()
    while (i < tokens.size) {
        val token = tokens[i]
        if (token.length == 1 && token[0].isLetter()) {
            command = token
            i++
            if (command == "Z") {
                nodes += PathNode.Close
                continue
            }
        }
        when (command) {
            "M" -> { nodes += PathNode.MoveTo(next(), next()); command = "L" }
            "L" -> nodes += PathNode.LineTo(next(), next())
            "Q" -> nodes += PathNode.QuadTo(next(), next(), next(), next())
            "C" -> nodes += PathNode.CurveTo(next(), next(), next(), next(), next(), next())
            "A" -> {
                val rx = next(); val ry = next(); val theta = next()
                val large = next() != 0f; val sweep = next() != 0f
                nodes += PathNode.ArcTo(rx, ry, theta, large, sweep, next(), next())
            }
            else -> error("Unsupported glyph command: $command")
        }
    }
    return nodes
}

/**
 * Builds one glyph. A subpath prefixed with "!" is a solid dot; a closed
 * subpath takes the soft tonal fill in the filled weight.
 */
private fun glyph(name: String, filled: Boolean, vararg subpaths: String): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    for (raw in subpaths) {
        val dot = raw.startsWith("!")
        val spec = if (dot) raw.drop(1) else raw
        val fill = when {
            dot -> SolidColor(Color.Black)
            filled && spec.trimEnd().endsWith("Z") -> SolidColor(Color.Black.copy(alpha = 0.20f))
            else -> null
        }
        builder.addPath(
            pathData = parseSubpath(spec),
            fill = fill,
            stroke = if (dot) null else SolidColor(Color.Black),
            strokeLineWidth = if (filled) 2.25f else 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}
