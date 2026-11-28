package com.arzabc.school.data

import java.time.LocalDate

data class BackupPayload(
    val schoolDays: Int,
    val schoolYear: SchoolYear,
    val weekBells: WeekBells,
    val subjectIcons: Map<String, String>,
    val lessons: List<Lesson>,
    val homework: List<Homework>,
)

object ScheduleBackup {
    private const val FORMAT = "diary-backup"
    private const val VERSION = 1

    fun encode(payload: BackupPayload): String = buildString {
        appendLine("{")
        appendLine("""  "format": "${escape(FORMAT)}",""")
        appendLine("""  "version": $VERSION,""")
        appendLine("""  "schoolDays": ${payload.schoolDays.coerceIn(5, 6)},""")
        appendLine("""  "schoolYear": { "startEpochDay": ${payload.schoolYear.start.toEpochDay()}, "endEpochDay": ${payload.schoolYear.end.toEpochDay()} },""")
        appendLine("""  "weekBells": {""")
        appendLine("""    "week": "${escape(payload.weekBells.week.encode())}",""")
        appendLine("""    "overrides": "${escape(payload.weekBells.encodeDays())}",""")
        appendLine("""    "setupDone": ${payload.weekBells.setupDone}""")
        appendLine("""  },""")

        appendLine("""  "subjectIcons": {""")
        val iconEntries = payload.subjectIcons.entries.sortedBy { it.key }
        iconEntries.forEachIndexed { idx, (subject, iconKey) ->
            val comma = if (idx < iconEntries.lastIndex) "," else ""
            appendLine("""    "${escape(subject)}": "${escape(iconKey)}"$comma""")
        }
        appendLine("""  },""")

        appendLine("""  "lessons": [""")
        val orderedLessons = payload.lessons.sortedWith(compareBy<Lesson> { it.dayOfWeek }.thenBy { it.period })
        orderedLessons.forEachIndexed { idx, lesson ->
            val comma = if (idx < orderedLessons.lastIndex) "," else ""
            appendLine(
                """    { "dayOfWeek": ${lesson.dayOfWeek}, "period": ${lesson.period}, "subject": "${escape(lesson.subject)}", "room": "${escape(lesson.room)}" }$comma""",
            )
        }
        appendLine("""  ],""")

        appendLine("""  "homework": [""")
        val orderedHw = payload.homework.sortedWith(compareBy<Homework> { it.epochDay }.thenBy { it.period })
        orderedHw.forEachIndexed { idx, hw ->
            val comma = if (idx < orderedHw.lastIndex) "," else ""
            appendLine(
                """    { "epochDay": ${hw.epochDay}, "period": ${hw.period}, "description": "${escape(hw.description)}", "isDone": ${hw.isDone}, "subject": "${escape(hw.subject)}" }$comma""",
            )
        }
        appendLine("""  ]""")
        append("}")
    }

    fun decode(raw: String): BackupPayload? = runCatching {
        val root = JsonReader(raw).readValue() as? Map<*, *> ?: return null
        if (root["format"] != FORMAT) return null

        val schoolDays = (root["schoolDays"] as? Number)?.toInt()?.coerceIn(5, 6) ?: 6

        val yearObj = root["schoolYear"] as? Map<*, *>
        val startEpoch = (yearObj?.get("startEpochDay") as? Number)?.toLong()
        val endEpoch = (yearObj?.get("endEpochDay") as? Number)?.toLong()
        val schoolYear = if (startEpoch != null && endEpoch != null) {
            SchoolYear(LocalDate.ofEpochDay(startEpoch), LocalDate.ofEpochDay(endEpoch)).normalized()
        } else {
            SchoolYear.academicFor()
        }

        val bellsObj = root["weekBells"] as? Map<*, *>
        val weekBells = if (bellsObj != null) {
            val week = BellSchedule.decode(bellsObj["week"] as? String)
            val overrides = WeekBells.decodeDays(bellsObj["overrides"] as? String)
            val setupDone = bellsObj["setupDone"] as? Boolean ?: true
            WeekBells(week = week, overrides = overrides, setupDone = setupDone)
        } else {
            WeekBells()
        }

        val iconsRaw = root["subjectIcons"] as? Map<*, *>
        val subjectIcons = linkedMapOf<String, String>()
        iconsRaw?.forEach { (k, v) ->
            val key = (k as? String)?.trim().orEmpty()
            val value = (v as? String)?.trim().orEmpty()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                subjectIcons[key] = value
            }
        }

