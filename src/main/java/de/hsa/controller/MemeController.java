package de.hsa.controller;

import de.hsa.model.Meme;
import de.hsa.model.User;
import de.hsa.service.MemeService;
import de.hsa.service.TempImageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;


/*
 *   Controller that provides endpoints for the start page and meme-related actions
 */
@Controller
public class MemeController {
    private final MemeService memeService;
    private final TempImageService tempImageService;

    public MemeController(MemeService memeService, TempImageService tempImageService) {
        this.memeService = memeService;
        this.tempImageService = tempImageService;
    }

    /*
     * Show start page
     *
     * Gets all memes from the database and adds them to the model
     * The model is then used in the template to display the memes
     */
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("memes", memeService.searchMemes(""));
        return "index";
    }

    /*
     * Show create page
     */
    @GetMapping("/create")
    public String showCreate(Model model) {
        model.addAttribute("step", 1);
        return "create";
    }

    /*
     * Handles image upload request
     *
     * Receives the uploaded image file and stores it temporarily
     * Returns the create page with the imageId and step 2
     */
    @PostMapping("/create/upload")
    public String uploadImage(@RequestParam("imageFile") MultipartFile file, Model model) throws IOException {
        // Store the image temporarily and get the imageId
        String imageId = tempImageService.storeTempImage(file);

        model.addAttribute("step", 2);
        model.addAttribute("imageId", imageId);
        return "create";
    }

    /*
     * Handles image upload request from URL
     *
     * Receives the image URL and stores it temporarily
     * Returns the create page with the imageId and step 2
     */
    @PostMapping("/create/upload-url")
    public String uploadImageUrl(@RequestParam("imageUrl") String imageUrl, Model model) throws IOException {
        // Store the image temporarily and get the imageId
        String imageId = tempImageService.storeTempImageFromUrl(imageUrl);

        model.addAttribute("step", 2);
        model.addAttribute("imageId", imageId);
        return "create";
    }

    /*
     * Handles meme creation request
     *
     * Receives the imageId, title, overlayText and saves the meme
     * Returns the start page
     */
    @PostMapping("/create/finish")
    public String createMeme(@RequestParam("imageId") String imageId,
                             @RequestParam("title") String title,
                             @RequestParam("overlayText") String overlayText,
                             HttpSession session) throws IOException {
        User user = (User) session.getAttribute("user");
        memeService.saveMeme(title, imageId, overlayText, user);
        return "redirect:/";
    }

    /*
     * Handles search request
     *
     * Receives the search query, then searches the db for the query
     * Finally adds the memes to the model
     * Returns the start page with the memes
     */
    @GetMapping("/search")
    public String search(@RequestParam String query, Model model) {
        // FIX (XSS, Folie 126/129 "Output Encoding"): Kein manuelles htmlEscape mehr hier.
        // Die Reflektion erfolgt in der View ueber Thymeleaf (th:text), das kontextgerecht und
        // automatisch escaped. Doppeltes Escapen wuerde Suchbegriffe verfaelschen ("<" -> "&lt;").
        model.addAttribute("searchQuery", query); // Add query to model for reflection (View escaped)
        List<Meme> memes = memeService.searchMemes(query);
        model.addAttribute("memes", memes);
        return "index";
    }

    /*
     * Handles image download request
     *
     * Receives the file name, finds the file in the uploads folder
     * Then sets the response headers and returns the file as an octet stream
     */
    @GetMapping("/memes/download")
    public void downloadFile(@RequestParam String file, HttpServletResponse response) throws IOException {
        // Decode the file name to handle URL encoding
        String decodedPath = URLDecoder.decode(file, StandardCharsets.UTF_8);

        // FIX (Path Traversal, Folie 150/151/152): Meta-Zeichen (./\, "..") ablehnen und den
        // aufgeloesten Pfad kanonisieren + gegen das uploads-Verzeichnis pruefen. Damit sind
        // "../"-Ausbrueche (auch ueber Encoding) und absolute Pfade ausgeschlossen.
        Path uploadsDir = Paths.get("uploads").toAbsolutePath().normalize();
        Path target = uploadsDir.resolve(decodedPath).normalize();

        boolean invalidName = decodedPath.contains("/") || decodedPath.contains("\\") || decodedPath.contains("..");
        if (invalidName || !target.startsWith(uploadsDir) || !Files.isRegularFile(target)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found");
            return;
        }

        // Set response headers
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + target.getFileName().toString() + "\"");

        // Send file as response
        Files.copy(target, response.getOutputStream());
    }

    /*
     * Handles image view request
     *
     * Receives the image id, then finds the meme in the db
     * Finally returns the image as an octet stream
     */
    @GetMapping("/memes/{id}")
    public void serveImage(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Meme meme = memeService.getMeme(id);
        if (meme == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Image not found");
            return;
        }

        File file = new File("uploads" + File.separator + meme.getOriginalFilename());
        if (!file.exists()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Image file not found");
            return;
        }

        // Set proper content type for images
        String contentType = Files.probeContentType(file.toPath());
        response.setContentType(contentType != null ? contentType : "image/jpeg");

        Files.copy(file.toPath(), response.getOutputStream());
    }

}
