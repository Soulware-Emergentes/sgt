package lat.soulware.sgt.monitoring.infrastructure.clients.visionmodel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.EvaluationDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetReading;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.MeasurementUnit;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Quantity;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingOutcome;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SecurementDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Supply;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SupplyName;
import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.people.publishedlanguage.LegalDocumentType;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/**
 * How a field sheet's scan is read: rendered and sent to the model through the chat completions
 * API, and the answer checked field by field, keeping only what holds up.
 */
class VisionModelFieldSheetReaderTest {

    private static final String BASE_URL = "http://model.test/v1";
    private static final String COMPLETIONS = BASE_URL + "/chat/completions";
    private static final String MODEL = "qwen2.5vl:3b";
    private static final ScanKey KEY = new ScanKey("field-sheets/scan.pdf");

    @Test
    void theScanIsSentAsImagesToTheConfiguredModel() throws IOException {
        Fixture fixture = new Fixture("secret-key", pdf());
        fixture.server.expect(requestTo(COMPLETIONS))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer secret-key"))
            .andExpect(jsonPath("$.model").value(MODEL))
            .andExpect(jsonPath("$.response_format.type").value("json_schema"))
            .andExpect(jsonPath("$.messages[1].content[1].type").value("image_url"))
            .andExpect(jsonPath("$.messages[1].content[1].image_url.url").value(org.hamcrest.Matchers.startsWith("data:image/jpeg;base64,")))
            .andRespond(answering("{}"));

        fixture.reader.read(KEY);

        fixture.server.verify();
    }

