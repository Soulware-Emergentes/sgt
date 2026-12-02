package lat.soulware.sgt.monitoring.infrastructure.clients.visionmodel;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.EvaluationDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetReading;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.MeasurementUnit;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Quantity;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingOutcome;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SecurementDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Supply;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SupplyName;
import lat.soulware.sgt.monitoring.domain.services.FieldSheetReader;
import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.people.publishedlanguage.LegalDocumentType;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads field sheets with a vision language model, through the OpenAI chat completions API. That API
 * is what a model run locally with Ollama or vLLM answers too, as do the services hosting the same
 * open-weight models, so which one reads is configuration: a base URL, a key and a model name.
 *
 * <p>The scan's first pages are rendered to images and sent with instructions and a JSON schema the
 * answer must follow. Each field of the answer is then checked on its own, and one that does not hold
 * up, such as a document number of the wrong shape, is left out rather than guessed at: the reviewer
 * fills it in. A scan that is no readable PDF, or an answer that is no JSON, is read as nothing. The
 * object store or the model being out of reach, or the model refusing the request, is a failed
 * attempt, which the field sheet counts towards giving its reading up.
 */
@Component
public class VisionModelFieldSheetReader implements FieldSheetReader {

    private static final Logger LOG = LoggerFactory.getLogger(VisionModelFieldSheetReader.class);

    private static final String COMPLETIONS_PATH = "/chat/completions";
    /** A field sheet fits on its first pages; any after them are annexes not worth the tokens. */
    private static final int PAGES_READ = 2;
    /** Enough for handwriting to stay legible, small enough to keep a page a few hundred kilobytes. */
    private static final float RENDER_DPI = 150f;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String INSTRUCTIONS = """
        You read scanned field sheets ("fichas de campo") of a Peruvian agricultural support program.
        They are written in Spanish, partly by hand. Each one records a field agent's visit to a
        beneficiary and the agricultural inputs ("insumos") the beneficiary used.

        Extract exactly these fields and answer with JSON only:
        - beneficiaryDocumentType: the beneficiary's identity document. DNI for a "DNI" (8 digits),
          FOREIGNER_ID_CARD for a "carné de extranjería", PASSPORT for a "pasaporte".
        - beneficiaryDocumentNumber: that document's number, digits and letters only, no spaces.
        - evaluationDate: the date (and time, if written) of the evaluation ("fecha de evaluación"),
          as yyyy-MM-dd or yyyy-MM-ddTHH:mm.
        - securementDate: the securement date ("fecha de aseguramiento"), same format.
        - supplies: every input used ("insumos usados"), each with its name as written, the amount as
          a number, and its unit: KILOGRAM for kg, LITER for litres, UNIT for units or pieces.

        Dates on the sheet are written day first (dd/mm/yyyy). Use null for any field that is blank,
        missing or that you cannot read with confidence, and leave supplies empty when none are
        listed. Never guess.""";

    private static final String READ_REQUEST = "Read this field sheet.";

    /** The answer the model is held to, where the service enforces a schema. */
    private static final Map<String, Object> ANSWER_SCHEMA = JSON.readValue(
        """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["beneficiaryDocumentType", "beneficiaryDocumentNumber", "evaluationDate", "securementDate", "supplies"],
          "properties": {
            "beneficiaryDocumentType": {"type": ["string", "null"], "enum": ["DNI", "FOREIGNER_ID_CARD", "PASSPORT", null]},
            "beneficiaryDocumentNumber": {"type": ["string", "null"]},
            "evaluationDate": {"type": ["string", "null"]},
            "securementDate": {"type": ["string", "null"]},
            "supplies": {
              "type": "array",
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["name", "amount", "unit"],
                "properties": {
                  "name": {"type": "string"},
                  "amount": {"type": "number"},
                  "unit": {"type": "string", "enum": ["KILOGRAM", "LITER", "UNIT"]}
                }
              }
            }
          }
        }""",
        new TypeReference<Map<String, Object>>() {
        }
    );

    /** The day-first forms a date may still come back in, despite being asked for ISO. */
    private static final List<DateTimeFormatter> DAY_FIRST_DATE_TIMES = List.of(
        DateTimeFormatter.ofPattern("d/M/yyyy H:mm"),
        DateTimeFormatter.ofPattern("d-M-yyyy H:mm")
    );
    private static final List<DateTimeFormatter> DAY_FIRST_DATES = List.of(
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy")
    );

