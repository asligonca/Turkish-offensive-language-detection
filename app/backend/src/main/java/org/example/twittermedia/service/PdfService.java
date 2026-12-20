package org.example.twittermedia.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.example.twittermedia.dto.AdminUserDTO;
import org.example.twittermedia.entity.Post;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import org.example.twittermedia.enums.ModerationStatus;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public byte[] generateUsersPdf(List<AdminUserDTO> users) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);

            // Başlık
            Paragraph title = new Paragraph("Users Report")
                    .setFontSize(20)
                    .setBold()
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20);
            document.add(title);

            // Tablo oluştur
            float[] columnWidths = {1, 2, 3, 2, 2, 2, 2};
            Table table = new Table(UnitValue.createPercentArray(columnWidths));
            table.setWidth(UnitValue.createPercentValue(100));

            // Başlık satırı
            addTableHeader(table, new String[]{
                    "ID", "Username", "Email", "Display Name", "Tweets", "Followers", "Following"
            });

            // Veri satırları
            for (AdminUserDTO user : users) {
                table.addCell(new Cell().add(new Paragraph(String.valueOf(user.getId()))));
                table.addCell(new Cell().add(new Paragraph(user.getUsername())));
                table.addCell(new Cell().add(new Paragraph(user.getEmail())));
                table.addCell(new Cell().add(new Paragraph(user.getDisplayName() != null ? user.getDisplayName() : "-")));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(user.getTweetsCount()))));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(user.getFollowersCount()))));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(user.getFollowingCount()))));
            }

            document.add(table);

            // Footer
            Paragraph footer = new Paragraph("Total Users: " + users.size())
                    .setFontSize(10)
                    .setMarginTop(20)
                    .setTextAlignment(TextAlignment.RIGHT);
            document.add(footer);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF: " + e.getMessage(), e);
        }
    }

    public byte[] generatePostsPdf(List<Post> posts) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);

            // Başlık
            Paragraph title = new Paragraph("Posts Report")
                    .setFontSize(20)
                    .setBold()
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20);
            document.add(title);

            // Tablo oluştur
            float[] columnWidths = {1, 5, 3, 2, 2, 2, 3};
            Table table = new Table(UnitValue.createPercentArray(columnWidths));
            table.setWidth(UnitValue.createPercentValue(100));

            // Başlık satırı
            addTableHeader(table, new String[]{
                    "ID", "Content", "Label", "Likes", "Retweets", "Replies", "Created At"
            });

            // Veri satırları
            for (Post post : posts) {
                table.addCell(new Cell().add(new Paragraph(String.valueOf(post.getId()))));

                String content = post.getContent();
                if (content.length() > 50) {
                    content = content.substring(0, 47) + "...";
                }
                table.addCell(new Cell().add(new Paragraph(content)));
                String label = post.getModerationLabel() == null ? "-" : post.getModerationLabel();
                if (post.getModerationStatus() != null && post.getModerationStatus() != ModerationStatus.APPROVED) {
                    label += " (" + post.getModerationStatus().name() + ")";
                }
                table.addCell(new Cell().add(new Paragraph(label)));

                table.addCell(new Cell().add(new Paragraph(String.valueOf(post.getLikeCount()))));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(post.getRetweetCount()))));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(post.getReplyCount()))));
                table.addCell(new Cell().add(new Paragraph(post.getCreatedAt().format(DATE_FORMATTER))));
            }

            document.add(table);

            // Moderasyon özeti: sınıf dağılımı
            Map<String, Long> byLabel = new LinkedHashMap<>();
            for (Post post : posts) {
                byLabel.merge(post.getModerationLabel() == null ? "unclassified" : post.getModerationLabel(), 1L, Long::sum);
            }
            StringBuilder summary = new StringBuilder("Moderation labels: ");
            byLabel.forEach((k, v) -> summary.append(k).append(" = ").append(v)
                    .append(String.format(" (%.1f%%)  ", posts.isEmpty() ? 0.0 : 100.0 * v / posts.size())));
            document.add(new Paragraph(summary.toString()).setFontSize(10).setMarginTop(12));

            // Footer
            Paragraph footer = new Paragraph("Total Posts: " + posts.size())
                    .setFontSize(10)
                    .setMarginTop(20)
                    .setTextAlignment(TextAlignment.RIGHT);
            document.add(footer);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF: " + e.getMessage(), e);
        }
    }

    private void addTableHeader(Table table, String[] headers) {
        for (String header : headers) {
            Cell cell = new Cell()
                    .add(new Paragraph(header).setBold())
                    .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                    .setTextAlignment(TextAlignment.CENTER);
            table.addHeaderCell(cell);
        }
    }
}