        val seenLessons = linkedMapOf<Pair<Int, Int>, Lesson>()
        val lessonsList = root["lessons"] as? List<*>
        lessonsList?.forEach { entry ->
            val obj = entry as? Map<*, *> ?: return@forEach
            val day = (obj["dayOfWeek"] as? Number)?.toInt() ?: return@forEach
            if (day !in 1..6) return@forEach
            val period = (obj["period"] as? Number)?.toInt() ?: return@forEach
            if (period < 0) return@forEach
            val subject = (obj["subject"] as? String)?.trim().orEmpty()
            if (subject.isEmpty()) return@forEach
            val room = (obj["room"] as? String)?.trim().orEmpty()
            val slot = weekBells.forDay(day).of(period)
            seenLessons[day to period] = Lesson(
                id = 0,
                dayOfWeek = day,
                period = period,
                subject = subject,
                startTime = slot.start,
                endTime = slot.end,
                room = room,
            )
        }

        val seenHw = linkedMapOf<Pair<Long, Int>, Homework>()
        val hwList = root["homework"] as? List<*>
        hwList?.forEach { entry ->
            val obj = entry as? Map<*, *> ?: return@forEach
            val epochDay = (obj["epochDay"] as? Number)?.toLong() ?: return@forEach
            val period = (obj["period"] as? Number)?.toInt() ?: return@forEach
            if (period < 0) return@forEach
            val description = (obj["description"] as? String)?.trim().orEmpty()
            val isDone = obj["isDone"] as? Boolean ?: false
            val subject = (obj["subject"] as? String)?.trim().orEmpty()
            if (description.isEmpty() && subject.isEmpty()) return@forEach
            seenHw[epochDay to period] = Homework(
                id = 0,
                epochDay = epochDay,
                period = period,
                description = description,
                isDone = isDone,
                subject = subject,
            )
        }

        BackupPayload(
            schoolDays = schoolDays,
            schoolYear = schoolYear,
            weekBells = weekBells,
            subjectIcons = subjectIcons,
            lessons = seenLessons.values.toList(),
            homework = seenHw.values.toList(),
        )
    }.getOrNull()

    private fun escape(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
    }

    private class JsonReader(private val text: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= text.length) error("unexpected eof")
            return when (val ch = text[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readNumber()
                else -> error("unexpected char $ch")
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> error("expected , or }")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> error("expected , or ]")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < text.length) {
                val ch = text[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= text.length) error("unterminated escape")
                        when (val esc = text[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > text.length) error("bad unicode escape")
                                val hex = text.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("unknown escape $esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("unterminated string")
        }

        private fun readBoolean(): Boolean {
            return if (text.startsWith("true", pos)) {
                pos += 4
                true
            } else if (text.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("expected boolean")
            }
        }

        private fun readNull(): Any? {
            if (text.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("expected null")
        }

        private fun readNumber(): Number {
            val start = pos
            if (peek('-')) pos++
            while (pos < text.length && text[pos].isDigit()) pos++
            var isFloat = false
            if (pos < text.length && text[pos] == '.') {
                isFloat = true
                pos++
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            if (pos < text.length && (text[pos] == 'e' || text[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < text.length && (text[pos] == '+' || text[pos] == '-')) pos++
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            val rawNum = text.substring(start, pos)
            return if (isFloat) rawNum.toDouble() else rawNum.toLong()
        }

        private fun skipWhitespace() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }

        private fun peek(expected: Char): Boolean = pos < text.length && text[pos] == expected

        private fun expect(expected: Char) {
            if (pos >= text.length || text[pos] != expected) error("expected $expected")
            pos++
        }
    }
}
