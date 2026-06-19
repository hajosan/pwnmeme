package de.hsa.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/*
 * Service that provides methods to store and retrieve temporary image files
 * Used during meme creation process to store the uploaded image temporarily
 *
 * A Service usually sits between a Controller and a Repository.
 *
 * Controller
 *    |
 *    V
 * Service
 *    |
 *    V
 * Repository
 */

@Service
public class TempImageService {
    private static final String TEMP_DIR = System.getProperty("user.dir") + File.separator + "temp" + File.separator;
    private final Map<String, String> tempFiles = new HashMap<>();

    public TempImageService() {
        // Clean temp directory on startup
        cleanTempDir();
    }

    /*
     * Stores a temporary image file
     *
     * Saves the file to the temp directory with a UUID as name
     * Returns the UUID
     */
    public String storeTempImage(MultipartFile file) throws IOException {
        // Generate a UUID for the image file name
        String imageId = UUID.randomUUID().toString();
        String filepath = TEMP_DIR + imageId;

        // Save the file with UUID as name
        Files.write(new File(filepath).toPath(), file.getBytes());

        // Store the mapping
        tempFiles.put(imageId, filepath);

        return imageId;
    }

    /*
     * Stores a temporary image file from a URL
     *
     * Downloads the file from the URL and saves it to the temp directory with a UUID as name
     * Returns the UUID
     */
    public String storeTempImageFromUrl(String imageUrl) throws IOException {
        // FIX (SSRF, Folie 144/145): URL gegen eine Allowlist pruefen (nur http/https) und
        // Anfragen an interne Ziele (Loopback/privat/Link-Local) ablehnen. Damit sind file://,
        // ftp:// sowie Zugriffe auf localhost/Intranet/Cloud-Metadata ausgeschlossen.
        URL url = validateUrl(imageUrl);

        // Generate a UUID for the image file name
        String imageId = UUID.randomUUID().toString();
        String filepath = TEMP_DIR + imageId;

        // Download the file
        Files.copy(url.openStream(), Paths.get(filepath), StandardCopyOption.REPLACE_EXISTING);

        // Store the mapping
        tempFiles.put(imageId, filepath);

        return imageId;
    }

    /*
     * FIX (SSRF, Folie 144): Protokoll-Allowlist (nur http/https) und Blockieren interner Adressen
     * anhand der aufgeloesten IP (Loopback, Any-Local, Link-Local, Site-Local/privat, Multicast).
     */
    private URL validateUrl(String imageUrl) throws IOException {
        URL url;
        try {
            url = new URL(imageUrl);
        } catch (MalformedURLException e) {
            throw new IOException("Invalid URL");
        }

        String protocol = url.getProtocol() == null ? "" : url.getProtocol().toLowerCase();
        if (!protocol.equals("http") && !protocol.equals("https")) {
            throw new IOException("Only http/https URLs are allowed");
        }

        String host = url.getHost();
        if (host == null || host.isEmpty()) {
            throw new IOException("Invalid host");
        }

        try {
            for (InetAddress addr : InetAddress.getAllByName(host)) {
                if (addr.isLoopbackAddress() || addr.isAnyLocalAddress()
                        || addr.isLinkLocalAddress() || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    throw new IOException("Access to internal addresses is not allowed");
                }
            }
        } catch (UnknownHostException e) {
            throw new IOException("Host could not be resolved");
        }

        return url;
    }

    /*
     * Returns the temporary image file
     */
    public File getTempImage(String imageId) {
        String filepath = tempFiles.get(imageId);
        return filepath != null ? new File(filepath) : null;
    }

    /*
     * Cleans the temp directory
     */
    private void cleanTempDir() {
        File tempDir = new File(TEMP_DIR);
        if (tempDir.exists()) {
            // Clear temp dir upon startup
            for (File f : Objects.requireNonNull(tempDir.listFiles())) {
                f.delete();
            }
        } else {
            // Create temp dir if it doesn't exist
            tempDir.mkdirs();
        }
    }
}
