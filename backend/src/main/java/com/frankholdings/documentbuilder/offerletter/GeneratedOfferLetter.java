package com.frankholdings.documentbuilder.offerletter;

import java.nio.file.Path;
import java.util.UUID;

public record GeneratedOfferLetter(UUID id, String offerReference, Path docxPath, Path pdfPath) {
}
