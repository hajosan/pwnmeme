-- FIX (Cryptographic Failures, Folie 74/75): Admin-Passwort als bcrypt-Hash statt unsalted MD5.
-- Der Hash ist 'hsa' mit bcrypt (cost 10), kompatibel zu password4j (verwendet im Login).
-- Zusaetzlich wird die feste id=1 entfernt (sie kollidierte mit GenerationType.IDENTITY und liess
-- die erste Registrierung fehlschlagen).
INSERT INTO users (username, password, role)
SELECT 'admin', '$2y$10$2o/Am.U7IVeYxPu.7DJUTumliJ1AZizWUJPQMWsC.pPCEywmRJvpi', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM USERS WHERE username = 'admin');
