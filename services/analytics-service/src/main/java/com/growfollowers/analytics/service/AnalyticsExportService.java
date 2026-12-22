package com.growfollowers.analytics.service;

import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;

import org.springframework.stereotype.Service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnalyticsExportService {

    private final AnalyticsSnapshotRepository repository;

    public AnalyticsExportService(AnalyticsSnapshotRepository repository) {
        this.repository = repository;
    }

    // Get all records or records within a date range
    private List<AnalyticsSnapshot> getSnapshots(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        return repository
                .findByUserIdAndRecordedAtBetweenOrderByRecordedAtDesc(
                        userId,
                        startDate,
                        endDate
                );
    }

    // CSV export - all records
    public String exportUserAnalyticsToCsv(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        return generateCsv(snapshots);
    }

    // CSV export - date range
    public String exportUserAnalyticsToCsv(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getSnapshots(userId, startDate, endDate);

        return generateCsv(snapshots);
    }

    private String generateCsv(List<AnalyticsSnapshot> snapshots) {

        StringBuilder csv = new StringBuilder();

        csv.append("Snapshot ID,Social Account ID,Platform,")
                .append("Followers,Following,Total Posts,")
                .append("Total Likes,Total Comments,Total Shares,")
                .append("Total Views,Recorded At\n");

        for (AnalyticsSnapshot snapshot : snapshots) {

            csv.append(snapshot.getId()).append(",");
            csv.append(snapshot.getSocialAccountId()).append(",");
            csv.append(snapshot.getPlatform()).append(",");
            csv.append(snapshot.getFollowers()).append(",");
            csv.append(snapshot.getFollowing()).append(",");
            csv.append(snapshot.getTotalPosts()).append(",");
            csv.append(snapshot.getTotalLikes()).append(",");
            csv.append(snapshot.getTotalComments()).append(",");
            csv.append(snapshot.getTotalShares()).append(",");
            csv.append(snapshot.getTotalViews()).append(",");
            csv.append(snapshot.getRecordedAt()).append("\n");
        }

        return csv.toString();
    }

    // Excel export - all records
    public byte[] exportUserAnalyticsToExcel(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        return generateExcel(snapshots);
    }

    // Excel export - date range
    public byte[] exportUserAnalyticsToExcel(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getSnapshots(userId, startDate, endDate);

        return generateExcel(snapshots);
    }

    private byte[] generateExcel(List<AnalyticsSnapshot> snapshots) {

        try (
                Workbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream outputStream =
                        new ByteArrayOutputStream()
        ) {

            Sheet sheet = workbook.createSheet("Analytics");

            String[] headers = {
                    "Snapshot ID",
                    "Social Account ID",
                    "Platform",
                    "Followers",
                    "Following",
                    "Total Posts",
                    "Total Likes",
                    "Total Comments",
                    "Total Shares",
                    "Total Views",
                    "Recorded At"
            };

            CellStyle headerStyle = workbook.createCellStyle();

            org.apache.poi.ss.usermodel.Font headerFont =
                    workbook.createFont();

            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Row headerRow = sheet.createRow(0);

            for (int i = 0; i < headers.length; i++) {

                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNumber = 1;

            for (AnalyticsSnapshot snapshot : snapshots) {

                Row row = sheet.createRow(rowNumber++);

                row.createCell(0).setCellValue(snapshot.getId());
                row.createCell(1).setCellValue(snapshot.getSocialAccountId());
                row.createCell(2).setCellValue(snapshot.getPlatform());
                setNumericCell(row, 3, snapshot.getFollowers());
                setNumericCell(row, 4, snapshot.getFollowing());
                setNumericCell(row, 5, snapshot.getTotalPosts());
                setNumericCell(row, 6, snapshot.getTotalLikes());
                setNumericCell(row, 7, snapshot.getTotalComments());
                setNumericCell(row, 8, snapshot.getTotalShares());
                setNumericCell(row, 9, snapshot.getTotalViews());

                row.createCell(10).setCellValue(
                        snapshot.getRecordedAt().toString()
                );
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Failed to generate Excel analytics report",
                    exception
            );
        }
    }

    // PDF export - all records
    public byte[] exportUserAnalyticsToPdf(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        return generatePdf(snapshots);
    }

    // PDF export - date range
    public byte[] exportUserAnalyticsToPdf(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getSnapshots(userId, startDate, endDate);

        return generatePdf(snapshots);
    }

    private byte[] generatePdf(List<AnalyticsSnapshot> snapshots) {

        try (
                ByteArrayOutputStream outputStream =
                        new ByteArrayOutputStream()
        ) {

            Document document = new Document(
                    com.lowagie.text.PageSize.A4.rotate()
            );

            PdfWriter.getInstance(document, outputStream);

            document.open();

            com.lowagie.text.Font titleFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            18,
                            Color.BLUE
                    );

            Paragraph title = new Paragraph(
                    "GrowFollowers Analytics Report",
                    titleFont
            );

            title.setAlignment(Paragraph.ALIGN_CENTER);

            document.add(title);
            document.add(new Paragraph(" "));

            document.add(new Paragraph(
                    "Total Analytics Records: " + snapshots.size()
            ));

            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(
                    new float[]{1.2f, 1.5f, 1.2f, 1.2f, 1.2f, 3.5f}
            );

            table.setWidthPercentage(100);

            String[] headers = {
                    "Account ID",
                    "Platform",
                    "Followers",
                    "Likes",
                    "Views",
                    "Recorded At"
            };

            com.lowagie.text.Font headerFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            9,
                            Color.WHITE
                    );

            for (String header : headers) {

                PdfPCell cell = new PdfPCell(
                        new Phrase(header, headerFont)
                );

                cell.setBackgroundColor(Color.DARK_GRAY);

                table.addCell(cell);
            }

            for (AnalyticsSnapshot snapshot : snapshots) {

                table.addCell(String.valueOf(
                        snapshot.getSocialAccountId()
                ));

                table.addCell(String.valueOf(
                        snapshot.getPlatform()
                ));

                table.addCell(String.valueOf(
                        snapshot.getFollowers()
                ));

                table.addCell(String.valueOf(
                        snapshot.getTotalLikes()
                ));

                table.addCell(String.valueOf(
                        snapshot.getTotalViews()
                ));

                table.addCell(String.valueOf(
                        snapshot.getRecordedAt()
                ));
            }

            document.add(table);
            document.close();

            return outputStream.toByteArray();

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Failed to generate PDF analytics report",
                    exception
            );
        }
    }


    // Get all snapshots for one account owned by the logged-in user
    private List<AnalyticsSnapshot> getAccountSnapshots(
            Long userId,
            Long socialAccountId
    ) {

        return repository
                .findByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                        userId,
                        socialAccountId
                );
    }

    // Get account snapshots within a date range
    private List<AnalyticsSnapshot> getAccountSnapshots(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        return repository
                .findByUserIdAndSocialAccountIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate
                );
    }

    // CSV export - specific account
    public String exportAccountAnalyticsToCsv(
            Long userId,
            Long socialAccountId
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(userId, socialAccountId);

        return generateCsv(snapshots);
    }

    // CSV export - specific account and date range
    public String exportAccountAnalyticsToCsv(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate
                );

        return generateCsv(snapshots);
    }

    // Excel export - specific account
    public byte[] exportAccountAnalyticsToExcel(
            Long userId,
            Long socialAccountId
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(userId, socialAccountId);

        return generateExcel(snapshots);
    }

    // Excel export - specific account and date range
    public byte[] exportAccountAnalyticsToExcel(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate
                );

        return generateExcel(snapshots);
    }

    // PDF export - specific account
    public byte[] exportAccountAnalyticsToPdf(
            Long userId,
            Long socialAccountId
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(userId, socialAccountId);

        return generatePdf(snapshots);
    }

    // PDF export - specific account and date range
    public byte[] exportAccountAnalyticsToPdf(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        List<AnalyticsSnapshot> snapshots =
                getAccountSnapshots(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate
                );

        return generatePdf(snapshots);
    }

    private void setNumericCell(Row row, int column, Long value) {
        Cell cell = row.createCell(column);

        if (value != null) {
            cell.setCellValue(value.doubleValue());
        }
    }

}