    private final RestClient client;
    private final S3Client store;
    private final String bucket;
    private final String model;

    public VisionModelFieldSheetReader(
        RestClient.Builder builder,
        S3Client store,
        @Value("${monitoring.scans.bucket}") String bucket,
        @Value("${monitoring.reader.base-url}") String baseUrl,
        @Value("${monitoring.reader.api-key:}") String apiKey,
        @Value("${monitoring.reader.model}") String model
    ) {
        boolean isKeyed = apiKey != null && !apiKey.isBlank();
        this.client = builder
            .baseUrl(baseUrl)
            .defaultHeaders(headers -> {
                if (isKeyed) {
                    headers.setBearerAuth(apiKey);
                }
            })
            .build();
        this.store = store;
        this.bucket = bucket;
        this.model = model;
    }

    @Override
    public ReadingOutcome read(ScanKey key) {
        try {
            Optional<byte[]> scan = this.download(key);
            if (scan.isEmpty()) {
                LOG.warn("Scan {} is no longer in the object store, so it was read as nothing", key.value());
                return new ReadingOutcome(FieldSheetReading.nothingRead());
            }

            List<String> pages = render(scan.get());
            if (pages.isEmpty()) {
                LOG.warn("Scan {} is no readable PDF, so it was read as nothing", key.value());
                return new ReadingOutcome(FieldSheetReading.nothingRead());
            }

            String answer = this.ask(pages);
            return new ReadingOutcome(toReading(answer, key));
        } catch (SdkException | RestClientException e) {
            LOG.warn("Reading scan {} failed", key.value(), e);
            return ReadingOutcome.failure();
        }
    }

    private Optional<byte[]> download(ScanKey key) {
        try {
            byte[] bytes = this.store.getObjectAsBytes(request -> request.bucket(this.bucket).key(key.value()))
                .asByteArray();
            return Optional.of(bytes);
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

    /** @return the first pages as JPEG data URLs, none when the bytes are no PDF that renders */
    private static List<String> render(byte[] scan) {
        try (PDDocument document = Loader.loadPDF(scan)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), PAGES_READ);
            List<String> pages = new ArrayList<>(pageCount);
            for (int page = 0; page < pageCount; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, RENDER_DPI, ImageType.RGB);
                pages.add("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(toJpeg(image)));
            }
            return pages;
        } catch (IOException | UncheckedIOException e) {
            return List.of();
        }
    }

    private static byte[] toJpeg(BufferedImage image) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String ask(List<String> pages) {
        List<Object> content = new ArrayList<>();
        content.add(new TextPart("text", READ_REQUEST));
        pages.forEach(page -> content.add(new ImagePart("image_url", new ImageUrl(page))));
        CompletionRequest request = new CompletionRequest(
            this.model,
            0,
            List.of(new Message("system", INSTRUCTIONS), new Message("user", content)),
            new ResponseFormat("json_schema", new JsonSchema("field_sheet", true, ANSWER_SCHEMA))
        );

        CompletionResponse response = this.client.post()
            .uri(COMPLETIONS_PATH)
            .body(request)
            .retrieve()
            .body(CompletionResponse.class);
        boolean isAnswered = response != null
            && response.choices() != null
            && !response.choices().isEmpty()
            && response.choices().getFirst().message() != null;

        return isAnswered ? response.choices().getFirst().message().content() : null;
    }

    /** Checks each field of the model's answer on its own, keeping only those that hold up. */
    private static FieldSheetReading toReading(String answer, ScanKey key) {
        Optional<Answer> parsed = parse(answer);
        if (parsed.isEmpty()) {
            LOG.warn("The model's answer for scan {} is no JSON, so it was read as nothing", key.value());
            return FieldSheetReading.nothingRead();
        }
        Answer read = parsed.get();
        LocalDateTime evaluatedOn = toDateTime(read.evaluationDate());
        LocalDateTime securedOn = toDateTime(read.securementDate());

        return new FieldSheetReading(
            toLegalDocument(read.beneficiaryDocumentType(), read.beneficiaryDocumentNumber()),
            toSupplies(read.supplies()),
            evaluatedOn == null ? null : new EvaluationDate(evaluatedOn),
            securedOn == null ? null : new SecurementDate(securedOn)
        );
    }

