package com.arzabc.school

import com.arzabc.school.data.BackupPayload
import com.arzabc.school.data.BellPeriod
import com.arzabc.school.data.BellRecipe
import com.arzabc.school.data.BellSchedule
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Homework
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.NowStatus
import com.arzabc.school.data.ScheduleBackup
import com.arzabc.school.data.SchedulePayload
import com.arzabc.school.data.ScheduleText
import com.arzabc.school.data.SchoolYear
import com.arzabc.school.data.SpecialBreak
import com.arzabc.school.data.SubjectIcon
import com.arzabc.school.data.WeekBells
import com.arzabc.school.data.formatCountdownHms
import com.arzabc.school.data.lessonSpanProgress
import com.arzabc.school.data.nowStatus
import com.arzabc.school.data.subjectFor
import com.arzabc.school.update.GitHubUpdate
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryUnitTests {

    @Test
    fun bellRecipeBuildsCustomShiftWithSpecialBreak() {
        val schedule = BellRecipe(
            firstStart = "13:15",
            lessonMinutes = 40,
            breakMinutes = 10,
            specialBreaks = listOf(SpecialBreak(afterPeriod = 2, minutes = 20)),
        ).build()

        assertEquals(BellPeriod("13:15", "13:55"), schedule.of(1))
        assertEquals(BellPeriod("14:05", "14:45"), schedule.of(2))
        // 20-minute break after period 2
        assertEquals(BellPeriod("15:05", "15:45"), schedule.of(3))

        val roundTrip = BellSchedule.decode(schedule.encode())
        assertEquals(schedule.periods, roundTrip.periods)
    }

    @Test
    fun bellScheduleHandlesZeroAndExtendedPeriods() {
        val defaults = BellSchedule.defaults()
        val p0 = defaults.of(0)
        val p9 = defaults.of(9)
        assertTrue(p0.start < p0.end)
        assertTrue(p9.start > defaults.of(8).end)
    }

    @Test
    fun nowStatusTransitionsAcrossSchoolDay() {
        val bells = BellSchedule.defaults()
        val monday = LocalDate.of(2026, 9, 7) // Monday
        val lessons = listOf(
            Lesson(dayOfWeek = 1, period = 1, subject = "Алгебра", room = "204"),
            Lesson(dayOfWeek = 1, period = 2, subject = "Физика", room = "312"),
        )

        val before = nowStatus(monday, LocalTime.of(7, 45), lessons, bells, schoolDays = 6)
        assertTrue(before is NowStatus.Before)
        assertEquals(15, (before as NowStatus.Before).minutes)
        assertEquals(2, before.remaining.size)

        val inLesson = nowStatus(monday, LocalTime.of(8, 20), lessons, bells, schoolDays = 6)
        assertTrue(inLesson is NowStatus.InLesson)
        val current = inLesson as NowStatus.InLesson
        assertEquals("Алгебра", current.current.subject)
        assertTrue(lessonSpanProgress(current.current, LocalTime.of(8, 20)) > 0.4f)

        val inBreak = nowStatus(monday, LocalTime.of(8, 50), lessons, bells, schoolDays = 6)
        assertTrue(inBreak is NowStatus.InBreak)
        assertEquals(1, (inBreak as NowStatus.InBreak).afterPeriod)
        assertEquals("Физика", inBreak.next.subject)

        val after = nowStatus(monday, LocalTime.of(10, 0), lessons, bells, schoolDays = 6)
        assertTrue(after is NowStatus.After)

        val saturday5Day = nowStatus(LocalDate.of(2026, 9, 12), LocalTime.of(9, 0), lessons, bells, schoolDays = 5)
        assertEquals(NowStatus.Sunday, saturday5Day)
    }

    @Test
    fun countdownFormattingCoversSecondsMinutesAndHours() {
        assertEquals("00:00", formatCountdownHms(-5L))
        assertEquals("00:09", formatCountdownHms(9L))
        assertEquals("05:12", formatCountdownHms(312L))
        assertEquals("1:01:05", formatCountdownHms(3665L))
    }

    @Test
    fun shiftSchoolDaySkipsWeekendsByWeekLength() {
        val friday = LocalDate.of(2026, 9, 11)
        val monday = LocalDate.of(2026, 9, 14)

        assertEquals(monday, Dates.shiftSchoolDay(friday, days = 1, schoolDays = 5))
        assertEquals(friday, Dates.shiftSchoolDay(monday, days = -1, schoolDays = 5))

        val saturday = LocalDate.of(2026, 9, 12)
        assertEquals(saturday, Dates.shiftSchoolDay(friday, days = 1, schoolDays = 6))
        assertEquals(monday, Dates.shiftSchoolDay(saturday, days = 1, schoolDays = 6))
    }

    @Test
    fun homeworkPickDatesSpanFourWeeksAndMatchDaySubject() {
        val monday = LocalDate.of(2026, 9, 7)
        val upcomingMondays = Dates.datesForHomeworkPick(dayOfWeek = 1, from = monday, weeks = 4)
        assertEquals(4, upcomingMondays.size)
        assertEquals(monday.plusWeeks(3), upcomingMondays.last())

        val tuesday = LocalDate.of(2026, 9, 8)
        val lessons = listOf(
            Lesson(dayOfWeek = 1, period = 1, subject = "Алгебра"),
            Lesson(dayOfWeek = 2, period = 1, subject = "История"),
        )
        val hwOnTuesdayPeriod1 = Homework(
            epochDay = tuesday.toEpochDay(),
            period = 1,
            description = "§4",
        )
        assertEquals("История", subjectFor(hwOnTuesdayPeriod1, lessons))

        val explicitSubjectHw = Homework(
            epochDay = tuesday.toEpochDay(),
            period = 0,
            description = "Подготовить доклад",
            subject = "Биология",
        )
        assertEquals("Биология", subjectFor(explicitSubjectHw, lessons))
    }

    @Test
    fun scheduleTextEncodesAndDecodesDayAndWeek() {
        val bells = BellSchedule.defaults()
        val mondayLessons = listOf(
            Lesson(dayOfWeek = 1, period = 1, subject = "Русский язык", room = "101"),
            Lesson(dayOfWeek = 1, period = 2, subject = "Информатика", room = "404"),
        )
        val dayText = ScheduleText.encodeDay(
            dayOfWeek = 1,
            lessons = mondayLessons,
            bells = bells,
            weekdayTitle = "Понедельник",
        )
        val decodedDay = ScheduleText.decode(dayText) as? SchedulePayload.Day
        assertNotNull(decodedDay)
        assertEquals(1, decodedDay!!.value.dayOfWeek)
        assertEquals(listOf("Русский язык", "Информатика"), decodedDay.value.lessons.map { it.subject })

        val fridayOverride = bells.replacing(1, start = "09:00", end = "09:45")
        val weekBells = WeekBells(week = bells, overrides = mapOf(5 to fridayOverride), setupDone = true)
        val weekLessons = mondayLessons + Lesson(dayOfWeek = 5, period = 1, subject = "История")
        val weekText = ScheduleText.encodeWeek(
            schoolDays = 5,
            lessons = weekLessons,
            weekBells = weekBells,
            dayTitle = { "День $it" },
        )
        val decodedWeek = ScheduleText.decode(weekText) as? SchedulePayload.Week
        assertNotNull(decodedWeek)
        assertEquals(5, decodedWeek!!.value.schoolDays)
        assertEquals("09:00", decodedWeek.value.weekBells.forDay(5).of(1).start)
        assertEquals(3, decodedWeek.value.lessons.size)
        assertNull(ScheduleText.decode("просто произвольный текст"))
    }

    @Test
    fun subjectIconResolvesRussianEnglishAndCaseInsensitiveCustomMap() {
        assertEquals(SubjectIcon.ATOM, SubjectIcon.defaultFor("Физика"))
        assertEquals(SubjectIcon.ATOM, SubjectIcon.defaultFor("Physics"))
        assertEquals(SubjectIcon.COMPUTER, SubjectIcon.defaultFor("Computer Science"))
        assertEquals(SubjectIcon.BALL, SubjectIcon.defaultFor("PE"))

        val custom = mapOf("Физика" to "computer")
        assertEquals(SubjectIcon.COMPUTER, SubjectIcon.resolve("физика", custom))
        assertEquals(SubjectIcon.COMPUTER, SubjectIcon.resolve("  ФИЗИКА ", custom))
    }

    @Test
    fun gitHubVersionComparisonHandlesMultiDigitSegments() {
        assertTrue(GitHubUpdate.compareVersionName("2.6", "2.5") > 0)
        assertTrue(GitHubUpdate.compareVersionName("2.10", "2.9") > 0)
        assertTrue(GitHubUpdate.compareVersionName("2.5.1", "2.5") > 0)
        assertEquals(0, GitHubUpdate.compareVersionName("2.5", "2.5.0"))
        assertTrue(GitHubUpdate.compareVersionName("2.4", "2.5") < 0)
    }

    @Test
    fun scheduleBackupRoundTripsEscapedCyrillicAndRejectsInvalidInput() {
        val baseBells = BellRecipe(firstStart = "08:30", lessonMinutes = 40, breakMinutes = 10).build()
        val weekBells = WeekBells(
            week = baseBells,
            overrides = mapOf(5 to baseBells.replacing(1, start = "09:00", end = "09:40")),
            setupDone = true,
        )
        val original = BackupPayload(
            schoolDays = 5,
            schoolYear = SchoolYear(LocalDate.of(2026, 9, 1), LocalDate.of(2027, 5, 31)),
            weekBells = weekBells,
            subjectIcons = mapOf("Литература" to "book", "Робототехника" to "computer"),
            lessons = listOf(
                Lesson(dayOfWeek = 1, period = 1, subject = "Литература", room = """205 "А" \ 2"""),
                Lesson(dayOfWeek = 5, period = 1, subject = "Информатика", room = "401"),
            ),
            homework = listOf(
                Homework(
                    epochDay = LocalDate.of(2026, 9, 14).toEpochDay(),
                    period = 1,
                    description = "Прочитать \"Войну и мир\"\nстр. 12–18",
                    isDone = true,
                    subject = "Литература",
                ),
                Homework(
                    epochDay = LocalDate.of(2026, 9, 15).toEpochDay(),
                    period = 0,
                    description = "Принести справку",
                    isDone = false,
                    subject = "Классный час",
                ),
            ),
        )

        val encoded = ScheduleBackup.encode(original)
        val decoded = ScheduleBackup.decode(encoded)
        assertNotNull(decoded)
        decoded!!

        assertEquals(original.schoolDays, decoded.schoolDays)
        assertEquals(original.schoolYear, decoded.schoolYear)
        assertEquals(original.weekBells.setupDone, decoded.weekBells.setupDone)
        assertEquals("09:00", decoded.weekBells.forDay(5).of(1).start)
        assertEquals(original.subjectIcons, decoded.subjectIcons)
        assertEquals(2, decoded.lessons.size)
        assertEquals("""205 "А" \ 2""", decoded.lessons.first().room)
        assertEquals("08:30", decoded.lessons.first().startTime)
        assertEquals("09:00", decoded.lessons.last().startTime)
        assertEquals(2, decoded.homework.size)
        assertEquals("Прочитать \"Войну и мир\"\nстр. 12–18", decoded.homework.first().description)
        assertTrue(decoded.homework.first().isDone)
        assertEquals(0, decoded.homework.last().period)
        assertEquals("Классный час", decoded.homework.last().subject)

        assertNull(ScheduleBackup.decode("""{"format":"other"}"""))
        assertNull(ScheduleBackup.decode("{broken json"))
        assertNull(ScheduleBackup.decode(""))
    }
}
