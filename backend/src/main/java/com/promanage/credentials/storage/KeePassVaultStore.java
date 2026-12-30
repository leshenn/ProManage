package com.promanage.credentials.storage;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.util.Arrays;
import java.nio.file.NoSuchFileException;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

import org.linguafranca.pwdb.format.KdbxCredentials;
import org.linguafranca.pwdb.format.KdbxStreamFormat;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Manages the storage and retrieval of the local
 * encrypted KeePass credential database.
 */
@Component
public class KeePassVaultStore {

    private final Path vaultPath;

    public KeePassVaultStore(
            @Value("${promanage.storage.vault-path}") String vaultPath
    ) {
        this.vaultPath = Path.of(vaultPath)
                .toAbsolutePath()
                .normalize();
    }

    /**
     * Checks whether a regular file exists at the configured vault location.
     */
    public boolean vaultExists() {
        return Files.isRegularFile(vaultPath);
    }

    /**
     * Creates a new encrypted KeePass vault without replacing
     * an existing file.
     *
     * @param masterPassword the password used to encrypt the vault
     * @throws IOException if the vault cannot be created
     * @throws IllegalArgumentException if the password is missing or blank
     */
    public void createVault(char[] masterPassword) throws IOException {

        // Validate the supplied master password.
        validateMasterPassword(masterPassword);

        // Protect existing files, directories and symbolic links.
        if (Files.exists(vaultPath, LinkOption.NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException(
                    "The credential vault location is already occupied."
            );
        }

        // Automatically prepare the local storage directory.
        createVaultDirectory();

        // Prepare the password for the KeePass library.
        byte[] passwordBytes = encodePassword(masterPassword);

        Path temporaryVault = null;

        try {
            // Write to a temporary file before publishing the vault.
            temporaryVault = Files.createTempFile(
                    vaultPath.getParent(),
                    "promanage-",
                    ".tmp"
            );

            // Create a new empty KeePass database.
            KdbxDatabase database = new KdbxDatabase();

            database.setName("ProManage Credentials");

            // Write the encrypted database to the temporary file.
            writeVault(temporaryVault, passwordBytes, database);

            // Publish the completed vault without overwriting an existing file.
            Files.createLink(vaultPath, temporaryVault);

        } finally {

            // Clear the temporary password bytes.
            Arrays.fill(passwordBytes, (byte) 0);

            // Remove the temporary filename.
            if (temporaryVault != null) {
                Files.deleteIfExists(temporaryVault);
            }
        }
    }

    /**
     * Opens an existing KeePass vault using the supplied master password.
     *
     * @param masterPassword the password used to unlock the vault
     * @return the unlocked KeePass database
     * @throws IOException if the vault cannot be read
     * @throws IllegalArgumentException if the password is missing or blank
     * @throws NoSuchFileException if the vault file cannot be found
     */
    public KdbxDatabase openVault(char[] masterPassword) throws IOException {

        // Validate the supplied master password.
        validateMasterPassword(masterPassword);

        // Ensure a vault exists before attempting to open it.
        if (!vaultExists()) {
            throw new NoSuchFileException(
                    vaultPath.toString()
            );
        }

        // Convert the password into UTF-8 encoded bytes.
        byte[] passwordBytes = encodePassword(masterPassword);

        try (var input = Files.newInputStream(vaultPath)) {

            KdbxCredentials credentials = new KdbxCredentials(
                    passwordBytes
            );

            return KdbxDatabase.load(credentials, input);

        } finally {

            // Clear temporary password bytes after the unlock attempt.
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }

    /**
     * Applies changes to an existing KeePass vault and saves
     * the updated database using a temporary file.
     *
     * @param masterPassword the password used to unlock the vault
     * @param edit the changes to apply to the database
     * @throws IOException if the vault cannot be read or saved
     */
    public synchronized void saveVault(
            char[] masterPassword,
            Consumer<KdbxDatabase> edit
    ) throws IOException {

        // Prevent replacing a symbolic link.
        if (Files.isSymbolicLink(vaultPath)) {
            throw new IOException(
                    "Cannot replace a symbolic link with a vault."
            );
        }

        // Open the existing vault and verify the master password.
        KdbxDatabase database = openVault(masterPassword);

        // Apply the requested changes to the database.
        edit.accept(database);

        // Prepare the password for encryption.
        byte[] passwordBytes = encodePassword(masterPassword);

        Path temporaryVault = null;

        try {
            // Create a temporary file in the vault directory.
            temporaryVault = Files.createTempFile(
                    vaultPath.getParent(),
                    "promanage-",
                    ".tmp"
            );

            // Save the updated database to the temporary file.
            writeVault(temporaryVault, passwordBytes, database);

            // Verify that the updated vault can be opened.
            try (var input = Files.newInputStream(temporaryVault)) {

                KdbxCredentials credentials = new KdbxCredentials(
                        passwordBytes
                );

                KdbxDatabase.load(credentials, input);
            }

            // Replace the original vault with the verified vault.
            Files.move(
                    temporaryVault,
                    vaultPath,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } finally {

            // Clear temporary password bytes.
            Arrays.fill(passwordBytes, (byte) 0);

            // Remove any remaining temporary file.
            if (temporaryVault != null) {
                Files.deleteIfExists(temporaryVault);
            }
        }
    }

    /**
     * Creates any missing directories required for vault storage.
     */
    private void createVaultDirectory() throws IOException {
        Files.createDirectories(vaultPath.getParent());
    }

    /**
     * Rejects missing or blank master passwords.
     */
    private void validateMasterPassword(char[] masterPassword) {

        if (masterPassword == null || masterPassword.length == 0) {
            throw new IllegalArgumentException(
                    "A master password is required."
            );
        }

        for (char character : masterPassword) {
            if (!Character.isWhitespace(character)) {
                return;
            }
        }

        throw new IllegalArgumentException(
                "The master password cannot contain only whitespace."
        );
    }

    /**
     * Encodes the supplied password as UTF-8 bytes.
     */
    private byte[] encodePassword(char[] masterPassword) {

        ByteBuffer buffer = UTF_8.encode(
                CharBuffer.wrap(masterPassword)
        );

        byte[] passwordBytes = new byte[buffer.remaining()];

        try {
            buffer.get(passwordBytes);

            return passwordBytes;
        } finally {
            if (buffer.hasArray()) {
                Arrays.fill(buffer.array(), (byte) 0);
            }
        }
    }



    /**
     * Writes an encrypted KeePass database to the supplied destination.
     */
    private void writeVault(
            Path destination,
            byte[] passwordBytes,
            KdbxDatabase database
    ) throws IOException {

        KdbxCredentials credentials = new KdbxCredentials(
                passwordBytes
        );

        KdbxStreamFormat format = new KdbxStreamFormat(
                KdbxStreamFormat.Version.KDBX4
        );

        try (var output = Files.newOutputStream(destination)) {
            database.save(format, credentials, output);
        }
    }
}