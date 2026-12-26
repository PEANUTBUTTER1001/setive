package com.setive.core.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.health.connect.HealthConnectManager
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSource
import com.setive.core.domain.health.LastData
import com.setive.core.domain.health.Speed
import com.setive.core.domain.health.WatchDetail
import com.setive.core.domain.health.WatchSleep
import com.setive.core.domain.health.WatchWeight
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.kilometerTimes
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlin.reflect.KClass
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Android 13까지 따로 설치하는 Health Connect 앱 */
private const val HEALTH_CONNECT = "com.google.android.apps.healthdata"

/** 권한 창과 Health Connect 화면을 여는 방법 */
object HealthPhone {
    val permissions = HealthItem.entries.map { it.permission }.toSet()
    val history = setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)

    fun permissionWindow(): ActivityResultContract<Set<String>, Set<String>> = PermissionController.createRequestPermissionResultContract()

    /** Android 14부터는 이 앱의 권한 화면을 바로 엶. 앱이 직접 열지 못하게 막은 휴대폰에서는 Health Connect의 첫 화면을 엶 */
    fun openSettings(context: Context) {
        val home = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return context.startActivity(home)
        try {
            context.startActivity(Intent(HealthConnectManager.ACTION_MANAGE_HEALTH_PERMISSIONS).putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName))
        } catch (_: SecurityException) {
            context.startActivity(home)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(home)
        }
    }

    /** Google Play의 Health Connect 화면. 설치한 뒤 처음 설정까지 이어짐 */
    fun store(context: Context): Intent = Intent(Intent.ACTION_VIEW, "market://details?id=$HEALTH_CONNECT&url=healthconnect%3A%2F%2Fonboarding".toUri())
        .setPackage("com.android.vending").putExtra("overlay", true).putExtra("callerId", context.packageName)
}

/** Health Connect에서 읽기만 함. 쓰기 권한은 요청하지 않음 */
internal class HealthConnectSource(private val context: Context, private val clock: Clock, private val io: CoroutineDispatcher) : HealthSource {
    private val names = mutableMapOf<String, String>()

    /** 운동을 남긴 앱. 거리와 심박도 그 앱이 남긴 것만 읽음 */
    @Volatile private var origins = emptyMap<String, DataOrigin>()

