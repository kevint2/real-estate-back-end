package com.realestate.Services;

import com.realestate.DataObjects.Report.AgentReportDTO;
import com.realestate.DataObjects.Report.FinancialReportDTO;
import com.realestate.DataObjects.Report.MonthlyRevenueDTO;
import com.realestate.Models.Deal;
import com.realestate.Models.User;
import com.realestate.Repositories.DealRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.io.font.constants.StandardFonts;



@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final DealRepository dealRepository;

    public FinancialReportDTO generate(Long agencyId, LocalDate from,
                                       LocalDate to, Long agentId, String propertyType) {
        LocalDate effectiveFrom = from != null ? from
                : LocalDate.now().withDayOfMonth(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();

        List<Deal> deals = agentId != null
                ? dealRepository.findByAgencyAndAgentAndDateRange(agencyId, agentId, effectiveFrom, effectiveTo)
                : dealRepository.findByAgencyAndDateRange(agencyId, effectiveFrom, effectiveTo);

        Object[] cancelledSummary = (agentId != null
                ? dealRepository.summarizeCancelledByAgencyAndAgentAndDateRange(agencyId, agentId, effectiveFrom, effectiveTo)
                : dealRepository.summarizeCancelledByAgencyAndDateRange(agencyId, effectiveFrom, effectiveTo)).get(0);

        long cancelledDeals = ((Number) cancelledSummary[0]).longValue();
        BigDecimal cancelledValue = cancelledSummary[1] != null ? (BigDecimal) cancelledSummary[1] : BigDecimal.ZERO;

        Object[] saleSummary = (agentId != null
                ? dealRepository.summarizeSalesByAgencyAndAgentAndDateRange(agencyId, agentId, effectiveFrom, effectiveTo)
                : dealRepository.summarizeSalesByAgencyAndDateRange(agencyId, effectiveFrom, effectiveTo)).get(0);

        Object[] rentSummary = (agentId != null
                ? dealRepository.summarizeRentsByAgencyAndAgentAndDateRange(agencyId, agentId, effectiveFrom, effectiveTo)
                : dealRepository.summarizeRentsByAgencyAndDateRange(agencyId, effectiveFrom, effectiveTo)).get(0);

        long saleDeals = ((Number) saleSummary[0]).longValue();
        BigDecimal saleValue = saleSummary[1] != null ? (BigDecimal) saleSummary[1] : BigDecimal.ZERO;

        long rentDeals = ((Number) rentSummary[0]).longValue();
        BigDecimal rentValue = rentSummary[1] != null ? (BigDecimal) rentSummary[1] : BigDecimal.ZERO;

        BigDecimal totalPaidValue = saleValue.add(rentValue).add(cancelledValue);
        BigDecimal totalValue = deals.stream()
                .map(d -> d.getProperty().getPrice() != null ? d.getProperty().getPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalDeals = deals.size();
        BigDecimal avgValue = totalDeals == 0 ? BigDecimal.ZERO
                : totalValue.divide(BigDecimal.valueOf(totalDeals), 2, RoundingMode.HALF_UP);


        List<AgentReportDTO> agentReports = deals.stream()
                .filter(d -> d.getClient() != null && d.getClient().getAgent() != null)
                .map(d -> {
                    User agent = d.getClient().getAgent();
                    BigDecimal paidAmount =
                            d.getPaidAmount() != null ? d.getPaidAmount() : BigDecimal.ZERO;

                    return AgentReportDTO.builder()
                            .agentId(agent.getId())
                            .agentName(agent.getFirstName() + " " + agent.getLastName())
                            .clientName(
                                    d.getClient().getFirstName() + " "
                                            + d.getClient().getLastName()
                            )
                            .dealCount(1)
                            .totalValue(paidAmount)
                            .build();
                })
                .sorted(Comparator.<AgentReportDTO, BigDecimal>comparing(AgentReportDTO::getTotalValue).reversed())
                .toList();


        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        Map<String, List<Deal>> byMonth = deals.stream()
                .collect(Collectors.groupingBy(
                        d -> d.getCreatedAt().format(fmt),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<MonthlyRevenueDTO> monthlyRevenue = byMonth.entrySet().stream()
                .map(e -> {
                    BigDecimal monthTotal = e.getValue().stream()
                            .map(d -> d.getPaidAmount() != null ? d.getPaidAmount() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new MonthlyRevenueDTO(e.getKey(), e.getValue().size(), monthTotal);
                })
                .toList();

        return FinancialReportDTO.builder()
                .totalDeals(totalDeals)
                .totalValue(totalValue)
                .totalPaidValue(totalPaidValue)
                .averageDealValue(avgValue)
                .cancelledDeals(cancelledDeals)
                .cancelledValue(cancelledValue)
                .saleDeals(saleDeals)
                .rentDeals(rentDeals)
                .saleValue(saleValue)
                .rentValue(rentValue)
                .byAgent(agentReports)
                .byMonth(monthlyRevenue)
                .build();
    }

    public byte[] exportCsv(FinancialReportDTO report, String propertyType) {
        StringBuilder sb = new StringBuilder();

        if ("rent".equalsIgnoreCase(propertyType)){
            sb.append("FINANCIAL REPORT SUMMARY\n");
            sb.append("Total Deals,Total Value,Avg Deal Value,Rent Deals,Rent Value\n");
            sb.append(String.format("%d,%s,%s,%d,%s\n",
                    report.getTotalDeals(),
                    report.getTotalValue(),
                    report.getAverageDealValue(),
                    report.getRentDeals(),
                    report.getRentValue()
            ));
        } else if ("sale".equalsIgnoreCase(propertyType)) {
            sb.append("FINANCIAL REPORT SUMMARY\n");
            sb.append("Total Deals,Total Value,Avg Deal Value,Sale Deals,Sale Value\n");
            sb.append(String.format("%d,%s,%s,%d,%s\n",
                    report.getTotalDeals(),
                    report.getTotalValue(),
                    report.getAverageDealValue(),
                    report.getSaleDeals(),
                    report.getSaleValue()
            ));

        } else {

        sb.append("FINANCIAL REPORT SUMMARY\n");
        sb.append("Total Deals,Total Value,Avg Deal Value,Sale Deals,Sale Value,Rent Deals,Rent Value\n");
        sb.append(String.format("%d,%s,%s,%d,%s,%d,%s\n",
                report.getTotalDeals(),
                report.getTotalValue(),
                report.getAverageDealValue(),
                report.getSaleDeals(),
                report.getSaleValue(),
                report.getRentDeals(),
                report.getRentValue()
        ));

        }

        sb.append("\nREVENUE BY MONTH\n");
        sb.append("Month,Deals,Total Value\n");
        for (MonthlyRevenueDTO m : report.getByMonth()) {
            sb.append(String.format("%s,%d,%s\n",
                    m.getMonth(), m.getDealCount(), m.getTotalValue()));
        }


        sb.append("\nPERFORMANCE BY AGENT\n");
        sb.append("Agent,Client,Deals,Total Value\n");
        for (AgentReportDTO a : report.getByAgent()) {
            sb.append(String.format("%s,%s,%d,%s\n",
                    a.getAgentName(),a.getClientName(), a.getDealCount(), a.getTotalValue()));
        }

        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public byte[] exportPdf(FinancialReportDTO report, String propertyType) {
        try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {

            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(54, 36, 36, 36);


            PdfFont helvetica = PdfFontFactory.createFont(
                    StandardFonts.HELVETICA,
                    PdfFontFactory.EmbeddingStrategy.PREFER_NOT_EMBEDDED);

            PdfFont helveticaBold = PdfFontFactory.createFont(
                    StandardFonts.HELVETICA_BOLD,
                    PdfFontFactory.EmbeddingStrategy.PREFER_NOT_EMBEDDED);


            DeviceRgb headerBg = new DeviceRgb(184, 94, 86);
            DeviceRgb altRow    = new DeviceRgb(245, 248, 252);

            doc.add(new Paragraph("Financial Report")
                    .setFont(helveticaBold).setFontSize(16)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(4));

            doc.add(new Paragraph("Generated: " + java.time.LocalDate.now())
                    .setFont(helvetica).setFontSize(10)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(16));


            doc.add(new Paragraph("Summary")
                    .setFont(helveticaBold).setFontSize(11).setMarginBottom(6));

            Table summary = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                    .useAllAvailableWidth()
                    .setMarginBottom(18);

            addSummaryRow(summary, "Total Deals",
                    String.valueOf(report.getTotalDeals()), helvetica, helveticaBold, altRow, false);
            addSummaryRow(summary, "Total Value",
                    report.getTotalValue().toPlainString(), helvetica, helveticaBold, altRow, true);
            addSummaryRow(summary, "Avg Deal Value",
                    report.getAverageDealValue().toPlainString(), helvetica, helveticaBold, altRow, false);
            if ("rent".equalsIgnoreCase(propertyType)) {
                addSummaryRow(summary, "Rent Deals",
                        report.getRentDeals() + " â€” " + report.getRentValue().toPlainString(),
                        helvetica, helveticaBold, altRow, true);
            } else if ("sale".equalsIgnoreCase(propertyType)) {
                addSummaryRow(summary, "Sale Deals",
                        report.getSaleDeals() + " â€” " + report.getSaleValue().toPlainString(),
                        helvetica, helveticaBold, altRow, true);
            } else {
                addSummaryRow(summary, "Sale Deals",
                        report.getSaleDeals() + " â€” " + report.getSaleValue().toPlainString(),
                        helvetica, helveticaBold, altRow, true);
                addSummaryRow(summary, "Rent Deals",
                        report.getRentDeals() + " â€” " + report.getRentValue().toPlainString(),
                        helvetica, helveticaBold, altRow, false);
            }

            doc.add(summary);


            doc.add(new Paragraph("Revenue by Month")
                    .setFont(helveticaBold).setFontSize(11).setMarginBottom(6));

            Table monthly = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                    .useAllAvailableWidth()
                    .setMarginBottom(18);

            addTableHeader(monthly, headerBg, helveticaBold, "Month", "Deals", "Total Value");

            boolean alt = false;
            for (MonthlyRevenueDTO m : report.getByMonth()) {
                DeviceRgb bg = alt ? altRow : null;
                addRow(monthly, helvetica, bg,
                        m.getMonth(),
                        String.valueOf(m.getDealCount()),
                        m.getTotalValue().toPlainString());
                alt = !alt;
            }
            doc.add(monthly);


            doc.add(new Paragraph("Performance by Agent")
                    .setFont(helveticaBold).setFontSize(11).setMarginBottom(6));

            Table agents = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1, 1}))
                    .useAllAvailableWidth()
                    .setMarginBottom(18);

            addTableHeader(agents, headerBg, helveticaBold, "Agent", "Client", "Deals", "Total Value");

            alt = false;
            for (AgentReportDTO a : report.getByAgent()) {
                DeviceRgb bg = alt ? altRow : null;
                addRow(agents, helvetica, bg,
                        a.getAgentName(),
                        a.getClientName(),
                        String.valueOf(a.getDealCount()),
                        a.getTotalValue().toPlainString());
                alt = !alt;
            }
            doc.add(agents);

            doc.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("PDF generation failed", e);
        }
    }



    private void addTableHeader(Table table,
                                DeviceRgb bg,
                                com.itextpdf.kernel.font.PdfFont font,
                                String... headers) {
        for (String h : headers) {
            table.addHeaderCell(new Cell()
                    .add(new Paragraph(h).setFont(font).setFontSize(10)
                            .setFontColor(ColorConstants.WHITE))
                    .setBackgroundColor(bg)
                    .setPadding(7));
        }
    }

    private void addRow(Table table,
                        com.itextpdf.kernel.font.PdfFont font,
                        DeviceRgb bg,
                        String... values) {
        for (String v : values) {
            Cell cell = new Cell()
                    .add(new Paragraph(v).setFont(font).setFontSize(10))
                    .setPadding(6);
            if (bg != null) cell.setBackgroundColor(bg);
            table.addCell(cell);
        }
    }

    private void addSummaryRow(Table table,
                               String label, String value,
                               com.itextpdf.kernel.font.PdfFont font,
                               com.itextpdf.kernel.font.PdfFont boldFont,
                               DeviceRgb altBg, boolean alt) {
        DeviceRgb bg = alt ? altBg : null;

        Cell labelCell = new Cell()
                .add(new Paragraph(label).setFont(boldFont).setFontSize(10))
                .setPadding(6);
        if (bg != null) labelCell.setBackgroundColor(bg);
        table.addCell(labelCell);

        Cell valCell = new Cell()
                .add(new Paragraph(value).setFont(font).setFontSize(10))
                .setPadding(6);
        if (bg != null) valCell.setBackgroundColor(bg);
        table.addCell(valCell);
    }

}