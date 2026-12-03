package lat.soulware.sgt.monitoring.infrastructure.hashing.anchorbatches;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import org.springframework.stereotype.Component;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.services.FingerprintTree;

/**
 * A SHA-256 Merkle tree built as Certificate Transparency builds its own (RFC 6962): a leaf hashes
 * {@code 0x00} and the fingerprint's 32 bytes, an inner node hashes {@code 0x01} and its two children,
 * and the last node of an odd level moves up unpaired. The prefixes keep a leaf from passing for an
 * inner node, and moving the odd node up instead of pairing it with itself keeps two different
 * batches from sharing a root.
 *
 * <p>Anyone holding a batch's fingerprints in order rebuilds its root with these rules and nothing
 * from sgt.
 */
@Component
public class MerkleFingerprintTree implements FingerprintTree {

    private static final byte LEAF = 0x00;
    private static final byte NODE = 0x01;

    @Override
    public FingerprintRoot rootOf(List<ScanFingerprint> fingerprints) {
        if (fingerprints.isEmpty()) {
            throw new IllegalArgumentException("A tree needs at least one fingerprint");
        }
        HexFormat hex = HexFormat.of();
        List<byte[]> level = new ArrayList<>();
        for (ScanFingerprint fingerprint : fingerprints) {
            level.add(hash(LEAF, hex.parseHex(fingerprint.value())));
        }
        while (level.size() > 1) {
            List<byte[]> parents = new ArrayList<>();
            for (int left = 0; left < level.size(); left += 2) {
                boolean isUnpaired = left + 1 == level.size();
                parents.add(isUnpaired ? level.get(left) : hash(NODE, level.get(left), level.get(left + 1)));
            }
            level = parents;
        }

        return new FingerprintRoot(hex.formatHex(level.getFirst()));
    }

    private static byte[] hash(byte prefix, byte[]... parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(prefix);
            for (byte[] part : parts) {
                digest.update(part);
            }
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JDK provides SHA-256", e);
        }
    }
}
