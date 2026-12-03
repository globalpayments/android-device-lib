package com.globalpayments.library.authentication.certificates;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * AES-GCM encrypted certificate and exportable PKCS#8 key storage; AES key stays in AndroidKeyStore.
 */
public final class AndroidCertificateStore {
    private static final String ALIAS = "gp_ma_certificate_storage_v2";
    private static final byte[] MAGIC = {'G', 'P', 'M', 'A', 3};
    private static final int MAX_BUNDLE = 512 * 1024;
    private static final int MAX_KEY = 8192;
    private static final int MAX_FILE = MAX_BUNDLE + MAX_KEY + 128;
    private final File directory;

    public AndroidCertificateStore(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context required");
        }
        directory = new File(context.getApplicationContext().getNoBackupFilesDir(), "gp_ma_v2");
    }

    /**
     * Call only after validating the certificate chain and proving it matches the private key.
     */
    public synchronized void save(String identity, byte[] validatedBundle, byte[] pkcs8PrivateKey) throws Exception {
        File destination = file(identity);
        if (validatedBundle == null || validatedBundle.length == 0 || validatedBundle.length > MAX_BUNDLE
                || pkcs8PrivateKey == null || pkcs8PrivateKey.length == 0 || pkcs8PrivateKey.length > MAX_KEY) {
            throw new IllegalArgumentException("Invalid certificate material");
        }
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Cannot create credential directory");
        }

        byte[] plaintext = new byte[
                Integer.BYTES
                        + validatedBundle.length
                        + Integer.BYTES
                        + pkcs8PrivateKey.length
                ];

        ByteBuffer payload = ByteBuffer.wrap(plaintext);

        payload.putInt(validatedBundle.length);
        payload.put(validatedBundle);

        payload.putInt(pkcs8PrivateKey.length);
        payload.put(pkcs8PrivateKey);

        byte[] iv;
        byte[] ciphertext;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            // AndroidKeyStore GCM keys normally require randomized encryption.
            // Never supply an IV for ENCRYPT_MODE: the provider generates one.
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey());
            iv = cipher.getIV();
            if (iv == null || iv.length != 12) {
                throw new java.security.GeneralSecurityException("Unexpected AES-GCM IV length");
            }
            cipher.updateAAD(MAGIC);
            cipher.updateAAD(identity.getBytes(StandardCharsets.UTF_8));
            ciphertext = cipher.doFinal(plaintext);
        } finally {
            Arrays.fill(plaintext, (byte)0);
        }
        File temporary = File.createTempFile("cert_", ".tmp", directory);
        boolean committed = false;
        try {
            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(MAGIC);
                output.write(iv);
                output.write(ciphertext);
                output.getFD().sync();
            }

            if (!temporary.renameTo(destination)) {
                throw new IOException("Atomic credential replacement failed");
            }
            committed = true;
        } finally {
            Arrays.fill(ciphertext, (byte)0);
            if (!committed) {
                temporary.delete();
            }
        }
    }

    /**
     * Must erase the returned PKCS#8 byte array immediately after use.
     */
    public synchronized StoredMaterial load(String identity) throws Exception {
        File destination = file(identity);
        if (!destination.exists()) {
            return null;
        }

        if (destination.length() < MAGIC.length + 12 + 16 || destination.length() > MAX_FILE) {
            throw new IOException("Invalid credential file length");
        }

        byte[] stored = new byte[(int)destination.length()];
        try (DataInputStream input = new DataInputStream(new FileInputStream(destination))) {
            input.readFully(stored);
        }

        for (int i = 0; i < MAGIC.length; i++) {
            if (stored[i] != MAGIC[i]) {
                throw new IOException("Unsupported credential file version");
            }
        }

        byte[] iv = Arrays.copyOfRange(stored, MAGIC.length, MAGIC.length + 12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, encryptionKey(), new GCMParameterSpec(128, iv));
        cipher.updateAAD(MAGIC);
        cipher.updateAAD(identity.getBytes(StandardCharsets.UTF_8));
        byte[] plain;
        try {
            plain = cipher.doFinal(stored, MAGIC.length + 12, stored.length - MAGIC.length - 12);
        } finally {
            Arrays.fill(stored, (byte)0);
            Arrays.fill(iv, (byte)0);
        }

        try (DataInputStream input = new DataInputStream(new java.io.ByteArrayInputStream(plain))) {
            int bundleLength = input.readInt();
            if (bundleLength <= 0 || bundleLength > MAX_BUNDLE || bundleLength > input.available() - 4) {
                throw new IOException("Invalid certificate bundle length");
            }

            byte[] bundle = new byte[bundleLength];
            input.readFully(bundle);
            int keyLength = input.readInt();
            if (keyLength <= 0 || keyLength > MAX_KEY || keyLength != input.available()) {
                throw new IOException("Invalid PKCS#8 key length");
            }

            byte[] key = new byte[keyLength];
            input.readFully(key);
            return new StoredMaterial(bundle, key);
        } finally {
            Arrays.fill(plain, (byte)0);
        }
    }

    public synchronized void delete(String identity) throws IOException {
        File destination = file(identity);
        if (destination.exists() && !destination.delete()) {
            throw new IOException("Cannot delete credential");
        }
    }

    public static final class StoredMaterial implements AutoCloseable {
        private byte[] bundle;
        private byte[] privateKeyPkcs8;

        private StoredMaterial(byte[] bundle, byte[] key) {
            this.bundle = bundle;
            this.privateKeyPkcs8 = key;
        }

        public byte[] copyBundle() {
            ensureOpen();
            return bundle.clone();
        }

        public byte[] copyPrivateKeyPkcs8() {
            ensureOpen();
            return privateKeyPkcs8.clone();
        }

        private void ensureOpen() {
            if (bundle == null) {
                throw new IllegalStateException("Material closed");
            }
        }

        @Override
        public void close() {
            if (bundle != null) {
                Arrays.fill(bundle, (byte)0);
            }

            if (privateKeyPkcs8 != null) {
                Arrays.fill(privateKeyPkcs8, (byte)0);
            }
            bundle = null;
            privateKeyPkcs8 = null;
        }
    }

    private File file(String identity) {
        DeviceCertificateKey.validateIdentity(identity);
        return new File(directory, "cert_" + identity + ".bin");
    }

    private static synchronized SecretKey encryptionKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        KeyStore.Entry existing = store.getEntry(ALIAS, null);
        if (existing instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry)existing).getSecretKey();
        }

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return generator.generateKey();
    }
}
