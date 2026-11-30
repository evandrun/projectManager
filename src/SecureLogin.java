import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

// Each user gets a random salt and only SHA-256 hashed password is stored. 
// This makes it much harder for attackers to crack passwords even if they get access to the database.

// AI used to generate the hashing and salting code and explain it.
public class SecureLogin 
{
    //Hashes a password with the user's salt
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(Base64.getDecoder().decode(salt));
            byte[] hashedPassword = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashedPassword);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    //Makes a random 16 byte salt thats unique per user
    // That way two users with the same pass end up with different hashes
    public static String generateSalt() 
    {
        SecureRandom sr = new SecureRandom();
        byte[] salt = new byte[16];
        sr.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }
}
