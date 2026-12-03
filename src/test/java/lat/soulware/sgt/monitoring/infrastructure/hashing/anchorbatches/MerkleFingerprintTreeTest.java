package lat.soulware.sgt.monitoring.infrastructure.hashing.anchorbatches;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.Test;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;

/** Rebuilds each root by hand, as anyone verifying a batch outside sgt would. */
class MerkleFingerprintTreeTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final ScanFingerprint FIRST = new ScanFingerprint("01".repeat(32));
    private static final ScanFingerprint SECOND = new ScanFingerprint("02".repeat(32));
    private static final ScanFingerprint THIRD = new ScanFingerprint("03".repeat(32));

    private final MerkleFingerprintTree tree = new MerkleFingerprintTree();

    @Test
    void aSingleFingerprintIsItsOwnLeaf() {
        assertEquals(HEX.formatHex(leaf(FIRST)), this.tree.rootOf(List.of(FIRST)).value());
    }

    @Test
    void twoFingerprintsArePaired() {
        byte[] expected = node(leaf(FIRST), leaf(SECOND));

        assertEquals(HEX.formatHex(expected), this.tree.rootOf(List.of(FIRST, SECOND)).value());
    }

    @Test
    void theLastOfAnOddLevelMovesUpUnpaired() {
        byte[] expected = node(node(leaf(FIRST), leaf(SECOND)), leaf(THIRD));

        assertEquals(HEX.formatHex(expected), this.tree.rootOf(List.of(FIRST, SECOND, THIRD)).value());
    }

    @Test
    void reorderingTheBatchChangesTheRoot() {
        assertNotEquals(this.tree.rootOf(List.of(FIRST, SECOND)), this.tree.rootOf(List.of(SECOND, FIRST)));
    }

    @Test
    void repeatingTheOddFingerprintChangesTheRoot() {
        assertNotEquals(
            this.tree.rootOf(List.of(FIRST, SECOND, THIRD)),
            this.tree.rootOf(List.of(FIRST, SECOND, THIRD, THIRD))
        );
    }

    private static byte[] leaf(ScanFingerprint fingerprint) {
        return sha256(new byte[] {0x00}, HEX.parseHex(fingerprint.value()));
    }

    private static byte[] node(byte[] left, byte[] right) {
        return sha256(new byte[] {0x01}, left, right);
    }

    private static byte[] sha256(byte[]... parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (byte[] part : parts) {
                digest.update(part);
            }
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
