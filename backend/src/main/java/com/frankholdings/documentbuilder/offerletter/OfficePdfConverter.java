package com.frankholdings.documentbuilder.offerletter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Uses Microsoft Word on Windows to retain the source document's Word layout. */
@Component
public class OfficePdfConverter implements PdfConverter {
    private static final Duration TIMEOUT = Duration.ofMinutes(2);

    @Override
    public void convert(Path docx, Path pdf) throws IOException {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")) {
            throw new IOException("PDF conversion requires Microsoft Word installed on Windows for this template.");
        }

        Path script = Files.createTempFile("flgt-docx-to-pdf-", ".ps1");
        Path log = Files.createTempFile("flgt-docx-to-pdf-", ".log");
        try {
            try (var input = new ClassPathResource("document-processing/convert-docx-to-pdf.ps1").getInputStream()) {
                Files.copy(input, script, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            Process process = new ProcessBuilder("powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", script.toString(),
                    "-InputPath", docx.toAbsolutePath().toString(), "-OutputPath", pdf.toAbsolutePath().toString())
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            boolean exited;
            try {
                exited = process.waitFor(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
                throw new IOException("PDF conversion was interrupted.", exception);
            }
            if (!exited) {
                process.destroyForcibly();
                throw new IOException("Microsoft Word PDF conversion timed out.");
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(pdf) || Files.size(pdf) == 0) {
                String details = Files.readString(log, StandardCharsets.UTF_8);
                throw new IOException("Microsoft Word could not convert the generated DOCX to PDF. " + details.strip());
            }
        } finally {
            Files.deleteIfExists(script);
            Files.deleteIfExists(log);
        }
    }
}