    override suspend fun access(): HealthAccess? = attempt("연결 상태를 확인하지 못함") {
        val app = when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthApp.Ready
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> if (isInstalled()) HealthApp.Outdated else HealthApp.Missing
            else -> HealthApp.Unsupported
        }
        // 설치 화면으로 보내도 Android 8에는 설치할 수 없음
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@attempt HealthAccess(HealthApp.Unsupported)
        if (app != HealthApp.Ready) return@attempt HealthAccess(app)
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        HealthAccess(
            app,
            HealthItem.entries.filter { it.permission in granted }.toSet(),
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted,
            client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE,
        )
    }

    override suspend fun read(from: Long, items: Set<HealthItem>): HealthData? = attempt("건강 데이터를 읽지 못함") {
        val client = HealthConnectClient.getOrCreate(context)
        val start = Instant.ofEpochMilli(from)
        HealthData(
            steps = if (HealthItem.Steps in items) client.steps(start) else emptyMap(),
            workouts = if (HealthItem.Exercise in items) client.workouts(start, items) else emptyList(),
            weights = client.weights(start, items),
            sleeps = if (HealthItem.Sleep in items) {
                client.all(SleepSessionRecord::class, start).map { WatchSleep(it.startTime.toEpochMilli(), it.endTime.toEpochMilli(), it.metadata.app) }
            } else {
                emptyList()
            },
            synced = listOfNotNull(
                if (HealthItem.Steps in items) client.last(StepsRecord::class, start)?.let { LastData(it.endTime.toEpochMilli(), it.metadata.app) } else null,
                if (HealthItem.HeartRate in items) client.last(HeartRateRecord::class, start)?.let { LastData(it.endTime.toEpochMilli(), it.metadata.app) } else null,
            ).maxByOrNull { it.at },
        )
    }

    /** 하루 걸음수. 여러 앱이 남긴 걸음은 Health Connect가 겹치지 않게 합침 */
    private suspend fun HealthConnectClient.steps(from: Instant): Map<LocalDate, Int> {
        val first = from.atZone(clock.zone).toLocalDate()
        val range = TimeRangeFilter.between(first.atStartOfDay(), LocalDate.now(clock).plusDays(1).atStartOfDay())
        return aggregateGroupByPeriod(AggregateGroupByPeriodRequest(setOf(StepsRecord.COUNT_TOTAL), range, Period.ofDays(1)))
            .mapNotNull { day -> day.result[StepsRecord.COUNT_TOTAL]?.let { day.startTime.toLocalDate() to it.toInt() } }.toMap()
    }

    /** 체중계는 체중과 체지방을 같은 시각으로 남김 */
    private suspend fun HealthConnectClient.weights(from: Instant, items: Set<HealthItem>): List<WatchWeight> {
        val fats = if (HealthItem.BodyFat in items) all(BodyFatRecord::class, from).associateBy { it.time.toEpochMilli() to it.metadata.dataOrigin.packageName } else emptyMap()
        val weights = if (HealthItem.Weight in items) all(WeightRecord::class, from).associateBy { it.time.toEpochMilli() to it.metadata.dataOrigin.packageName } else emptyMap()
        return (weights.keys + fats.keys).map { key -> WatchWeight(key.first, name(key.second), weights[key]?.weight?.inKilograms, fats[key]?.percentage?.value) }.sortedBy { it.at }
    }

    private suspend fun HealthConnectClient.workouts(from: Instant, items: Set<HealthItem>): List<WatchWorkout> {
        val sessions = all(ExerciseSessionRecord::class, from)
        origins = sessions.associate { it.metadata.id to it.metadata.dataOrigin }
        val cardio = sessions.filter { activity(it.exerciseType).cardio }
        val oxygen = mutableMapOf<String, Double>()
        if (HealthItem.Oxygen in items) all(Vo2MaxRecord::class, from).sortedBy { it.time }.forEach { measured ->
            val same = cardio.filter { it.metadata.dataOrigin == measured.metadata.dataOrigin }
            measuredIn(measured.time.toEpochMilli(), same.map { it.startTime.toEpochMilli()..it.endTime.toEpochMilli() })?.let { oxygen[same[it].metadata.id] = measured.vo2MillilitersPerMinuteKilogram }
        }
        return sessions.map { session ->
            WatchWorkout(
                session.metadata.id, activity(session.exerciseType), session.startTime.toEpochMilli(), session.endTime.toEpochMilli(), session.metadata.app,
                oxygen = oxygen[session.metadata.id],
            )
        }
    }

    override suspend fun details(workouts: List<WatchWorkout>, items: Set<HealthItem>): Map<String, WatchDetail>? = attempt("운동의 거리와 심박을 읽지 못함") {
        val client = HealthConnectClient.getOrCreate(context)
        coroutineScope { workouts.map { async { it.id to client.detail(it, items) } }.awaitAll() }.toMap()
    }

    private suspend fun HealthConnectClient.detail(workout: WatchWorkout, items: Set<HealthItem>): WatchDetail {
        val origin = setOfNotNull(origins[workout.id])
        val metrics = buildSet<AggregateMetric<*>> {
            if (HealthItem.Distance in items) add(DistanceRecord.DISTANCE_TOTAL)
            if (HealthItem.HeartRate in items) {
                add(HeartRateRecord.BPM_AVG)
                add(HeartRateRecord.BPM_MAX)
            }
        }
        val sum = if (metrics.isEmpty()) null else aggregate(AggregateRequest(metrics, workout.range(), origin))
        // 합계로 물으면 재지 않은 운동에도 기초 대사량으로 어림한 값을 주므로, 남긴 기록만 직접 더함
        val calories = if (HealthItem.Calories !in items) emptyList() else {
            readRecords(ReadRecordsRequest(TotalCaloriesBurnedRecord::class, workout.range(EDGE), origin)).records
                .filter { it.startTime.toEpochMilli() >= workout.startAt - EDGE && it.endTime.toEpochMilli() <= workout.endAt + EDGE }
        }
        return WatchDetail(
            meters = sum?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters?.takeIf { it > 0 },
            calories = calories.sumOf { it.energy.inKilocalories }.roundToInt().takeIf { it > 0 },
            heartRate = sum?.get(HeartRateRecord.BPM_AVG)?.toInt(),
            maxHeartRate = sum?.get(HeartRateRecord.BPM_MAX)?.toInt(),
        )
    }

    override suspend fun splits(workout: WatchWorkout): List<Int>? = attempt("운동의 속도를 읽지 못함") {
        val client = HealthConnectClient.getOrCreate(context)
        val speeds = client.all(SpeedRecord::class, workout.range(), setOfNotNull(origins[workout.id])).flatMap { it.samples }
        kilometerTimes(speeds.map { Speed(it.time.toEpochMilli(), it.speed.inMetersPerSecond) }, workout.startAt, workout.endAt, workout.meters)
    }

    private fun WatchWorkout.range(edge: Long = 0) = TimeRangeFilter.between(Instant.ofEpochMilli(startAt - edge), Instant.ofEpochMilli(endAt + edge))

    private suspend fun <T : Record> HealthConnectClient.all(type: KClass<T>, from: Instant): List<T> = all(type, TimeRangeFilter.after(from), emptySet())

    private suspend fun <T : Record> HealthConnectClient.all(type: KClass<T>, range: TimeRangeFilter, origins: Set<DataOrigin>): List<T> = buildList {
        var page: String? = null
        do {
            val response = readRecords(ReadRecordsRequest(type, range, origins, pageToken = page))
            addAll(response.records)
            page = response.pageToken
        } while (!page.isNullOrEmpty())
    }

    private suspend fun <T : Record> HealthConnectClient.last(type: KClass<T>, from: Instant): T? =
        readRecords(ReadRecordsRequest(type, TimeRangeFilter.after(from), ascendingOrder = false, pageSize = 1)).records.firstOrNull()

    private val Metadata.app get() = name(dataOrigin.packageName)

    /** 자료를 남긴 앱의 이름. Android 14부터는 휴대폰이 직접 센 걸음도 들어 있음 */
    private fun name(app: String) = names.getOrPut(app) {
        if (app == "android") return@getOrPut "이 휴대폰"
        try {
            context.packageManager.run { getApplicationLabel(getApplicationInfo(app, 0)).toString() }
        } catch (_: PackageManager.NameNotFoundException) {
            "다른 앱"
        }
    }

    private fun isInstalled() = try {
        context.packageManager.getPackageInfo(HEALTH_CONNECT, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** 휴대폰의 Health Connect가 답하지 않거나 그 사이 권한이 바뀌어도 앱은 그대로 동작 */
    private suspend fun <T> attempt(problem: String, act: suspend () -> T): T? = withContext(io) {
        try {
            act()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("Setive", problem, error)
            null
        }
    }

    private companion object {
        /** 운동과 칼로리의 시각이 조금 어긋나도 같은 운동으로 보는 폭 */
        const val EDGE = 60_000L
    }
}

/** [at]에 잰 최대산소섭취량이 어느 운동의 값인지. 끝난 뒤 한 시간까지의 시각으로 남기도 하므로, 그 앞에 시작한 운동 가운데 마지막 것 */
internal fun measuredIn(at: Long, workouts: List<LongRange>): Int? =
    workouts.indices.filter { at >= workouts[it].first && at <= workouts[it].last + OXYGEN_DELAY_MS }.maxByOrNull { workouts[it].first }

private const val OXYGEN_DELAY_MS = 3_600_000L

/** 휴대폰의 권한 창에 넘기는 이름 */
val HealthItem.permission: String
    get() = HealthPermission.getReadPermission(
        when (this) {
            HealthItem.Steps -> StepsRecord::class
            HealthItem.Exercise -> ExerciseSessionRecord::class
            HealthItem.Distance -> DistanceRecord::class
            HealthItem.Speed -> SpeedRecord::class
            HealthItem.Calories -> TotalCaloriesBurnedRecord::class
            HealthItem.Oxygen -> Vo2MaxRecord::class
            HealthItem.HeartRate -> HeartRateRecord::class
            HealthItem.Weight -> WeightRecord::class
            HealthItem.BodyFat -> BodyFatRecord::class
            HealthItem.Sleep -> SleepSessionRecord::class
        },
    )

internal fun activity(type: Int) = when (type) {
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> Activity.Run
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> Activity.Treadmill
    ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> Activity.Walk
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING, ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> Activity.Bike
    ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> Activity.Swim
    ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING, ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> Activity.Lift
    ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> Activity.Hike
    ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> Activity.Elliptical
    ExerciseSessionRecord.EXERCISE_TYPE_ROWING, ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> Activity.Row
    ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING, ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE -> Activity.Stairs
    else -> Activity.Other
}