    @Test
    void aLocalModelIsSentNoKey() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS))
            .andExpect(headerDoesNotExist("Authorization"))
            .andRespond(answering("{}"));

        fixture.reader.read(KEY);

        fixture.server.verify();
    }

    @Test
    void whatTheModelReadIsTheReading() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS)).andRespond(answering("""
            {"beneficiaryDocumentType": "DNI", "beneficiaryDocumentNumber": "4512 3678",
             "evaluationDate": "2026-09-01T10:30", "securementDate": "03/09/2026",
             "supplies": [{"name": "Urea", "amount": 2.5, "unit": "KILOGRAM"},
                          {"name": "Semilla de papa", "amount": "40", "unit": "unit"}]}"""));

        FieldSheetReading reading = fixture.reader.read(KEY).read().orElseThrow();

        assertThat(reading).isEqualTo(new FieldSheetReading(
            new BeneficiaryLegalDocument(LegalDocumentType.DNI, "45123678"),
            List.of(
                new Supply(new SupplyName("Urea"), new Quantity(new BigDecimal("2.5"), MeasurementUnit.KILOGRAM)),
                new Supply(new SupplyName("Semilla de papa"), new Quantity(new BigDecimal("40"), MeasurementUnit.UNIT))
            ),
            new EvaluationDate(LocalDateTime.of(2026, 9, 1, 10, 30)),
            new SecurementDate(LocalDateTime.of(2026, 9, 3, 0, 0))
        ));
    }

    @Test
    void whatDoesNotHoldUpIsLeftOutRatherThanGuessed() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS)).andRespond(answering("""
            {"beneficiaryDocumentType": "DNI", "beneficiaryDocumentNumber": "4512367",
             "evaluationDate": "the first of September", "securementDate": null,
             "supplies": [{"name": "Urea", "amount": -1, "unit": "KILOGRAM"},
                          {"name": "", "amount": 1, "unit": "LITER"},
                          {"name": "Guano", "amount": 3, "unit": "SACK"},
                          {"name": "Fungicida", "amount": "1,5", "unit": "LITER"}]}"""));

        FieldSheetReading reading = fixture.reader.read(KEY).read().orElseThrow();

        assertThat(reading.beneficiaryLegalDocument()).isNull();
        assertThat(reading.evaluationDate()).isNull();
        assertThat(reading.securementDate()).isNull();
        assertThat(reading.usedSupplies()).containsExactly(
            new Supply(new SupplyName("Fungicida"), new Quantity(new BigDecimal("1.5"), MeasurementUnit.LITER))
        );
    }

    @Test
    void anAnswerWrappedInProseIsStillRead() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS)).andRespond(answering("""
            Here is the field sheet:
            ```json
            {"beneficiaryDocumentType": null, "beneficiaryDocumentNumber": "87654321", "evaluationDate": "2026-09-01",
             "securementDate": null, "supplies": []}
            ```"""));

        FieldSheetReading reading = fixture.reader.read(KEY).read().orElseThrow();

        assertThat(reading.beneficiaryLegalDocument())
            .isEqualTo(new BeneficiaryLegalDocument(LegalDocumentType.DNI, "87654321"));
        assertThat(reading.evaluationDate()).isEqualTo(new EvaluationDate(LocalDateTime.of(2026, 9, 1, 0, 0)));
    }

    @Test
    void anAnswerThatIsNoJsonReadsNothing() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS)).andRespond(answering("I cannot read this document."));

        assertThat(fixture.reader.read(KEY)).isEqualTo(new ReadingOutcome(FieldSheetReading.nothingRead()));
    }

    @Test
    void aScanThatIsNoPdfReadsNothingWithoutAskingTheModel() {
        Fixture fixture = new Fixture("", "not a pdf".getBytes());

        assertThat(fixture.reader.read(KEY)).isEqualTo(new ReadingOutcome(FieldSheetReading.nothingRead()));
        fixture.server.verify();
    }

    @Test
    void aScanGoneFromTheStoreReadsNothing() {
        Fixture fixture = new Fixture("", null);

        assertThat(fixture.reader.read(KEY)).isEqualTo(new ReadingOutcome(FieldSheetReading.nothingRead()));
    }

    @Test
    void aModelOutOfReachIsAFailedAttempt() throws IOException {
        Fixture fixture = new Fixture("", pdf());
        fixture.server.expect(requestTo(COMPLETIONS)).andRespond(withServerError());

        assertThat(fixture.reader.read(KEY)).isEqualTo(ReadingOutcome.failure());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aStoreOutOfReachIsAFailedAttempt() {
        Fixture fixture = new Fixture("", new byte[0]);
        when(fixture.store.getObjectAsBytes(any(Consumer.class))).thenThrow(SdkClientException.create("unreachable"));

        assertThat(fixture.reader.read(KEY)).isEqualTo(ReadingOutcome.failure());
    }

    private static org.springframework.test.web.client.ResponseCreator answering(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        String body = """
            {"id": "chatcmpl-1", "object": "chat.completion", "model": "%s",
             "choices": [{"index": 0, "finish_reason": "stop", "message": {"role": "assistant", "content": "%s"}}],
             "usage": {"prompt_tokens": 1200, "completion_tokens": 80}}""".formatted(MODEL, escaped);
        return withSuccess(body, MediaType.APPLICATION_JSON);
    }

    /** A one-page PDF with some text on it, standing in for a scanned field sheet. */
    private static byte[] pdf() throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream text = new PDPageContentStream(document, page)) {
                text.beginText();
                text.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                text.newLineAtOffset(72, 700);
                text.showText("FICHA DE CAMPO - DNI 45123678");
                text.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    /** The reader under test, over a stubbed model and an object store holding {@code scan}, or nothing. */
    private static final class Fixture {

        private final MockRestServiceServer server;
        private final S3Client store;
        private final VisionModelFieldSheetReader reader;

        @SuppressWarnings("unchecked")
        private Fixture(String apiKey, byte[] scan) {
            RestClient.Builder builder = RestClient.builder();
            this.server = MockRestServiceServer.bindTo(builder).build();
            S3Client store = mock(S3Client.class);
            this.store = store;
            if (scan == null) {
                when(store.getObjectAsBytes(any(Consumer.class))).thenThrow(NoSuchKeyException.builder().build());
            } else {
                ResponseBytes<GetObjectResponse> bytes = ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), scan);
                when(store.getObjectAsBytes(any(Consumer.class))).thenReturn(bytes);
                when(store.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(bytes);
            }
            this.reader = new VisionModelFieldSheetReader(builder, store, "field-sheets", BASE_URL, apiKey, MODEL);
        }
    }
}
