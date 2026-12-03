package lat.soulware.sgt.monitoring.infrastructure.clients.objectstore;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lat.soulware.sgt.monitoring.domain.model.exceptions.ScanNotUploadedException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetScan;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.services.ScanStore;
import lat.soulware.sgt.shared.infrastructure.exceptions.InfrastructureException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/**
 * Checks scanned PDFs in the object store by reading each object's metadata, and fingerprints them
 * by streaming their bytes through SHA-256, so a PDF is never held in memory whole.
 */
@Component
public class ObjectStoreScanStore implements ScanStore {

    private static final String SHA_256 = "SHA-256";

    private final S3Client client;
    private final String bucket;

    public ObjectStoreScanStore(S3Client client, @Value("${monitoring.scans.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public FieldSheetScan inspect(ScanKey key) {
        try {
            HeadObjectResponse object = this.client.headObject(request -> request
                .bucket(this.bucket)
                .key(key.value())
            );

            return new FieldSheetScan(key, object.contentLength());
        } catch (NoSuchKeyException e) {
            throw new ScanNotUploadedException(key);
        } catch (SdkException e) {
            throw new InfrastructureException("Inspecting scan %s failed".formatted(key.value()), e);
        }
    }

    @Override
    public ScanFingerprint fingerprint(ScanKey key) {
        try (InputStream scan = this.client.getObject(request -> request
            .bucket(this.bucket)
            .key(key.value())
        )) {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            byte[] chunk = new byte[8192];
            for (int read = scan.read(chunk); read != -1; read = scan.read(chunk)) {
                digest.update(chunk, 0, read);
            }

            return new ScanFingerprint(HexFormat.of().formatHex(digest.digest()));
        } catch (NoSuchKeyException e) {
            throw new ScanNotUploadedException(key);
        } catch (SdkException | IOException e) {
            throw new InfrastructureException("Fingerprinting scan %s failed".formatted(key.value()), e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JDK provides SHA-256", e);
        }
    }
}
