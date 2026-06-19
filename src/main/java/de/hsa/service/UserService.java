package de.hsa.service;

import com.password4j.Password;
import de.hsa.model.Meme;
import de.hsa.model.User;
import de.hsa.repository.MemeRepository;
import de.hsa.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/*
 * Service that provides methods for managing users.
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
public class UserService {

    private final UserRepository userRepository;
    private final MemeRepository memeRepository;
    private final MemeService memeService;

    public UserService(UserRepository userRepository, MemeRepository memeRepository, MemeService memeService) {
        this.userRepository = userRepository;
        this.memeRepository = memeRepository;
        this.memeService = memeService;
    }

    /*
     * Registers a new user
     *
     * Creates a new user with the given username and password
     * and saves it to the database
     */
    public void registerUser(String username, String password) {

        // Check if user already exists
       if(userRepository.findByUsername(username) != null) {
           return;
       }

        // Create new User object
        User user = new User();
        user.setUsername(username);
        user.setPassword(hashPasswordWBcrypt(password));
        user.setRole("USER");

        // Save user to database
        userRepository.save(user);
    }

    /*
     * Logs in a user
     *
     * Checks if a user with the given username and password exists
     * If user exists, returns the user
     */
    public User login(String username, String password) {
        User user = userRepository.findByUsername(username);
        if (user != null && verifyPassword(password, user.getPassword())) {
            return user;
        }
        return null;
    }

    /*
     * Makes a user an admin
     *
     * Changes the role of the user with the given id to "ADMIN"
     */
    public void makeAdmin(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setRole("ADMIN");
        userRepository.save(user);
    }

    /*
     * Deletes a user with the given id
     */
    public void deleteUser(Long userId) {
        // First get user
        Optional<User> optionalUser = userRepository.findById(userId);

        // If user exists
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();

            // Delete all memes created by this user
            List<Meme> userMemes = memeRepository.findByCreator(user);
            for (Meme meme : userMemes) {
                memeService.deleteMeme(meme.getId());
            }

            // Now we can safely delete the user
            userRepository.deleteById(userId);
        }
    }

    /*
     * Returns all users
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /*
     * Hashes the given password
     */
    private String hashPasswordWBcrypt(String password) {
        return Password.hash(password).withBcrypt().getResult();
    }
    private boolean verifyPassword(String rawPassword, String storedHash){
        return Password.check(rawPassword, storedHash).withBcrypt();

    }

}
