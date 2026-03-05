package utils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Random;
public class JwtUtils {
    private static final String SECRET_STRING = "UniBank+SecretKey2026ForJWTTokenSigningMustBe32Bytes!";
    private static final SecretKey SECRET_KEY = new SecretKeySpec(
            SECRET_STRING.getBytes(StandardCharsets.UTF_8), 
            SignatureAlgorithm.HS256.getJcaName()
    );
    private static final long OTP_EXPIRATION_MS = 24 * 60 * 60 * 1000;
    private static final long SESSION_EXPIRATION_MS = 24 * 60 * 60 * 1000;
    public static String generateOtp() {
        return String.format("%06d", new Random().nextInt(1000000));
    }
    public static String generateSessionToken(int userId, String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + SESSION_EXPIRATION_MS);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("email", email)
                .claim("type", "session")
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(SECRET_KEY)
                .compact();
    }
    public static String generateVerificationToken(int userId, String email, String otp) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + OTP_EXPIRATION_MS);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("email", email)
                .claim("otp", otp)
                .claim("type", "email_verification")
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(SECRET_KEY)
                .compact();
    }
    public static Claims validateToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(SECRET_KEY)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null;
        }
    }
    public static String getEmailFromToken(String token) {
        Claims claims = validateToken(token);
        return claims != null ? claims.get("email", String.class) : null;
    }
    public static String getOtpFromToken(String token) {
        Claims claims = validateToken(token);
        return claims != null ? claims.get("otp", String.class) : null;
    }
    public static Integer getUserIdFromToken(String token) {
        Claims claims = validateToken(token);
        if (claims != null) {
            try {
                return Integer.parseInt(claims.getSubject());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
    public static boolean isTokenExpired(String token) {
        Claims claims = validateToken(token);
        return claims == null || claims.getExpiration().before(new Date());
    }
}
