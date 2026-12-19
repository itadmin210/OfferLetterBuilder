package com.frankholdings.documentbuilder.offerletter;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Opt-in manual visual comparison. Provide both source and generated Word-rendered PDFs. */
class DocxPdfVisualReviewTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "FLGT_SOURCE_PDF", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "FLGT_GENERATED_PDF", matches = ".+")
    void rendersSourceAndGeneratedPagesSideBySide() throws Exception {
        Path sourcePdf = Path.of(System.getenv("FLGT_SOURCE_PDF"));
        Path generatedPdf = Path.of(System.getenv("FLGT_GENERATED_PDF"));
        Path outputDirectory = Path.of("target", "flgt-visual-review");
        Files.createDirectories(outputDirectory);

        try (var source = Loader.loadPDF(sourcePdf.toFile()); var generated = Loader.loadPDF(generatedPdf.toFile())) {
            assertEquals(5, source.getNumberOfPages(), "The supplied master should render to five pages.");
            assertEquals(source.getNumberOfPages(), generated.getNumberOfPages(),
                    "Generated PDF page count differs from the supplied template.");
            var sourceRenderer = new PDFRenderer(source);
            var generatedRenderer = new PDFRenderer(generated);
            long sourceYellowPixels = 0;
            long generatedYellowPixels = 0;
            for (int page = 0; page < source.getNumberOfPages(); page++) {
                BufferedImage left = sourceRenderer.renderImageWithDPI(page, 110);
                BufferedImage right = generatedRenderer.renderImageWithDPI(page, 110);
                sourceYellowPixels += yellowPixelCount(left);
                generatedYellowPixels += yellowPixelCount(right);
                assertEquals(left.getWidth(), right.getWidth(), "Page width changed on page " + (page + 1));
                assertEquals(left.getHeight(), right.getHeight(), "Page height changed on page " + (page + 1));
                BufferedImage comparison = new BufferedImage(left.getWidth() * 2, left.getHeight() + 30, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = comparison.createGraphics();
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, comparison.getWidth(), comparison.getHeight());
                graphics.setColor(Color.DARK_GRAY);
                graphics.drawString("MASTER — page " + (page + 1), 10, 20);
                graphics.drawString("GENERATED — page " + (page + 1), left.getWidth() + 10, 20);
                graphics.drawImage(left, 0, 30, null);
                graphics.drawImage(right, left.getWidth(), 30, null);
                graphics.dispose();
                assertTrue(ImageIO.write(comparison, "png", outputDirectory.resolve("page-" + (page + 1) + "-comparison.png").toFile()));
            }
            assertTrue(sourceYellowPixels > 0, "Source PDF should show the field-marking highlight.");
            assertEquals(0, generatedYellowPixels, "Generated PDF should not retain placeholder yellow highlighting.");
        }
    }

    private static long yellowPixelCount(BufferedImage image) {
        long count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int red = (rgb >>> 16) & 0xff;
                int green = (rgb >>> 8) & 0xff;
                int blue = rgb & 0xff;
                if (red > 230 && green > 230 && blue < 80) count++;
            }
        }
        return count;
    }
}
