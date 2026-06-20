package de.hsa.service;

import de.hsa.model.Meme;
import de.hsa.model.User;
import de.hsa.repository.MemeRepository;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/*
 * Service that provides methods for managing memes.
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
public class MemeService {

    private static final String UPLOADS_FOLDER_NAME = "uploads";
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + File.separator + UPLOADS_FOLDER_NAME + File.separator;
    private static final String RELATIVE_PATH = UPLOADS_FOLDER_NAME + File.separator;

    private final MemeRepository memeRepository;
    private final TempImageService tempImageService;

    public MemeService(MemeRepository memeRepository, TempImageService tempImageService) {
        this.memeRepository = memeRepository;
        this.tempImageService = tempImageService;
    }

    /*
     * Adds overlay text to an image using ImageMagick.
     */
    private void addOverlayText(String imagePath, String overlayText) throws IOException {

        // FIX (Command Injection, Folie 113/114): Kein Shell-Aufruf (bash -c / cmd /c) mehr.
        // ImageMagick wird mit einer Argument-Liste ueber ProcessBuilder gestartet; der Overlay-Text
        // ist genau EIN Argument und wird nicht von einer Shell interpretiert -> Befehls-Injektion
        // ausgeschlossen (die Folie lehrt Escaping; "keine Shell" ist die robustere Variante).
        // Zusaetzlich (Folie 113, "Strenge Eingabevalidierung / Sanitization"): ImageMagick deutet
        // ein fuehrendes '@' im Text-Argument als "Text aus Datei lesen" (z. B. @/etc/passwd). Der
        // Overlay-Text wird daher bereinigt, damit er immer literal gezeichnet wird.
        List<String> cmd = new ArrayList<>();
        if (isWindows()) {
            cmd.add("magick");
            cmd.add("convert");
        } else {
            cmd.add("convert");
        }
        cmd.add(imagePath);
        cmd.add("-resize"); cmd.add("600x");
        cmd.add("-quality"); cmd.add("90");
        cmd.add("-gravity"); cmd.add("North");
        cmd.add("-pointsize"); cmd.add("52");
        cmd.add("-weight"); cmd.add("Bold");
        cmd.add("-fill"); cmd.add("white");
        cmd.add("-stroke"); cmd.add("black");
        cmd.add("-strokewidth"); cmd.add("3");
        cmd.add("-annotate"); cmd.add("+0+20"); cmd.add(sanitizeOverlayText(overlayText));
        cmd.add(imagePath);

        Process process = new ProcessBuilder(cmd).start();

        try {
            process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Failed to add overlay text", e);
        }
    }

    /*
     * Saves a meme to the database.
     *
     * It gets image from the temp directory
     * Then it genererates a UUID for the permanent storage
     * Then it moves the file from the temp directory to the uploads directory
     * Then it stores the meme in the database
     */
    public void saveMeme(String title, String imageId, String overlayText, User creator) throws IOException {
        // Get temp file
        File tempFile = tempImageService.getTempImage(imageId);
        if (tempFile == null) {
            throw new IOException("Temp image not found");
        }

        // Create uploads directory if it doesn't exist
        File uploadDir = new File(UPLOAD_DIR);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }

        // Generate UUID for permanent storage
        String uuid = UUID.randomUUID().toString();
        File dest = Paths.get(UPLOAD_DIR).resolve(uuid).toFile();

        // Move file from temp to uploads directory
        Files.write(dest.toPath(), Files.readAllBytes(tempFile.toPath()));

        // Add overlay text using ImageMagick (vulnerable to command injection)
        addOverlayText(dest.getAbsolutePath(), overlayText);

        // Create new meme object and save it to the database
        Meme meme = new Meme();
        meme.setTitle(title);
        meme.setImagePath(RELATIVE_PATH + uuid);
        meme.setOverlayText(overlayText);
        meme.setCreator(creator);
        meme.setOriginalFilename(uuid);  // Store UUID as filename

        memeRepository.save(meme);
    }

    /*
     * Searches the database for memes with the given search term.
     */
    public List<Meme> searchMemes(String searchTerm) {
        return memeRepository.searchMemes(searchTerm);
    }

    /*
     * Gets a meme by its ID.
     */
    public Meme getMeme(Long id) {
        return memeRepository.findById(id).orElse(null);
    }

    /*
     * Deletes a meme by its ID.
     *
     * It first gets the meme to get its file path
     * Then it deletes the actual image file
     * Then it deletes the meme from the database
     */
    public void deleteMeme(Long memeId) {
        // Get the meme first to get its file path
        Optional<Meme> meme = memeRepository.findById(memeId);

        // If meme is not found, return
        if (meme.isEmpty()) {
            return;
        }

        // Delete the actual image file
        String absolutePath = Paths.get(System.getProperty("user.dir"), meme.get().getImagePath()).toString();
        File imageFile = new File(absolutePath);
        if (imageFile.exists()) {
            boolean deleted = imageFile.delete();
            if (!deleted) {
                System.err.println("Warning: Failed to delete image file: " + absolutePath);
            }
        } else {
            System.err.println("Warning: Image file not found: " + absolutePath);
        }

        // Delete from database
        memeRepository.deleteById(memeId);
    }

    /*
     * Gets all memes from the database.
     */
    public List<Meme> getAllMemes() {
        return memeRepository.findAll();
    }

    /*
     * Gets all memes created by a specific user.
     */
    public List<Meme> getMemesByCreator(User creator) {
        return memeRepository.findByCreator(creator);
    }

    /*
     * FIX (Command Injection, Folie 113): Bereinigt den Overlay-Text vor der Uebergabe an ImageMagick.
     * - Entfernt fuehrende '@', damit ImageMagick den Text nicht als Dateipfad interpretiert
     *   (@datei = "Text aus Datei lesen", sonst lesbar z. B. @/etc/passwd).
     * - Ersetzt ASCII-Steuerzeichen durch Leerzeichen.
     */
    private String sanitizeOverlayText(String overlayText) {
        if (overlayText == null) {
            return "";
        }
        String cleaned = overlayText.replaceAll("\\p{Cntrl}", " ");
        while (cleaned.startsWith("@")) {
            cleaned = cleaned.substring(1);
        }
        return cleaned;
    }

    /*
     * Helper method to check if the current user is the creator of the meme.
     */
    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

}
