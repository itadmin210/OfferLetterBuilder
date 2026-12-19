package com.frankholdings.documentbuilder.offerletter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Edits mapped text in a fresh OOXML package and removes yellow placeholder markers.
 * Every other DOCX package entry (including images, relationships and styles) is
 * copied without parsing or re-serializing it.
 */
@Component
public class DocxTemplateProcessor {
    private static final String WORD_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String XML_NS = XMLConstants.XML_NS_URI;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK);
    private static final String TEMPLATE_RESOURCE = "templates/flgt-offer-letter-master.docx";
    private static final String FRANK_FOODS_TEMPLATE_RESOURCE = "templates/frank-foods-factory-master.docx";

    public byte[] generate(OfferLetterRequest request, String offerReference) throws IOException {
        String templateResource = request.company() == OfferLetterCompany.FRANK_FOODS
                ? FRANK_FOODS_TEMPLATE_RESOURCE : TEMPLATE_RESOURCE;
        try (var template = new ClassPathResource(templateResource).getInputStream();
             var input = new ZipInputStream(template);
             var outputBytes = new ByteArrayOutputStream();
             var output = new ZipOutputStream(outputBytes)) {
            ZipEntry entry;
            boolean foundDocument = false;
            while ((entry = input.getNextEntry()) != null) {
                byte[] content = input.readAllBytes();
                if (entry.getName().equals("word/document.xml")) {
                    content = request.company() == OfferLetterCompany.FRANK_FOODS
                            ? updateFrankFoodsDocumentXml(content, request, offerReference)
                            : updateDocumentXml(content, request, offerReference);
                    foundDocument = true;
                } else if (isWordStoryXml(entry.getName())) {
                    content = removeYellowHighlights(content);
                }
                ZipEntry copy = new ZipEntry(entry.getName());
                if (entry.getTime() >= 0) copy.setTime(entry.getTime());
                output.putNextEntry(copy);
                output.write(content);
                output.closeEntry();
            }
            if (!foundDocument) throw new IOException("The offer-letter master DOCX has no main document part.");
            output.finish();
            return outputBytes.toByteArray();
        }
    }

    private byte[] updateDocumentXml(byte[] source, OfferLetterRequest request, String offerReference) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(source));

            List<Element> paragraphs = elements(document, "p");
            boolean referenceFound = false;
            boolean recipientFound = false;
            boolean greetingFound = false;
            boolean salaryFound = false;
            boolean basicSalaryFound = false;
            boolean allowanceFound = false;
            boolean noticeFound = false;
            boolean acceptanceNameFound = false;
            boolean annexDateFound = false;
            boolean annexDesignationFound = false;

            for (Element paragraph : paragraphs) {
                String text = paragraphText(paragraph);
                if (text.startsWith("Ref: FLGT/HR/OL/2026/")) {
                    replaceHighlighted(paragraph, "FLGT/HR/OL/2026/009", offerReference);
                    insertAfterLabel(paragraph, "Date:", formatDate(request.offerDate()));
                    referenceFound = true;
                } else if (text.startsWith("Mr / Ms Employee name")) {
                    replaceHighlighted(paragraph, "Mr / Ms Employee name", request.salutation() + " " + request.employeeName());
                    recipientFound = true;
                } else if (text.startsWith("Nationality:")) {
                    replaceHighlighted(paragraph, "Nationality:| Passport No.: ",
                            "Nationality: " + request.nationality() + " | Passport No.: " + request.passportNumber());
                } else if (text.startsWith("Mobile:")) {
                    replaceHighlighted(paragraph, "Mobile: |   Email: ",
                            "Mobile: " + request.mobile() + " |   Email: " + request.email());
                } else if (text.startsWith("Subject:")) {
                    replaceHighlighted(paragraph, "(Designation)", request.designation());
                } else if (text.startsWith("Dear Mr / Ms Employee Name")) {
                    replaceHighlighted(paragraph, "Mr / Ms Employee Name", request.salutation() + " " + request.employeeName());
                    greetingFound = true;
                } else if (text.startsWith("Your starting total monthly salary is ")) {
                    replaceHighlighted(paragraph, "AED (UAE Dirhams", "AED " + money(request.totalMonthlySalary()) + " (UAE Dirhams");
                    replaceHighlighted(paragraph, " in words", " " + request.totalMonthlySalaryInWords());
                    salaryFound = true;
                } else if (text.equals("40% of Gross")) {
                    replaceHighlighted(paragraph, "40% of Gross", money(request.basicSalary()));
                    basicSalaryFound = true;
                } else if (text.startsWith("60% of Gross")) {
                    replaceHighlighted(paragraph, "60% of Gross", money(request.otherAllowance()));
                    allowanceFound = true;
                } else if (text.startsWith("After probation: Either party may end the employment")) {
                    replaceHighlighted(paragraph, "30 / 60 (depending on the Experience level)", request.noticePeriodDays());
                    noticeFound = true;
                } else if (text.equals("Name of the Employee")) {
                    replaceHighlighted(paragraph, "Name of the Employee", nonBlank(request.acceptanceName(), ""));
                    acceptanceNameFound = true;
                } else if (text.startsWith("Date: ____________________") && request.acceptanceDate() != null) {
                    replacePlainText(paragraph, "____________________", formatDate(request.acceptanceDate()));
                } else if (text.startsWith("Annexure 1 – Job Description")) {
                    replaceHighlighted(paragraph, "Date", formatDate(request.offerDate()));
                    annexDateFound = true;
                } else if (text.strip().equals("Designation") && hasYellowText(paragraph, "Designation")) {
                    replaceHighlighted(paragraph, "Designation", request.designation());
                    annexDesignationFound = true;
                }
            }

            fillTotalMonthlySalary(document, request.totalMonthlySalary());
            fillTableValue(document, "Designation", request.designation());
            fillTableValue(document, "Date of Joining", dateOrNull(request.dateOfJoining()));
            fillTableValue(document, "Reporting To", request.reportingTo());
            fillTableValue(document, "Job Title", nonBlank(request.jobTitle(), request.designation()));
            fillTableValue(document, "Department", request.department());
            fillTableValue(document, "Reports To", request.reportingTo());
            fillTableValue(document, "Experience Level", request.experienceLevel());
            insertDescriptionText(document, "Role Purpose", request.rolePurpose(), "BodyText", null);
            insertDescriptionText(document, "Key Responsibilities", request.keyResponsibilities(), "ListParagraph", "Deliver goods to customers");
            fillDescriptionSection(document, "Performance Measures", request.performanceMeasures());
            fillDescriptionSection(document, "Requirements", request.requirements());

            List<String> missing = new ArrayList<>();
            if (!referenceFound) missing.add("offer reference and date");
            if (!recipientFound) missing.add("recipient name");
            if (!greetingFound) missing.add("greeting name");
            if (!salaryFound || !basicSalaryFound || !allowanceFound) missing.add("salary fields");
            if (!noticeFound) missing.add("notice period");
            if (!acceptanceNameFound) missing.add("acceptance name");
            if (!annexDateFound || !annexDesignationFound) missing.add("Annexure 1 fields");
            if (!missing.isEmpty()) throw new IOException("Template variable map did not match: " + String.join(", ", missing));

            var transformed = new ByteArrayOutputStream(source.length + 4096);
            var transformerFactory = TransformerFactory.newInstance();
            transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            var transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            removeYellowHighlights(document);
            transformer.transform(new DOMSource(document), new StreamResult(transformed));
            return transformed.toByteArray();
        } catch (IOException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IOException("Could not process the FLGT master DOCX.", exception);
        }
    }

    private byte[] updateFrankFoodsDocumentXml(byte[] source, OfferLetterRequest request, String offerReference) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(source));
            String employeeName = request.salutation() + " " + request.employeeName();
            String currency = nonBlank(request.salaryCurrency(), "AED");
            String currencyName = nonBlank(request.salaryCurrencyName(), "UAE Dirhams");
            boolean referenceFound = false;
            boolean employeeDetailsFound = false;
            boolean greetingFound = false;
            boolean salaryFound = false;
            boolean acceptanceFound = false;
            boolean deadlineFound = false;
            boolean appendixAckFound = false;

            for (Element paragraph : elements(document, "p")) {
                String text = paragraphText(paragraph);
                if (text.startsWith("Ref: TFLF/HR/OL/") && text.contains("Date:")) {
                    int dateAt = text.indexOf("Date:");
                    String oldReference = text.substring("Ref: ".length(), dateAt);
                    String oldDate = text.substring(dateAt + "Date:".length()).strip();
                    replacePlainText(paragraph, oldReference, offerReference);
                    replacePlainText(paragraph, oldDate, formatDate(request.offerDate()));
                    referenceFound = true;
                } else if (text.startsWith("Strictly Private & Confidential ")) {
                    replacePlainText(paragraph, "Mr/Ms Employee name", employeeName);
                    employeeDetailsFound = true;
                } else if (text.startsWith("Nationality:")) {
                    replacePlainText(paragraph, text, "Nationality: " + request.nationality()
                            + " | Passport No.: " + request.passportNumber());
                } else if (text.startsWith("Mobile:")) {
                    replacePlainText(paragraph, text, "Mobile: " + request.mobile() + " | Email: " + request.email());
                } else if (text.startsWith("OFFER OF EMPLOYMENT ")) {
                    int separator = text.indexOf("– ");
                    if (separator >= 0) replacePlainText(paragraph, text.substring(separator + 2), request.designation());
                } else if (text.startsWith("Dear Mr/Ms Employee name")) {
                    replacePlainText(paragraph, "Mr/Ms Employee name", employeeName);
                    greetingFound = true;
                } else if (text.startsWith("You will receive a total monthly salary of ")) {
                    replacePlainText(paragraph, "AED (UAE Dirhams)", currency + " " + money(request.totalMonthlySalary())
                            + " (" + currencyName + " " + request.totalMonthlySalaryInWords() + ")");
                    salaryFound = true;
                } else if (text.contains("COO / Line Manager and Management")) {
                    replacePlainText(paragraph, "COO / Line Manager",
                            nonBlank(request.salaryApprovalDesignation(), "COO / Line Manager"));
                } else if (text.startsWith("Air ticket:")) {
                    String start = "for every ";
                    int from = text.indexOf(start);
                    int to = text.indexOf(" years of completed service", from);
                    if (from >= 0 && to > from) {
                        String oldFrequency = text.substring(from, to + " years".length());
                        String selectedFrequency = request.airTicketFrequencyYears();
                        String replacement = selectedFrequency.equals("1") ? "for every one (1) year" : "for every two (2) years";
                        replacePlainText(paragraph, oldFrequency, replacement);
                    }
                } else if (text.startsWith("You will be on probation for six")) {
                    String months = request.probationNoticeMonths();
                    String replacement = months.equals("1") ? "one (1) month’s written notice" : "two (2) months’ written notice";
                    replacePlainText(paragraph, "one or two (1 or 2) month’s written notice", replacement);
                } else if (text.startsWith("After confirmation of employment")) {
                    String days = request.postConfirmationNoticeDays();
                    String replacement = "%s (%s) days’ written notice".formatted(numberWords(days), days);
                    replacePlainText(paragraph, "thirty (30 /60/90) days’ written notice", replacement);
                } else if (text.startsWith("Please confirm your acceptance by signing")) {
                    replacePlainText(paragraph, "by Date,", "by " + formatDate(request.acceptanceDeadline()) + ",");
                    deadlineFound = true;
                } else if (text.startsWith("Alan Frank George Franklin Chief Executive Officer (CEO) Date:")) {
                    if (request.ceoDate() != null) replacePlainText(paragraph, "Date:", "Date: " + formatDate(request.ceoDate()));
                } else if (text.startsWith("I, EMP NAME (Passport No.),")) {
                    String acceptanceName = nonBlank(request.acceptanceName(), request.employeeName());
                    replacePlainText(paragraph, "EMP NAME (Passport No.)",
                            acceptanceName + " (Passport No. " + request.passportNumber() + ")");
                    acceptanceFound = true;
                } else if (text.equals("EMP NAME")) {
                    replacePlainText(paragraph, "EMP NAME",
                            nonBlank(request.employeeAcknowledgementName(), request.employeeName()));
                    appendixAckFound = true;
                }
            }

            String designation = request.designation();
            fillTableValue(document, "Designation", designation);
            fillTableValue(document, "Department", request.department());
            fillTableValue(document, "Reporting to", request.reportingTo());
            fillTableValue(document, "Job title", nonBlank(request.jobTitle(), designation));
            fillTableValue(document, "Reports to", request.reportingTo());
            fillTableValue(document, "Date of joining", dateOrNull(request.dateOfJoining()));
            fillTableValue(document, "Name", nonBlank(request.acceptanceName(), request.employeeName()));
            replaceTableCellText(document, "Initial AED per month", "Initial " + currency + " per month");
            replaceTableCellText(document, "Revision AED per month", "Revision " + currency + " per month");
            replaceSalaryRowValue(document, "Basic salary", 1, money(request.basicSalary()));
            replaceSalaryRowValue(document, "Housing allowance", 1, money(request.housingAllowance()));
            replaceSalaryRowValue(document, "Other allowances (incl. transport)", 1, money(request.otherAllowances()));
            replaceSalaryRowValue(document, "Total monthly salary", 1, money(request.totalMonthlySalary()));
            setSalaryRowValue(document, "Basic salary", 2, request.revisionBasicSalary());
            setSalaryRowValue(document, "Housing allowance", 2, request.revisionHousingAllowance());
            setSalaryRowValue(document, "Other allowances (incl. transport)", 2, request.revisionOtherAllowances());
            setSalaryRowValue(document, "Total monthly salary", 2, request.revisionTotalMonthlySalary());

            fillFrankFoodsSection(document, "JOB DESCRIPTION", request.jobDescription(), false);
            fillFrankFoodsSection(document, "KEY RESPONSIBILITIES AND DUTIES", request.keyResponsibilities(), true);

            List<String> missing = new ArrayList<>();
            if (!referenceFound) missing.add("TFLF offer reference and date");
            if (!employeeDetailsFound || !greetingFound) missing.add("employee name fields");
            if (!salaryFound) missing.add("salary sentence");
            if (!acceptanceFound || !appendixAckFound) missing.add("employee acceptance / acknowledgement");
            if (!deadlineFound) missing.add("acceptance deadline");
            if (!missing.isEmpty()) throw new IOException("Frank Foods template field map did not match: " + String.join(", ", missing));

            var transformed = new ByteArrayOutputStream(source.length + 8192);
            var transformerFactory = TransformerFactory.newInstance();
            transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            var transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            removeYellowHighlights(document);
            transformer.transform(new DOMSource(document), new StreamResult(transformed));
            return transformed.toByteArray();
        } catch (IOException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IOException("Could not process the Frank Foods master DOCX.", exception);
        }
    }

    private static byte[] removeYellowHighlights(byte[] source) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(source));
            if (removeYellowHighlights(document) == 0) return source;

            var transformed = new ByteArrayOutputStream(source.length);
            var transformerFactory = TransformerFactory.newInstance();
            transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            var transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            transformer.transform(new DOMSource(document), new StreamResult(transformed));
            return transformed.toByteArray();
        } catch (Exception exception) {
            throw new IOException("Could not remove placeholder highlighting from the generated DOCX.", exception);
        }
    }

    private static int removeYellowHighlights(Document document) {
        NodeList allHighlights = document.getElementsByTagNameNS(WORD_NS, "highlight");
        List<Element> yellowHighlights = new ArrayList<>();
        for (int i = 0; i < allHighlights.getLength(); i++) {
            Element highlight = (Element) allHighlights.item(i);
            if ("yellow".equals(highlight.getAttributeNS(WORD_NS, "val"))) yellowHighlights.add(highlight);
        }
        yellowHighlights.forEach(highlight -> highlight.getParentNode().removeChild(highlight));
        return yellowHighlights.size();
    }

    private static boolean isWordStoryXml(String name) {
        return name.matches("word/(header\\d+|footer\\d+|footnotes|endnotes|comments)\\.xml");
    }

    private static void fillTotalMonthlySalary(Document document, BigDecimal amount) throws IOException {
        for (Element row : elements(document, "tr")) {
            List<Element> cells = directChildren(row, "tc");
            if (cells.size() < 2 || !paragraphText(cells.get(0)).contains("Total Monthly Salary")) continue;
            Element paragraph = firstDescendant(cells.get(1), "p");
            if (paragraph == null) throw new IOException("Total monthly salary cell is missing its paragraph.");
            if (paragraphText(paragraph).isBlank()) {
                Element run = document.createElementNS(WORD_NS, "w:r");
                Element text = document.createElementNS(WORD_NS, "w:t");
                text.setTextContent(money(amount));
                run.appendChild(text);
                paragraph.appendChild(run);
            }
            return;
        }
        throw new IOException("Template total monthly salary row was not found.");
    }

    private static void fillTableValue(Document document, String label, String value) throws IOException {
        if (value == null || value.isBlank()) return;
        for (Element row : elements(document, "tr")) {
            List<Element> cells = directChildren(row, "tc");
            if (cells.size() < 2 || !paragraphText(cells.get(0)).strip().equals(label)) continue;
            Element paragraph = firstDescendant(cells.get(1), "p");
            if (paragraph == null) throw new IOException("Template value cell is missing for " + label + ".");
            if (paragraphText(paragraph).isBlank()) {
                Element run = document.createElementNS(WORD_NS, "w:r");
                Element text = document.createElementNS(WORD_NS, "w:t");
                text.setTextContent(value);
                run.appendChild(text);
                paragraph.appendChild(run);
            }
        }
    }

    private static void replaceTableCellText(Document document, String oldText, String newText) throws IOException {
        Element paragraph = findParagraph(document, oldText);
        if (paragraph == null) throw new IOException("Template table field was not found: " + oldText);
        replacePlainText(paragraph, oldText, newText);
    }

    private static void replaceSalaryRowValue(Document document, String label, int valueColumn, String value) throws IOException {
        for (Element row : elements(document, "tr")) {
            List<Element> cells = directChildren(row, "tc");
            if (cells.size() <= valueColumn || !paragraphText(cells.get(0)).strip().equals(label)) continue;
            Element paragraph = firstDescendant(cells.get(valueColumn), "p");
            if (paragraph == null) throw new IOException("Template salary cell is missing for " + label + ".");
            String current = paragraphText(paragraph);
            if (!current.isBlank()) replacePlainText(paragraph, current, value);
            else addTextRun(document, paragraph, value);
            return;
        }
        throw new IOException("Template salary row was not found: " + label);
    }

    private static void setSalaryRowValue(Document document, String label, int valueColumn, BigDecimal amount) throws IOException {
        if (amount == null) return;
        for (Element row : elements(document, "tr")) {
            List<Element> cells = directChildren(row, "tc");
            if (cells.size() <= valueColumn || !paragraphText(cells.get(0)).strip().equals(label)) continue;
            Element paragraph = firstDescendant(cells.get(valueColumn), "p");
            if (paragraph == null) throw new IOException("Template salary cell is missing for " + label + ".");
            String current = paragraphText(paragraph);
            if (!current.isBlank()) replacePlainText(paragraph, current, money(amount));
            else addTextRun(document, paragraph, money(amount));
            return;
        }
        throw new IOException("Template salary row was not found: " + label);
    }

    private static void fillFrankFoodsSection(Document document, String heading, String value, boolean bulletList) throws IOException {
        if (value == null || value.isBlank()) return;
        Element headingParagraph = findParagraph(document, heading);
        if (headingParagraph == null) throw new IOException("Frank Foods template heading was not found: " + heading);
        List<String> content = lines(value);
        List<Element> blanks = new ArrayList<>();
        for (Node sibling = headingParagraph.getNextSibling(); sibling != null; sibling = sibling.getNextSibling()) {
            if (sibling instanceof Element element && "tbl".equals(element.getLocalName())) break;
            if (sibling instanceof Element element && "p".equals(element.getLocalName())) {
                if (!paragraphText(element).isBlank()) break;
                blanks.add(element);
            }
        }
        Element listTemplate = bulletList ? findParagraphStartingWith(document,
                "You will be based primarily at the Ras Al Khaimah factory") : null;
        Element listProperties = listTemplate == null ? null : directChild(listTemplate, "pPr");
        Element normalProperties = blanks.isEmpty() ? null : directChild(blanks.get(0), "pPr");
        Element cursor = headingParagraph;
        for (int i = 0; i < content.size(); i++) {
            Element paragraph;
            if (i < blanks.size()) {
                paragraph = blanks.get(i);
                if (bulletList && listProperties != null) {
                    Element oldProperties = directChild(paragraph, "pPr");
                    if (oldProperties != null) paragraph.removeChild(oldProperties);
                    paragraph.insertBefore(document.importNode(listProperties, true), paragraph.getFirstChild());
                }
                addTextRun(document, paragraph, content.get(i));
            } else {
                paragraph = newParagraph(document, bulletList ? listProperties : normalProperties, content.get(i));
                cursor.getParentNode().insertBefore(paragraph, cursor.getNextSibling());
            }
            cursor = paragraph;
        }
    }

    private static String numberWords(String number) {
        return switch (number) {
            case "30" -> "thirty";
            case "60" -> "sixty";
            case "90" -> "ninety";
            default -> throw new IllegalArgumentException("Unsupported notice period.");
        };
    }

    private static void insertDescriptionText(Document document, String heading, String value,
            String paragraphStyle, String listParagraphPrefix) throws IOException {
        if (value == null || value.isBlank()) return;
        Element headingParagraph = findParagraph(document, heading);
        if (headingParagraph == null) throw new IOException("Template Job Description heading was not found: " + heading);
        Element paragraphProperties;
        if (listParagraphPrefix == null) {
            Element bodyText = findParagraphByStyle(document, paragraphStyle);
            paragraphProperties = bodyText == null ? null : directChild(bodyText, "pPr");
        } else {
            Element listParagraph = findParagraphStartingWith(document, listParagraphPrefix);
            paragraphProperties = listParagraph == null ? null : directChild(listParagraph, "pPr");
        }
        insertParagraphLinesAfter(document, headingParagraph, paragraphProperties, value);
    }

    private static void fillDescriptionSection(Document document, String heading, String value) throws IOException {
        if (value == null || value.isBlank()) return;
        Element headingParagraph = findParagraph(document, heading);
        if (headingParagraph == null) throw new IOException("Template Job Description heading was not found: " + heading);
        List<String> lines = lines(value);
        Element nextParagraph = nextParagraphSibling(headingParagraph);
        if (nextParagraph != null && paragraphText(nextParagraph).isBlank()) {
            Element properties = directChild(nextParagraph, "pPr");
            addTextRun(document, nextParagraph, lines.get(0));
            Element cursor = nextParagraph;
            for (int i = 1; i < lines.size(); i++) {
                Element extra = newParagraph(document, properties, lines.get(i));
                cursor.getParentNode().insertBefore(extra, cursor.getNextSibling());
                cursor = extra;
            }
        } else {
            Element bodyText = findParagraphByStyle(document, "BodyText");
            insertParagraphLinesAfter(document, headingParagraph, bodyText == null ? null : directChild(bodyText, "pPr"), value);
        }
    }

    private static void insertParagraphLinesAfter(Document document, Element anchor, Element properties, String value) {
        Element cursor = anchor;
        for (String line : lines(value)) {
            Element paragraph = newParagraph(document, properties, line);
            cursor.getParentNode().insertBefore(paragraph, cursor.getNextSibling());
            cursor = paragraph;
        }
    }

    private static Element newParagraph(Document document, Element properties, String value) {
        Element paragraph = document.createElementNS(WORD_NS, "w:p");
        if (properties != null) paragraph.appendChild(document.importNode(properties, true));
        addTextRun(document, paragraph, value);
        return paragraph;
    }

    private static void addTextRun(Document document, Element paragraph, String value) {
        Element run = document.createElementNS(WORD_NS, "w:r");
        Element text = document.createElementNS(WORD_NS, "w:t");
        text.setTextContent(value);
        text.setAttributeNS(XML_NS, "xml:space", "preserve");
        run.appendChild(text);
        paragraph.appendChild(run);
    }

    private static List<String> lines(String value) {
        return java.util.Arrays.stream(value.split("\\R"))
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
    }

    private static Element findParagraph(Document document, String exactText) {
        return elements(document, "p").stream().filter(p -> paragraphText(p).strip().equals(exactText)).findFirst().orElse(null);
    }

    private static Element findParagraphStartingWith(Document document, String prefix) {
        return elements(document, "p").stream().filter(p -> paragraphText(p).startsWith(prefix)).findFirst().orElse(null);
    }

    private static Element findParagraphByStyle(Document document, String style) {
        for (Element paragraph : elements(document, "p")) {
            Element properties = directChild(paragraph, "pPr");
            Element paragraphStyle = properties == null ? null : directChild(properties, "pStyle");
            if (paragraphStyle != null && style.equals(paragraphStyle.getAttributeNS(WORD_NS, "val"))) return paragraph;
        }
        return null;
    }

    private static Element nextParagraphSibling(Element paragraph) {
        for (Node sibling = paragraph.getNextSibling(); sibling != null; sibling = sibling.getNextSibling()) {
            if (sibling instanceof Element element && "p".equals(element.getLocalName())) return element;
            if (sibling instanceof Element element && "tbl".equals(element.getLocalName())) return null;
        }
        return null;
    }

    private static Element directChild(Element parent, String localName) {
        if (parent == null) return null;
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && localName.equals(element.getLocalName())) return element;
        }
        return null;
    }

    private static void insertAfterLabel(Element paragraph, String label, String value) throws IOException {
        for (Element node : textNodes(paragraph)) {
            String text = node.getTextContent();
            int at = text.indexOf(label);
            if (at < 0) continue;
            int end = at + label.length();
            String suffix = text.substring(end).replaceFirst("^\\s*", "");
            setText(node, text.substring(0, end) + " " + value + suffix);
            return;
        }
        throw new IOException("Template date label was not found.");
    }

    private static void replacePlainText(Element paragraph, String target, String replacement) throws IOException {
        if (!replaceRange(paragraph, target, replacement, false)) throw new IOException("Template field was not found: " + target);
    }

    private static void replaceHighlighted(Element paragraph, String target, String replacement) throws IOException {
        if (!replaceRange(paragraph, target, replacement, true)) throw new IOException("Yellow-highlighted template field was not found: " + target);
    }

    private static boolean replaceRange(Element paragraph, String target, String replacement, boolean requireYellow) {
        List<Element> nodes = textNodes(paragraph);
        StringBuilder combined = new StringBuilder();
        List<Integer> starts = new ArrayList<>(nodes.size());
        for (Element node : nodes) {
            starts.add(combined.length());
            combined.append(node.getTextContent());
        }
        int from = combined.indexOf(target);
        if (from < 0 || combined.indexOf(target, from + 1) >= 0) return false;
        int to = from + target.length();
        boolean foundText = false;
        for (int i = 0; i < nodes.size(); i++) {
            int nodeStart = starts.get(i);
            int nodeEnd = nodeStart + nodes.get(i).getTextContent().length();
            if (nodeEnd <= from || nodeStart >= to) continue;
            foundText = true;
            if (requireYellow && !isYellowRun(nodes.get(i))) return false;
        }
        if (!foundText) return false;

        boolean inserted = false;
        for (int i = 0; i < nodes.size(); i++) {
            Element node = nodes.get(i);
            int nodeStart = starts.get(i);
            int nodeEnd = nodeStart + node.getTextContent().length();
            if (nodeEnd <= from || nodeStart >= to) continue;
            int localStart = Math.max(0, from - nodeStart);
            int localEnd = Math.min(nodeEnd - nodeStart, to - nodeStart);
            String original = node.getTextContent();
            String insertedValue = inserted ? "" : replacement;
            setText(node, original.substring(0, localStart) + insertedValue + original.substring(localEnd));
            inserted = true;
        }
        return true;
    }

    private static boolean isYellowRun(Element textNode) {
        Node node = textNode.getParentNode();
        while (node instanceof Element element && !element.getLocalName().equals("r")) node = node.getParentNode();
        if (!(node instanceof Element run)) return false;
        for (Element highlight : directDescendants(run, "highlight")) {
            if ("yellow".equals(highlight.getAttributeNS(WORD_NS, "val"))) return true;
        }
        return false;
    }

    private static boolean hasYellowText(Element paragraph, String expected) {
        for (Element node : textNodes(paragraph)) {
            if (node.getTextContent().equals(expected) && isYellowRun(node)) return true;
        }
        return false;
    }

    private static String paragraphText(Element parent) {
        StringBuilder text = new StringBuilder();
        for (Element node : textNodes(parent)) text.append(node.getTextContent());
        return text.toString();
    }

    private static List<Element> textNodes(Element element) {
        List<Element> nodes = new ArrayList<>();
        NodeList all = element.getElementsByTagNameNS(WORD_NS, "t");
        for (int i = 0; i < all.getLength(); i++) nodes.add((Element) all.item(i));
        return nodes;
    }

    private static List<Element> elements(Document document, String localName) {
        List<Element> nodes = new ArrayList<>();
        NodeList all = document.getElementsByTagNameNS(WORD_NS, localName);
        for (int i = 0; i < all.getLength(); i++) nodes.add((Element) all.item(i));
        return nodes;
    }

    private static List<Element> directChildren(Element parent, String localName) {
        List<Element> found = new ArrayList<>();
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && localName.equals(element.getLocalName())) found.add(element);
        }
        return found;
    }

    private static List<Element> directDescendants(Element parent, String localName) {
        List<Element> found = new ArrayList<>();
        NodeList all = parent.getElementsByTagNameNS(WORD_NS, localName);
        for (int i = 0; i < all.getLength(); i++) found.add((Element) all.item(i));
        return found;
    }

    private static Element firstDescendant(Element parent, String localName) {
        NodeList all = parent.getElementsByTagNameNS(WORD_NS, localName);
        return all.getLength() == 0 ? null : (Element) all.item(0);
    }

    private static void setText(Element node, String value) {
        node.setTextContent(value);
        if (value.startsWith(" ") || value.endsWith(" ")) node.setAttributeNS(XML_NS, "xml:space", "preserve");
    }

    private static String money(BigDecimal value) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        format.setGroupingUsed(true);
        return format.format(value);
    }

    private static String formatDate(java.time.LocalDate value) {
        return DATE_FORMAT.format(value);
    }

    private static String dateOrNull(java.time.LocalDate value) {
        return value == null ? null : formatDate(value);
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
