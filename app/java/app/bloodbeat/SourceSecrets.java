package app.bloodbeat;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;

import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.UnrecoverableKeyException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** The two source settings as one authenticated snapshot, protected by a non-exportable, per-install key. */
final class SourceSecrets {
    private static final String STORE = "AndroidKeyStore", ALIAS = "bloodbeat.sources.v1";
    private static final String MODE = "AES/GCM/NoPadding";
    private static final int VERSION = 1, IV_BYTES = 12, TAG_BITS = 128;

    private SourceSecrets() {}

    static File file(Context app) { return new File(app.getFilesDir(), "sources.enc"); }

    static String read(Context app) throws IOException, GeneralSecurityException {
        byte[] sealed = Files.readAllBytes(file(app).toPath());
        if (sealed.length < 1 + IV_BYTES + TAG_BITS / 8 || sealed[0] != VERSION) throw new IOException();
        SecretKey key = key(store());
        if (key == null) throw new GeneralSecurityException();
        Cipher cipher = Cipher.getInstance(MODE);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, sealed, 1, IV_BYTES));
        return new String(cipher.doFinal(sealed, 1 + IV_BYTES, sealed.length - 1 - IV_BYTES), StandardCharsets.UTF_8);
    }

    static void write(Context app, String sources, boolean canReplaceKey) throws IOException, GeneralSecurityException {
        KeyStore store = store();
        Cipher cipher = Cipher.getInstance(MODE);
        try {
            SecretKey key = key(store);
            cipher.init(Cipher.ENCRYPT_MODE, key == null ? generate() : key);
        } catch (KeyPermanentlyInvalidatedException | UnrecoverableKeyException e) {
            // Do not discard a key that this process has been able to use.
            if (!canReplaceKey) throw e;
            store.deleteEntry(ALIAS);
            cipher.init(Cipher.ENCRYPT_MODE, generate());
        }
        byte[] iv = cipher.getIV();
        if (iv.length != IV_BYTES) throw new GeneralSecurityException();
        byte[] sealed = cipher.doFinal(sources.getBytes(StandardCharsets.UTF_8));
        Kept.replace(file(app), ByteBuffer.allocate(1 + IV_BYTES + sealed.length).put((byte) VERSION).put(iv).put(sealed).array());
        // The encrypted rename must survive a power loss before the legacy plaintext can be replaced.
        try {
            FileDescriptor dir = Os.open(app.getFilesDir().getPath(), OsConstants.O_RDONLY, 0);
            try { Os.fsync(dir); }
            finally { Os.close(dir); }
        } catch (ErrnoException e) {
            throw new IOException();
        }
    }

    private static KeyStore store() throws IOException, GeneralSecurityException {
        KeyStore store = KeyStore.getInstance(STORE);
        store.load(null);
        return store;
    }

    private static SecretKey key(KeyStore store) throws GeneralSecurityException {
        return (SecretKey) store.getKey(ALIAS, null);
    }

    private static SecretKey generate() throws GeneralSecurityException {
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE);
        generator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return generator.generateKey();
    }
}