    /** Models wrap JSON in prose or code fences when no schema is enforced; only the object is kept. */
    private static Optional<Answer> parse(String answer) {
        if (answer == null) {
            return Optional.empty();
        }
        int start = answer.indexOf('{');
        int end = answer.lastIndexOf('}');
        if (start < 0 || end < start) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(JSON.readValue(answer.substring(start, end + 1), Answer.class));
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }

    private static BeneficiaryLegalDocument toLegalDocument(String type, String number) {
        if (number == null) {
            return null;
        }
        String compact = number.replaceAll("[\\s.-]", "");
        Optional<LegalDocumentType> documentType = Optional.ofNullable(type)
            .flatMap(VisionModelFieldSheetReader::toDocumentType)
            .or(() -> LegalDocumentType.DNI.matches(compact) ? Optional.of(LegalDocumentType.DNI) : Optional.empty());

        return documentType
            .filter(kind -> kind.matches(compact))
            .map(kind -> new BeneficiaryLegalDocument(kind, compact))
            .orElse(null);
    }

    private static Optional<LegalDocumentType> toDocumentType(String type) {
        try {
            return Optional.of(LegalDocumentType.valueOf(type.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static LocalDateTime toDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException e) {
            // Not a date and time in ISO form; the forms below are tried next.
        }
        try {
            return LocalDate.parse(trimmed).atStartOfDay();
        } catch (DateTimeParseException e) {
            // Not a date in ISO form either.
        }
        for (DateTimeFormatter format : DAY_FIRST_DATE_TIMES) {
            try {
                return LocalDateTime.parse(trimmed, format);
            } catch (DateTimeParseException e) {
                // Tried against the next form.
            }
        }
        for (DateTimeFormatter format : DAY_FIRST_DATES) {
            try {
                return LocalDate.parse(trimmed, format).atStartOfDay();
            } catch (DateTimeParseException e) {
                // Tried against the next form.
            }
        }
        return null;
    }

    private static List<Supply> toSupplies(List<AnswerSupply> supplies) {
        if (supplies == null) {
            return List.of();
        }
        return supplies.stream()
            .filter(Objects::nonNull)
            .map(VisionModelFieldSheetReader::toSupply)
            .flatMap(Optional::stream)
            .toList();
    }

    private static Optional<Supply> toSupply(AnswerSupply supply) {
        boolean isNamed = supply.name() != null && !supply.name().isBlank();
        Optional<BigDecimal> amount = toAmount(supply.amount());
        Optional<MeasurementUnit> unit = toUnit(supply.unit());
        if (!isNamed || amount.isEmpty() || unit.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Supply(new SupplyName(supply.name().trim()), new Quantity(amount.get(), unit.get())));
    }

    private static Optional<BigDecimal> toAmount(String amount) {
        if (amount == null) {
            return Optional.empty();
        }
        try {
            BigDecimal value = new BigDecimal(amount.trim().replace(',', '.'));
            return value.signum() < 0 ? Optional.empty() : Optional.of(value);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static Optional<MeasurementUnit> toUnit(String unit) {
        if (unit == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(MeasurementUnit.valueOf(unit.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private record CompletionRequest(
        String model,
        double temperature,
        List<Message> messages,
        @JsonProperty("response_format") ResponseFormat responseFormat
    ) {
    }

    /** A chat message; its content is text, or a list of text and image parts. */
    private record Message(String role, Object content) {
    }

    private record TextPart(String type, String text) {
    }

    private record ImagePart(String type, @JsonProperty("image_url") ImageUrl imageUrl) {
    }

    private record ImageUrl(String url) {
    }

    private record ResponseFormat(String type, @JsonProperty("json_schema") JsonSchema jsonSchema) {
    }

    private record JsonSchema(String name, boolean strict, Map<String, Object> schema) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CompletionResponse(List<Choice> choices) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Choice(AnswerMessage message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnswerMessage(String content) {
    }

    /** The model's answer, every value as text so a number written as one is still read. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Answer(
        String beneficiaryDocumentType,
        String beneficiaryDocumentNumber,
        String evaluationDate,
        String securementDate,
        List<AnswerSupply> supplies
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnswerSupply(String name, String amount, String unit) {
    }
}
