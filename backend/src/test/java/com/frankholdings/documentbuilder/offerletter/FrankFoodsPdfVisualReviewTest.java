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

class FrankFoodsPdfVisualReviewTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "FRANK_FOODS_SOURCE_PDF", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "FRANK_FOODS_CLEAN_MASTER_PDF", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "FRANK_FOODS_GENERATED_PDF", matches = ".+")
    void comparesOriginalCleanMasterAndGeneratedSevenPagePdfs() throws Exception {
        Path sourcePath = Path.of(System.getenv("FRANK_FOODS_SOURCE_PDF"));
        Path masterPath = Path.of(System.getenv("FRANK_FOODS_CLEAN_MASTER_PDF"));
        Path generatedPath = Path.of(System.getenv("FRANK_FOODS_GENERATED_PDF"));
        Path output = Path.of("target", "frank-foods-visual-review");
        Files.createDirectories(output);

        try (var source = Loader.loadPDF(sourcePath.toFile());
                var master = Loader.loadPDF(masterPath.toFile());
                var generated = Loader.loadPDF(generatedPath.toFile())) {
            assertEquals(7, source.getNumberOfPages(), "Supplied source should render to seven pages.");
            assertEquals(7, master.getNumberOfPages(), "Clean prepared master should remain seven pages.");
            assertEquals(7, generated.getNumberOfPages(), "Generated sample should remain seven pages.");
            var sourceRenderer = new PDFRenderer(source);
            var masterRenderer = new PDFRenderer(master);
            var generatedRenderer = new PDFRenderer(generated);
            long sourceYellow = 0;
            long cleanMasterYellow = 0;
            long generatedYellow = 0;
            for (int page = 0; page < 7; page++) {
                BufferedImage original = sourceRenderer.renderImageWithDPI(page, 80);
                BufferedImage clean = masterRenderer.renderImageWithDPI(page, 80);
                BufferedImage result = generatedRenderer.renderImageWithDPI(page, 80);
                assertEquals(original.getWidth(), clean.getWidth(), "Clean master width changed on page " + (page + 1));
                assertEquals(original.getHeight(), clean.getHeight(), "Clean master height changed on page " + (page + 1));
                assertEquals(clean.getWidth(), result.getWidth(), "Generated width changed on page " + (page + 1));
                assertEquals(clean.getHeight(), result.getHeight(), "Generated height changed on page " + (page + 1));
                sourceYellow += yellowPixelCount(original);
                cleanMasterYellow += yellowPixelCount(clean);
                generatedYellow += yellowPixelCount(result);

                BufferedImage comparison = new BufferedImage(original.getWidth() * 3, original.getHeight() + 30, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = comparison.createGraphics();
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, comparison.getWidth(), comparison.getHeight());
                graphics.setColor(Color.DARK_GRAY);
                graphics.drawString("SOURCE", 10, 20);
                graphics.drawString("CLEAN MASTER", original.getWidth() + 10, 20);
                graphics.drawString("GENERATED", original.getWidth() * 2 + 10, 20);
                graphics.drawImage(original, 0, 30, null);
                graphics.drawImage(clean, original.getWidth(), 30, null);
                graphics.drawImage(result, original.getWidth() * 2, 30, null);
                graphics.dispose();
                assertTrue(ImageIO.write(comparison, "png", output.resolve("page-" + (page + 1) + "-comparison.png").toFile()));
            }
            assertTrue(sourceYellow > 0, "Original source should visibly contain placeholder highlights.");
            assertEquals(0, cleanMasterYellow, "Clean master PDF must not show yellow placeholder highlighting.");
            assertEquals(0, generatedYellow, "Generated PDF must not show yellow placeholder highlighting.");
        }
    }

    private static long yellowPixelCount(BufferedImage image) {
        long count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int red = rgb >>> 16 & 0xff;
                int green = rgb >>> 8 & 0xff;
                int blue = rgb & 0xff;
                if (red > 230 && green > 230 && blue < 80) count++;
            }
        }
        return count;
    }
}
