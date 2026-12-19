package com.frankholdings.documentbuilder.offerletter;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocxTemplateProcessorTest {
    private static final String WORD_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    private final DocxTemplateProcessor processor = new DocxTemplateProcessor();

    @Test
    void replacesOnlyMappedFieldsAndKeepsTheOtherPackagePartsIntact() throws Exception {
        byte[] original = new ClassPathResource("templates/flgt-offer-letter-master.docx").getContentAsByteArray();
        String originalHash = sha256(original);

        byte[] generated = processor.generate(sampleRequest(), "FLGT/OL/2026/0001");
        Map<String, byte[]> sourceParts = unzip(original);
        Map<String, byte[]> generatedParts = unzip(generated);

        assertEquals(sourceParts.keySet(), generatedParts.keySet());
        for (String name : sourceParts.keySet()) {
            if (!name.equals("word/document.xml")) {
                assertTrue(java.util.Arrays.equals(sourceParts.get(name), generatedParts.get(name)),
                        () -> "Unexpected modification to DOCX package part " + name);
            }
        }
        assertEquals(originalHash, sha256(new ClassPathResource("templates/flgt-offer-letter-master.docx").getContentAsByteArray()));

        String documentXml = new String(generatedParts.get("word/document.xml"), StandardCharsets.UTF_8);
        String originalDocumentXml = new String(sourceParts.get("word/document.xml"), StandardCharsets.UTF_8);
        String text = allWordText(documentXml);
        assertTrue(count(originalDocumentXml, "highlight", "yellow") > 0, "Master fixture should contain yellow placeholders.");
        assertEquals(0, count(documentXml, "highlight", "yellow"), "Generated document must not contain yellow placeholder highlighting.");
        for (String format : new String[] {"color", "i", "shd", "jc", "tblBorders", "tcBorders"}) {
            assertEquals(count(originalDocumentXml, format, null), count(documentXml, format, null),
                    "Formatting element changed: " + format);
        }
        assertTrue(text.contains("Ref: FLGT/OL/2026/0001"));
        assertTrue(text.contains("Date: 17 December 2026"));
        assertTrue(text.contains("To, Ms Alex Sample"));
        assertTrue(text.contains("Nationality: Sample | Passport No.: TEST123456"));
        assertTrue(text.contains("Mobile: +971 50 123 4567 |   Email: template-test@example.test"));
        assertTrue(text.contains("Offer of Employment – Logistics Coordinator"));
        assertTrue(text.contains("Dear Ms Alex Sample,"));
        assertEquals("Logistics Coordinator", tableValue(documentXml, "Designation"));
        assertEquals("", tableValue(documentXml, "Date of Joining"));
        assertEquals("Logistics Coordinator", tableValue(documentXml, "Job Title"));
        assertEquals("", tableValue(documentXml, "Department"));
        assertEquals("", tableValue(documentXml, "Reporting To"));
        assertEquals("", tableValue(documentXml, "Reports To"));
        assertEquals("", tableValue(documentXml, "Experience Level"));
        assertTrue(text.contains("AED 6,000.00 (UAE Dirhams Six Thousand UAE Dirhams Only)"));
        assertTrue(text.contains("Basic Salary"));
        assertTrue(text.contains("2,400.00"));
        assertTrue(text.contains("3,600.00"));
        assertTrue(text.contains("Total Monthly Salary"));
        assertTrue(text.contains("6,000.00"));
        assertTrue(text.contains("giving 30 day\u2019s written notice"), text);
        assertFalse(text.contains("Name of the Employee"));
        assertTrue(text.contains("Logistics Coordinator"));
        assertFalse(text.contains("Employee name"));
        assertFalse(text.contains("depending on the Experience level"));
        assertTrue(text.contains("This offer is subject to approval of your UAE work permit"));
        assertTrue(text.contains("ANNEXURE"));
        assertTrue(text.contains("JOB"));
        assertTrue(text.contains("Manage daily logistics operations"));
        assertTrue(text.contains("Coordinate inbound deliveries"));
        assertTrue(text.contains("Meet agreed delivery targets"));
        assertTrue(text.contains("Valid UAE driving licence"));

        var xml = parseXml(documentXml);
        assertEquals(4, xml.getElementsByTagNameNS(WORD_NS, "tbl").getLength());
        assertEquals(175, xml.getElementsByTagNameNS(WORD_NS, "p").getLength());
        assertTrue(sourceParts.keySet().stream().anyMatch(name -> name.startsWith("word/media/")));
    }

    @Test
    void acceptsOptionalEmployeeAcceptanceDateWithoutChangingTheMaster() throws Exception {
        OfferLetterRequest request = new OfferLetterRequest(
                OfferLetterCompany.FLGT, LocalDate.of(2026, 12, 17), "Alex Sample", "Ms", "Sample",
                "TEST123456", "+971 50 123 4567", "template-test@example.test", "Logistics Coordinator",
                new BigDecimal("6000.00"), new BigDecimal("2400.00"), new BigDecimal("3600.00"),
                "Six Thousand UAE Dirhams Only", "30", "Alex Sample", LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 29), "Logistics Coordinator", "Operations", "Operations Manager", "Experienced",
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

        String text = allWordText(new String(unzip(processor.generate(request, "FLGT/OL/2026/0002")).get("word/document.xml"), StandardCharsets.UTF_8));
        assertTrue(text.contains("Date: 18 December 2026"));
    }

    private static OfferLetterRequest sampleRequest() {
        return new OfferLetterRequest(
                OfferLetterCompany.FLGT, LocalDate.of(2026, 12, 17), "Alex Sample", "Ms", "Sample",
                "TEST123456", "+971 50 123 4567", "template-test@example.test", "Logistics Coordinator",
                new BigDecimal("6000.00"), new BigDecimal("2400.00"), new BigDecimal("3600.00"),
                "Six Thousand UAE Dirhams Only", "30", null, null, null, null, null, null, null,
                "Manage daily logistics operations", "Coordinate inbound deliveries\\nMaintain dispatch records",
                "Meet agreed delivery targets", "Valid UAE driving licence",
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Test
    void fillsFrankFoodsFieldsFromItsCleanMaster() throws Exception {
        byte[] original = new ClassPathResource("templates/frank-foods-factory-master.docx").getContentAsByteArray();
        String originalHash = sha256(original);
        OfferLetterRequest request = new OfferLetterRequest(
                OfferLetterCompany.FRANK_FOODS, LocalDate.of(2026, 12, 17), "Taylor Sample", "Ms", "Sample",
                "P1234567", "+971 50 123 4567", "taylor@example.test", "Production Supervisor",
                new BigDecimal("10000.00"), new BigDecimal("4000.00"), null, "Ten Thousand Only", null,
                "Taylor Sample", null, LocalDate.of(2027, 1, 4), "Production Supervisor", "Factory", "Factory Manager", null,
                null, "Maintain clean production records\\nCoordinate daily production", null, null,
                "USD", "US Dollars", new BigDecimal("3000.00"), new BigDecimal("3000.00"),
                new BigDecimal("5000.00"), new BigDecimal("3500.00"), new BigDecimal("3500.00"),
                new BigDecimal("12000.00"), "Finance Director", "2", "2", "60",
                LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 18), "Taylor Acknowledged",
                "Manage factory production operations\\nCoordinate warehouse activities");

        Map<String, byte[]> masterParts = unzip(original);
        Map<String, byte[]> generatedParts = unzip(processor.generate(request, "TFLF/HR/OL/2026/0001"));
        assertEquals(masterParts.keySet(), generatedParts.keySet());
        for (String name : masterParts.keySet()) {
            if (!name.equals("word/document.xml")) {
                assertTrue(java.util.Arrays.equals(masterParts.get(name), generatedParts.get(name)),
                        () -> "Unexpected Frank Foods package part modification: " + name);
            }
        }
        assertEquals(originalHash, sha256(new ClassPathResource("templates/frank-foods-factory-master.docx").getContentAsByteArray()));

        String masterXml = new String(masterParts.get("word/document.xml"), StandardCharsets.UTF_8);
        String documentXml = new String(generatedParts.get("word/document.xml"), StandardCharsets.UTF_8);
        String text = allWordText(documentXml);
        assertEquals(0, count(masterXml, "highlight", "yellow"), "Frank Foods master should be clean before generation.");
        assertEquals(0, count(documentXml, "highlight", "yellow"));
        for (String part : masterParts.keySet()) {
            if (part.startsWith("word/") && part.endsWith(".xml")) {
                assertEquals(0, count(new String(masterParts.get(part), StandardCharsets.UTF_8), "highlight", "yellow"),
                        "Prepared master contains a yellow highlight in " + part);
                assertEquals(0, count(new String(generatedParts.get(part), StandardCharsets.UTF_8), "highlight", "yellow"),
                        "Generated file contains a yellow highlight in " + part);
            }
        }
        assertTrue(text.contains("Ref: TFLF/HR/OL/2026/0001Date: 17 December 2026"), text);
        assertTrue(text.contains("Strictly Private & Confidential Ms Taylor Sample"), text);
        assertTrue(text.contains("Dear Ms Taylor Sample"), text);
        assertTrue(text.contains("Nationality: Sample | Passport No.: P1234567"), text);
        assertTrue(text.contains("Mobile: +971 50 123 4567 | Email: taylor@example.test"), text);
        assertTrue(text.contains("OFFER OF EMPLOYMENT – Production Supervisor"), text);
        assertEquals("Production Supervisor", tableValue(documentXml, "Designation"));
        assertEquals("Factory", tableValue(documentXml, "Department"));
        assertEquals("Factory Manager", tableValue(documentXml, "Reporting to"));
        assertTrue(text.contains("USD 10,000.00 (US Dollars Ten Thousand Only)"), text);
        assertTrue(text.contains("Initial USD per month"));
        assertTrue(text.contains("Revision USD per month"));
        assertEquals("4 January 2027", tableValue(documentXml, "Date of joining"));
        assertTrue(text.contains("4,000.00"));
        assertTrue(text.contains("3,000.00"));
        assertTrue(text.contains("5,000.00"));
        assertTrue(text.contains("12,000.00"));
        assertTrue(text.contains("written approval from the Finance Director and Management"), text);
        assertTrue(text.contains("for every two (2) years of completed service"), text);
        assertTrue(text.contains("two (2) months’ written notice"), text);
        assertTrue(text.contains("sixty (60) days’ written notice"), text);
        assertTrue(text.contains("by 24 December 2026, after which this offer will lapse"), text);
        assertTrue(text.contains("Date: 18 December 2026"), text);
        assertTrue(text.contains("Taylor Sample (Passport No. P1234567)"), text);
        assertTrue(text.contains("Maintain clean production records"), text);
        assertTrue(text.contains("Coordinate daily production"), text);
        assertTrue(text.contains("Manage factory production operations"), text);
        assertTrue(text.contains("Coordinate warehouse activities"), text);
        assertTrue(text.contains("You will be based primarily at the Ras Al Khaimah factory"), text);
        assertTrue(text.contains("Taylor Acknowledged"), text);
        assertFalse(text.contains("EMP NAME"));
        assertFalse(text.contains("Mr/Ms Employee name"));
    }

    private static Map<String, byte[]> unzip(byte[] archive) throws Exception {
        var parts = new java.util.LinkedHashMap<String, byte[]>();
        try (var input = new ZipInputStream(new ByteArrayInputStream(archive))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) parts.put(entry.getName(), input.readAllBytes());
        }
        return parts;
    }

    private static String allWordText(String xml) throws Exception {
        var document = parseXml(xml);
        var text = new StringBuilder();
        var nodes = document.getElementsByTagNameNS(WORD_NS, "t");
        for (int i = 0; i < nodes.getLength(); i++) text.append(nodes.item(i).getTextContent());
        return text.toString();
    }

    private static org.w3c.dom.Document parseXml(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static String tableValue(String xml, String label) throws Exception {
        var document = parseXml(xml);
        var rows = document.getElementsByTagNameNS(WORD_NS, "tr");
        for (int i = 0; i < rows.getLength(); i++) {
            var cells = ((org.w3c.dom.Element) rows.item(i)).getElementsByTagNameNS(WORD_NS, "tc");
            if (cells.getLength() < 2) continue;
            if (elementText((org.w3c.dom.Element) cells.item(0)).strip().equals(label)) {
                return elementText((org.w3c.dom.Element) cells.item(1)).strip();
            }
        }
        return null;
    }

    private static String elementText(org.w3c.dom.Element element) {
        var nodes = element.getElementsByTagNameNS(WORD_NS, "t");
        var text = new StringBuilder();
        for (int i = 0; i < nodes.getLength(); i++) text.append(nodes.item(i).getTextContent());
        return text.toString();
    }

    private static int count(String xml, String elementName, String attributeValue) throws Exception {
        var document = parseXml(xml);
        var nodes = document.getElementsByTagNameNS(WORD_NS, elementName);
        if (attributeValue == null) return nodes.getLength();
        int matches = 0;
        for (int i = 0; i < nodes.getLength(); i++) {
            if (attributeValue.equals(((org.w3c.dom.Element) nodes.item(i)).getAttributeNS(WORD_NS, "val"))) matches++;
        }
        return matches;
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
