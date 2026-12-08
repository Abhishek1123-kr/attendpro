package com.attendpro

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attendpro.data.local.AttendProDatabase
import com.attendpro.data.local.PendingScanEntity
import com.attendpro.domain.model.ScanOutcome
import com.attendpro.domain.model.ScanResultModel
import com.attendpro.domain.model.StudentItem
import com.attendpro.presentation.screens.InvalidBarcodeScreen
import com.attendpro.presentation.screens.LoginScreen
import com.attendpro.presentation.screens.ScanSuccessScreen
import com.attendpro.presentation.theme.AttendProTheme
import com.attendpro.presentation.viewmodel.AuthUiState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttendProUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loginScreenDisplaysSignInAndDemoRoleChips() {
        composeTestRule.setContent {
            AttendProTheme {
                LoginScreen(
                    authState = AuthUiState(),
                    currentBaseUrl = "http://10.0.2.2:8080/",
                    sessionExpired = false,
                    onDismissSessionExpired = {},
                    onLogin = { _, _ -> },
                    onUpdateBaseUrl = {},
                    onClearError = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Sign In to AttendPro").assertIsDisplayed()
        composeTestRule.onNodeWithText("CR").performClick()
        composeTestRule.onNodeWithText("cr.demo").assertIsDisplayed()
    }

    @Test
    fun scanSuccessScreenDisplaysStudentDetailsAndVerificationNotice() {
        val student = StudentItem(
            id = 1L,
            userId = 4L,
            fullName = "Aarav Sharma",
            enrollmentNumber = "24CSE001",
            rollNumber = "01",
            classId = 1L,
            className = "SE CSE",
            departmentId = 1L,
            departmentCode = "CSE",
            programId = 1L,
            programCode = "BTECH",
            semester = 4,
            division = "A",
            photoUrl = null,
            barcodeIdentifier = "AP-ID-CSE01",
            idCardVersion = 1,
            active = true,
            deactivatedReason = null
        )
        val result = ScanResultModel(
            outcome = ScanOutcome.MARKED_PRESENT,
            accepted = true,
            message = "Marked present",
            student = student,
            record = null,
            serverTimestamp = "2026-12-08T09:05:00Z",
            barcodeAttempted = "AP-ID-CSE01"
        )

        composeTestRule.setContent {
            AttendProTheme {
                ScanSuccessScreen(result = result, onScanNext = {}, onViewAttendanceList = {})
            }
        }

        composeTestRule.onNodeWithText("Attendance Marked PRESENT").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aarav Sharma").assertIsDisplayed()
        composeTestRule.onNodeWithText("Roll No: 01").assertIsDisplayed()
    }

    @Test
    fun invalidBarcodeScreenRendersRejectionOutcome() {
        val result = ScanResultModel(
            outcome = ScanOutcome.WRONG_CLASS,
            accepted = false,
            message = "Student belongs to SE CSE B, not SE CSE A",
            student = null,
            record = null,
            serverTimestamp = null,
            barcodeAttempted = "AP-ID-OTHER99"
        )
        composeTestRule.setContent {
            AttendProTheme {
                InvalidBarcodeScreen(result = result, onRetryScan = {}, onBackHome = {})
            }
        }
        composeTestRule.onNodeWithText("Scan Rejected").assertIsDisplayed()
        composeTestRule.onNodeWithText("WRONG_CLASS").assertIsDisplayed()
    }

    @Test
    fun roomDatabaseEnforcesIdempotencyKeyUniqueness() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AttendProDatabase::class.java).build()
        val dao = db.pendingScanDao()

        val first = PendingScanEntity(
            lectureSessionId = 1L,
            subjectLabel = "CS401",
            classLabel = "SE CSE A",
            barcodeIdentifier = "AP-ID-CSE01",
            idempotencyKey = "KEY-UNIQUE-1",
            capturedAtIso = "2026-12-08T09:00:00Z"
        )
        assertThat(dao.insert(first)).isGreaterThan(0L)
        assertThat(dao.insert(first)).isEqualTo(-1L)
        assertThat(dao.getPendingScans()).hasSize(1)
        db.close()
    }
}
