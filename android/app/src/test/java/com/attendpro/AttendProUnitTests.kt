package com.attendpro

import com.attendpro.core.ApiResult
import com.attendpro.data.local.PendingScanDao
import com.attendpro.data.local.PendingScanEntity
import com.attendpro.data.remote.AttendProApi
import com.attendpro.data.remote.dto.LoginRequestDto
import com.attendpro.data.repository.AttendanceRepository
import com.attendpro.data.repository.safeApiCall
import com.attendpro.data.repository.toDomain
import com.attendpro.domain.model.*
import com.attendpro.navigation.Routes
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AttendProUnitTests {

    private lateinit var server: MockWebServer
    private lateinit var api: AttendProApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AttendProApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun roleBasedRoutingMapsEachRoleToDedicatedDashboard() {
        assertThat(Routes.dashboardFor(UserRole.ADMIN)).isEqualTo(Routes.ADMIN_DASHBOARD)
        assertThat(Routes.dashboardFor(UserRole.FACULTY)).isEqualTo(Routes.FACULTY_DASHBOARD)
        assertThat(Routes.dashboardFor(UserRole.CR)).isEqualTo(Routes.CR_DASHBOARD)
        assertThat(Routes.dashboardFor(UserRole.STUDENT)).isEqualTo(Routes.STUDENT_DASHBOARD)
    }

    @Test
    fun loginApiDeserializesJwtSessionAndUserRole() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "jwt-access-123",
                      "refreshToken": "jwt-refresh-456",
                      "tokenType": "Bearer",
                      "expiresInSeconds": 900,
                      "user": {
                        "id": 3,
                        "institutionId": 1,
                        "institutionName": "AttendPro Institute",
                        "username": "cr.demo",
                        "email": "cr@attendpro.local",
                        "fullName": "Rohan Kulkarni",
                        "phone": null,
                        "role": "CR",
                        "active": true,
                        "studentId": 1,
                        "facultyId": null,
                        "assignedClassId": 1,
                        "assignedClassName": "CSE-4A",
                        "lastLoginAt": null
                      }
                    }
                    """.trimIndent()
                )
        )

        val result = safeApiCall({ api.login(LoginRequestDto("cr.demo", "DemoPass")) }) { dto ->
            dto.accessToken to dto.user.toDomain()
        }

        assertThat(result).isInstanceOf(ApiResult.Success::class.java)
        val (token, profile) = (result as ApiResult.Success).data
        assertThat(token).isEqualTo("jwt-access-123")
        assertThat(profile.role).isEqualTo(UserRole.CR)
        assertThat(profile.assignedClassName).isEqualTo("CSE-4A")
    }

    @Test
    fun failedLoginReturnsCleanApiErrorWithoutCrashing() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"status":401,"code":"UNAUTHORIZED","message":"Invalid username or password"}""")
        )

        val result = safeApiCall({ api.login(LoginRequestDto("bad", "wrong")) }) { it }
        assertThat(result).isInstanceOf(ApiResult.Error::class.java)
        val err = result as ApiResult.Error
        assertThat(err.code).isEqualTo("UNAUTHORIZED")
        assertThat(err.message).contains("Invalid username or password")
    }

    @Test
    fun offlineScanQueuesIntoPendingSyncAndBatchSyncReconciles() = runTest {
        val fakeDao = FakePendingScanDao()
        val repo = AttendanceRepository(api, fakeDao)
        val sampleSession = LectureSessionItem(
            id = 10L,
            classSubjectId = 1L,
            classId = 1L,
            className = "SE CSE",
            division = "A",
            semester = 4,
            subjectCode = "CS401",
            subjectName = "Data Structures",
            facultyName = "Dr. Sharma",
            sessionDate = "2026-12-08",
            startTime = "09:00",
            endTime = "10:00",
            topic = "Trees",
            status = LectureStatus.OPEN,
            lockedAt = null,
            lockReason = null,
            reopenReason = null,
            totalStudents = 60,
            presentScannedCount = 0,
            eventApprovedCount = 0,
            absentCount = 0,
            pendingReviewCount = 0,
            attendancePercentage = 0.0
        )

        // Simulate network down by shutting down server temporarily for scan
        server.shutdown()
        val offlineRes = repo.scanBarcode(sampleSession, "AP-ID-CSE01")
        assertThat(offlineRes).isInstanceOf(ApiResult.Success::class.java)
        val scanOutcome = (offlineRes as ApiResult.Success).data
        assertThat(scanOutcome.outcome).isEqualTo(ScanOutcome.PENDING_SYNC)
        assertThat(scanOutcome.accepted).isFalse()

        val queued = fakeDao.getPendingScans()
        assertThat(queued).hasSize(1)
        assertThat(queued.first().barcodeIdentifier).isEqualTo("AP-ID-CSE01")
        assertThat(queued.first().syncStatus).isEqualTo(PendingScanEntity.STATUS_PENDING_SYNC)

        // Bring up a fresh server to verify offline batch sync
        val onlineServer = MockWebServer()
        onlineServer.start()
        val onlineApi = Retrofit.Builder()
            .baseUrl(onlineServer.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AttendProApi::class.java)
        val onlineRepo = AttendanceRepository(onlineApi, fakeDao)

        val key = queued.first().idempotencyKey
        onlineServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "totalSubmitted": 1,
                      "acceptedCount": 1,
                      "duplicateCount": 0,
                      "rejectedCount": 0,
                      "results": [
                        {
                          "idempotencyKey": "$key",
                          "barcodeIdentifier": "AP-ID-CSE01",
                          "result": {
                            "outcome": "MARKED_PRESENT",
                            "accepted": true,
                            "message": "Attendance marked",
                            "record": null,
                            "student": null,
                            "serverTimestamp": "2026-12-08T09:10:00Z"
                          }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val syncRes = onlineRepo.syncPendingScans()
        assertThat(syncRes).isInstanceOf(ApiResult.Success::class.java)
        assertThat((syncRes as ApiResult.Success).data.acceptedCount).isEqualTo(1)
        assertThat(fakeDao.getPendingScans()).isEmpty()
        onlineServer.shutdown()
    }
}

private class FakePendingScanDao : PendingScanDao {
    private val items = MutableStateFlow<List<PendingScanEntity>>(emptyList())
    private var seq = 1L

    override suspend fun insert(scan: PendingScanEntity): Long {
        if (items.value.any { it.idempotencyKey == scan.idempotencyKey }) return -1L
        val inserted = scan.copy(id = seq++)
        items.value = listOf(inserted) + items.value
        return inserted.id
    }

    override fun observeAll(): Flow<List<PendingScanEntity>> = items

    override suspend fun getPendingScans(): List<PendingScanEntity> =
        items.value.filter { it.syncStatus == PendingScanEntity.STATUS_PENDING_SYNC }

    override fun observePendingCount(): Flow<Int> =
        items.map { list -> list.count { it.syncStatus == PendingScanEntity.STATUS_PENDING_SYNC } }

    override suspend fun updateSyncResult(key: String, status: String, message: String?) {
        items.value = items.value.map {
            if (it.idempotencyKey == key) it.copy(syncStatus = status, serverMessage = message) else it
        }
    }

    override suspend fun clearProcessed() {
        items.value = items.value.filter { it.syncStatus == PendingScanEntity.STATUS_PENDING_SYNC }
    }
}
