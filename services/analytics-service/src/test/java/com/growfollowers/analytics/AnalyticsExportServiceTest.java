
package com.growfollowers.analytics;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;
import com.growfollowers.analytics.service.AnalyticsExportService;
import com.growfollowers.analytics.service.ScheduledAnalyticsService;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsExportServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long CONNECTED_ACCOUNT_ID = 5L;
    private static final Long DISCONNECTED_ACCOUNT_ID = 2L;

    @Mock
    private AnalyticsSnapshotRepository repository;

    @Mock
    private ScheduledAnalyticsService scheduledAnalyticsService;

    private AnalyticsExportService service;

    private AnalyticsSnapshot connectedSnapshot;
    private AnalyticsSnapshot disconnectedSnapshot;
    private AnalyticsSnapshot unverifiedSnapshot;

    @BeforeEach
    void setUp() {

        service = new AnalyticsExportService(
                repository,
                scheduledAnalyticsService
        );

        SocialAccountResponse account =
                mock(SocialAccountResponse.class);

        when(account.getId()).thenReturn(CONNECTED_ACCOUNT_ID);
        when(account.getUserId()).thenReturn(USER_ID);

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));

        connectedSnapshot = snapshot(
                100L,
                USER_ID,
                CONNECTED_ACCOUNT_ID,
                414L,
                LocalDateTime.of(2026, 12, 17, 10, 0)
        );

        // Verified live API data.
        connectedSnapshot.setSource("LIVE_API");

        disconnectedSnapshot = snapshot(
                101L,
                USER_ID,
                DISCONNECTED_ACCOUNT_ID,
                2500L,
                LocalDateTime.of(2026, 12, 17, 9, 0)
        );

        disconnectedSnapshot.setSource("LIVE_API");

        // Same connected account, but source is null.
        // This historical record must never appear in exports.
        unverifiedSnapshot = snapshot(
                102L,
                USER_ID,
                CONNECTED_ACCOUNT_ID,
                9999L,
                LocalDateTime.of(2026, 12, 17, 10, 0)
        );

        lenient().when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
                .thenReturn(List.of(
                        connectedSnapshot,
                        disconnectedSnapshot,
                        unverifiedSnapshot
                ));
    }

    @Test
    void csvExportIncludesOnlyVerifiedConnectedAccountSnapshots() {

        String csv = service.exportUserAnalyticsToCsv(USER_ID);

        assertTrue(csv.contains("Snapshot ID"));
        assertTrue(csv.contains("100"));
        assertTrue(csv.contains("414"));

        assertFalse(csv.contains("101"));
        assertFalse(csv.contains("2500"));

        assertFalse(csv.contains("102"));
        assertFalse(csv.contains("9999"));
    }

    @Test
    void csvDateRangeExportIncludesOnlyVerifiedSnapshotsWithinRange() {

        LocalDateTime start =
                LocalDateTime.of(2026, 12, 17, 10, 0);

        LocalDateTime end =
                LocalDateTime.of(2026, 12, 17, 10, 0);

        String csv = service.exportUserAnalyticsToCsv(
                USER_ID,
                start,
                end
        );

        assertTrue(csv.contains("100"));
        assertTrue(csv.contains("414"));

        assertFalse(csv.contains("101"));
        assertFalse(csv.contains("102"));
        assertFalse(csv.contains("9999"));
    }

    @Test
    void accountCsvExportRejectsDisconnectedAccount() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.exportAccountAnalyticsToCsv(
                        USER_ID,
                        DISCONNECTED_ACCOUNT_ID
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void excelExportContainsOnlyVerifiedConnectedAccountSnapshots()
            throws Exception {

        byte[] excel = service.exportUserAnalyticsToExcel(USER_ID);

        assertNotNull(excel);
        assertTrue(excel.length > 0);

        try (Workbook workbook = WorkbookFactory.create(
                new ByteArrayInputStream(excel))) {

            var sheet = workbook.getSheet("Analytics");

            assertNotNull(sheet);

            // Header row + exactly one verified live snapshot.
            assertEquals(1, sheet.getLastRowNum());

            var dataRow = sheet.getRow(1);

            assertNotNull(dataRow);

            assertEquals(
                    100L,
                    (long) dataRow.getCell(0).getNumericCellValue()
            );

            assertEquals(
                    CONNECTED_ACCOUNT_ID,
                    (long) dataRow.getCell(1).getNumericCellValue()
            );

            assertEquals(
                    414L,
                    (long) dataRow.getCell(3).getNumericCellValue()
            );
        }
    }

    @Test
    void pdfExportGeneratesValidPdfHeader() {

        byte[] pdf = service.exportUserAnalyticsToPdf(USER_ID);

        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        String header = new String(
                pdf,
                0,
                Math.min(pdf.length, 5),
                StandardCharsets.US_ASCII
        );

        assertEquals("%PDF-", header);
    }

    private AnalyticsSnapshot snapshot(
            Long snapshotId,
            Long userId,
            Long accountId,
            Long followers,
            LocalDateTime recordedAt) {

        AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
                userId,
                accountId,
                "INSTAGRAM",
                followers,
                529L,
                41L,
                100L,
                20L,
                null,
                null
        );

        setField(snapshot, "id", snapshotId);
        setField(snapshot, "recordedAt", recordedAt);

        return snapshot;
    }

    private void setField(
            AnalyticsSnapshot snapshot,
            String fieldName,
            Object value) {

        try {
            Field field =
                    AnalyticsSnapshot.class.getDeclaredField(fieldName);

            field.setAccessible(true);
            field.set(snapshot, value);

        } catch (ReflectiveOperationException exception) {

            throw new IllegalStateException(
                    "Unable to prepare analytics export test data",
                    exception
            );
        }
    }
}
