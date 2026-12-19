package com.frankholdings.documentbuilder.offerletter;

import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/offer-letters")
public class OfferLetterController {
    private final OfferLetterGenerationService generationService;

    public OfferLetterController(OfferLetterGenerationService generationService) {
        this.generationService = generationService;
    }

    @PostMapping
    public ResponseEntity<GeneratedOfferLetterResponse> generate(@Valid @RequestBody OfferLetterRequest request) throws IOException {
        GeneratedOfferLetter generated = generationService.generate(request);
        return ResponseEntity.ok(new GeneratedOfferLetterResponse(
                generated.id(),
                generated.offerReference(),
                "/api/offer-letters/" + generated.id() + "/docx",
                "/api/offer-letters/" + generated.id() + "/pdf"));
    }

    @GetMapping("/{id}/{format:docx|pdf}")
    public ResponseEntity<Resource> download(@PathVariable UUID id, @PathVariable String format) {
        Path path = generationService.find(id, format);
        MediaType mediaType = format.equals("pdf") ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        String filename = "offer-letter-" + id + "." + format;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(new FileSystemResource(path));
    }

    public record GeneratedOfferLetterResponse(UUID id, String offerReference, String docxDownloadUrl, String pdfDownloadUrl) {
    }
}
