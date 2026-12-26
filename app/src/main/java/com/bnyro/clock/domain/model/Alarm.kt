package com.bnyro.clock.domain.model

import androidx.room.ColumnInfo
import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.bnyro.clock.ui.theme.DefaultLabelColor
import java.time.LocalDate

/**
 * @property time The time of the day in milliseconds.
 * @property days The days of the week to ring the alarm on weekly repeats. Sunday-0, Monday-1 ,... ,Saturday-6
 * @property snoozeMinutes How long the snooze should last in minutes (default 10).
 * @property autoSnoozeEnabled Whether a missed alarm snoozes itself, if snoozing is enabled.
 * @property autoSnoozeCount How often the ringing occurrence has snoozed itself in a row.
 * @property startDate The first day the alarm can ring, as an epoch day.
 * @property repeatInterval How many [repeatUnit]s lie between the starts of two repetitions.
 * @property repeatDuration How many [repeatDurationUnit]s a repetition keeps ringing for, or null
 * to ring on its first day alone.
 * @property endDate The last day the alarm can ring, as an epoch day, or null if it never ends.
 * @property endOccurrences How often the alarm rings before it turns off, or null if it never ends.
 * @property advanced Whether the alarm was written in the editor that can describe a whole
 * repetition, and so is edited there again.
 */
@Serializable
@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var time: Long,
    var label: String? = null,
    @ColumnInfo(defaultValue = "0") var labelColor: Int = DefaultLabelColor,
    var enabled: Boolean = false,
    var days: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6),
    var vibrate: Boolean = true,
    var soundName: String? = null,
    var soundUri: String? = null,
    @ColumnInfo(defaultValue = "1") var snoozeEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "10") var snoozeMinutes: Int = 10,
    @ColumnInfo(defaultValue = "NULL") var snoozedUntil: Long? = null,
    @ColumnInfo(defaultValue = "1") var soundEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0,1000,1000,1000,1000") var vibrationPattern: List<Int> = listOf(0, 1000, 1000, 1000, 1000),
    @ColumnInfo(defaultValue = "Default") var vibrationPatternName: String = "Default",
    @ColumnInfo(defaultValue = "NULL") var dismissedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") var startDate: Long = LocalDate.now().toEpochDay(),
    @ColumnInfo(defaultValue = "1") var repeatInterval: Int = 1,
    @ColumnInfo(defaultValue = "WEEK") var repeatUnit: RepeatUnit = RepeatUnit.WEEK,
    @ColumnInfo(defaultValue = "DAY_OF_MONTH") var repeatAnchor: RepeatAnchor = RepeatAnchor.DAY_OF_MONTH,
    @ColumnInfo(defaultValue = "NULL") var repeatDuration: Int? = null,
    @ColumnInfo(defaultValue = "DAY") var repeatDurationUnit: RepeatUnit = RepeatUnit.DAY,
    @ColumnInfo(defaultValue = "NULL") var endDate: Long? = null,
    @ColumnInfo(defaultValue = "NULL") var endOccurrences: Int? = null,
    @ColumnInfo(defaultValue = "0") var advanced: Boolean = false,
    @ColumnInfo(defaultValue = "0") var autoSnoozeEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0") var autoSnoozeCount: Int = 0,
) {
    @Ignore
    @kotlinx.serialization.Transient
    val isWeekends: Boolean = days == listOf(0, 6)

    @Ignore
    @kotlinx.serialization.Transient
    val isWeekdays: Boolean = days == listOf(1, 2, 3, 4, 5)

    @Ignore
    @kotlinx.serialization.Transient
    val isRepeatEveryday: Boolean = days.size == 7

    @Ignore
    @kotlinx.serialization.Transient
    val isOneTime: Boolean = endOccurrences == 1

    val shouldAutoSnooze: Boolean
        get() = snoozeEnabled && autoSnoozeEnabled && autoSnoozeCount < MAX_AUTO_SNOOZES

    companion object {
        const val MAX_AUTO_SNOOZES = 3
    }
}