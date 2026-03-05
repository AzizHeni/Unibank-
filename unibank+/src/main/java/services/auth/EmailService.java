package services.auth;
import io.github.cdimascio.dotenv.Dotenv;
import javax.mail.*;
import javax.mail.internet.*;
import javax.activation.DataHandler;
import javax.activation.FileDataSource;
import java.io.File;
import java.io.IOException;
import java.util.Properties;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.*;
public class EmailService {
    private static final Dotenv dotenv = loadDotenv();

    private static Dotenv loadDotenv() {
        String[] candidates = {
                System.getProperty("user.dir"),
                System.getProperty("user.dir") + "/unibank+",
                new File(System.getProperty("user.dir")).getParent(),
                new File(EmailService.class.getProtectionDomain().getCodeSource().getLocation().getPath())
                        .getParentFile().getParentFile().getParentFile().getAbsolutePath()
        };
        for (String dir : candidates) {
            if (dir != null && new File(dir, ".env").exists()) {
                return Dotenv.configure().directory(dir).ignoreIfMissing().load();
            }
        }
        return Dotenv.configure().ignoreIfMissing().load();
    }

    private static final String SMTP_HOST = dotenv.get("SMTP_HOST", "smtp.gmail.com");
    private static final String SMTP_PORT = dotenv.get("SMTP_PORT", "587");
    private static final String SMTP_USERNAME = dotenv.get("SMTP_USERNAME", "");
    private static final String SMTP_PASSWORD = dotenv.get("SMTP_PASSWORD", "");
    private static final String FROM_EMAIL = dotenv.get("EMAIL_FROM", "unibankplus@gmail.com");
    private static final String FROM_NAME = dotenv.get("EMAIL_FROM_NAME", "UniBank+");
    private static final boolean TEST_MODE = Boolean.parseBoolean(dotenv.get("EMAIL_TEST_MODE", "false"));

    private static final String BREVO_API_KEY = dotenv.get("BREVO_API_KEY", "");
    private static final String BREVO_FROM = dotenv.get("BREVO_FROM", "azizkaboudi123@gmail.com");
    private static final String BREVO_FROM_NAME = dotenv.get("BREVO_FROM_NAME", "UniBank+");

    private Properties mailProperties;
    private javax.mail.Session mailSession;
    public EmailService() {
        setupMailProperties();
    }
    private void setupMailProperties() {
        mailProperties = new Properties();
        mailProperties.put("mail.smtp.host", SMTP_HOST);
        mailProperties.put("mail.smtp.port", SMTP_PORT);
        mailProperties.put("mail.smtp.auth", "true");
        mailProperties.put("mail.smtp.starttls.enable", "true");
        mailProperties.put("mail.smtp.ssl.protocols", "TLSv1.2");
        if (!TEST_MODE) {
            mailSession = javax.mail.Session.getInstance(mailProperties, new javax.mail.Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(SMTP_USERNAME, SMTP_PASSWORD);
                }
            });
        }
    }

    public boolean sendVerificationEmail(String toEmail, String userName, String verificationToken) {
        String subject = "Vérifiez votre compte UniBank+";
        String verificationLink = "http://localhost:8080/verify?token=" + verificationToken;
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .button { display: inline-block; background: linear-gradient(135deg, #2259d6, #2c83fe); color: #ffffff; padding: 15px 30px; text-decoration: none; border-radius: 5px; font-weight: bold; margin: 20px 0; }
                    .button:hover { background: linear-gradient(135deg, #1a47b0, #2259d6); }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                    .warning { background-color: #FFF3CD; border: 1px solid #FFECB5; padding: 15px; border-radius: 5px; margin-top: 20px; }
                    .warning p { color: #856404; margin: 0; }
                    .token-box { background-color: #dbeafe; padding: 15px; border-radius: 5px; text-align: center; margin: 20px 0; }
                    .token-box code { font-size: 18px; color: #2259d6; font-weight: bold; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bienvenue chez UniBank+, %s!</h2>
                        <p>Merci de vous être inscrit sur UniBank+. Pour activer votre compte et accéder à tous nos services bancaires, veuillez vérifier votre adresse email.</p>
                        <p style="text-align: center;">
                            <a href="%s" class="button">Vérifier mon email</a>
                        </p>
                        <p>Ou utilisez ce code de vérification :</p>
                        <div class="token-box">
                            <code>%s</code>
                        </div>
                        <div class="warning">
                            <p>⚠️ <strong>Important:</strong> Ce lien expire dans 24 heures. Si vous ne vérifiez pas votre compte dans ce délai, votre inscription sera annulée.</p>
                        </div>
                        <p>Si vous n'avez pas créé de compte sur UniBank+, veuillez ignorer cet email.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                        <p>Cet email a été envoyé automatiquement, merci de ne pas y répondre.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, verificationLink, verificationToken);
        return sendEmail(toEmail, subject, htmlContent, true);
    }
    public boolean sendWelcomeEmail(String toEmail, String userName) {
        String subject = "Bienvenue chez UniBank+ - Compte vérifié!";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .feature-list { list-style: none; padding: 0; }
                    .feature-list li { padding: 10px 0; border-bottom: 1px solid #eee; }
                    .feature-list li:before { content: "✓"; color: #2259d6; font-weight: bold; margin-right: 10px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>🎉 Félicitations %s!</h2>
                        <p>Votre compte UniBank+ a été vérifié avec succès. Vous pouvez maintenant découvrir nos offres bancaires et choisir celle qui vous convient le mieux.</p>
                        <h3>Nos avantages :</h3>
                        <ul class="feature-list">
                            <li>Comptes courants et épargne adaptés à vos besoins</li>
                            <li>Gestion en ligne 24/7</li>
                            <li>Service client disponible</li>
                            <li>Transactions sécurisées</li>
                            <li>Application mobile intuitive</li>
                        </ul>
                        <p>Connectez-vous maintenant pour choisir votre offre et commencer votre expérience bancaire avec UniBank+!</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName);
        return sendEmail(toEmail, subject, htmlContent, true);
    }
    public boolean sendDemandApprovedEmail(String toEmail, String userName, String offerName) {
        String subject = "Votre demande a été approuvée - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; }
                    .content { padding: 40px; }
                    .success-box { background-color: #D4EDDA; border: 1px solid #C3E6CB; padding: 20px; border-radius: 5px; text-align: center; }
                    .success-box h3 { color: #155724; margin: 0; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bonjour %s,</h2>
                        <div class="success-box">
                            <h3>✅ Votre demande a été approuvée!</h3>
                        </div>
                        <p style="margin-top: 20px;">Nous avons le plaisir de vous informer que votre demande pour l'offre <strong>"%s"</strong> a été approuvée.</p>
                        <p>Vous pouvez maintenant accéder à votre espace client et profiter de tous les services UniBank+.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, offerName);
        return sendEmail(toEmail, subject, htmlContent, true);
    }
    public boolean sendDemandRejectedEmail(String toEmail, String userName, String reason) {
        String subject = "Mise à jour de votre demande - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; }
                    .content { padding: 40px; }
                    .info-box { background-color: #FFF3CD; border: 1px solid #FFECB5; padding: 20px; border-radius: 5px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bonjour %s,</h2>
                        <p>Nous vous informons que votre demande n'a pas pu être approuvée pour le moment.</p>
                        <div class="info-box">
                            <p><strong>Motif:</strong> %s</p>
                        </div>
                        <p style="margin-top: 20px;">N'hésitez pas à nous contacter ou à soumettre une nouvelle demande avec les informations mises à jour.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, reason != null ? reason : "Veuillez contacter notre service client pour plus d'informations.");
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendPasswordResetEmail(String toEmail, String userName, String resetCode) {
        String subject = "Réinitialisation de votre mot de passe - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .code-box { background-color: #eef2ff; padding: 25px; border-radius: 10px; text-align: center; margin: 25px 0; border: 2px dashed #2259d6; }
                    .code-box code { font-size: 32px; color: #2259d6; font-weight: bold; letter-spacing: 8px; }
                    .warning { background-color: #FFF3CD; border: 1px solid #FFECB5; padding: 15px; border-radius: 5px; margin-top: 20px; }
                    .warning p { color: #856404; margin: 0; font-size: 14px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                    .icon { font-size: 50px; margin-bottom: 10px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <div style="text-align: center;">
                            <div class="icon">🔐</div>
                        </div>
                        <h2>Réinitialisation de mot de passe</h2>
                        <p>Bonjour %s,</p>
                        <p>Vous avez demandé la réinitialisation de votre mot de passe. Utilisez le code ci-dessous pour continuer :</p>
                        <div class="code-box">
                            <code>%s</code>
                        </div>
                        <div class="warning">
                            <p>⚠️ <strong>Important:</strong> Ce code expire dans <strong>15 minutes</strong>. Si vous n'avez pas demandé cette réinitialisation, ignorez cet email et votre mot de passe restera inchangé.</p>
                        </div>
                        <p style="margin-top: 25px; font-size: 14px; color: #888;">Si vous n'êtes pas à l'origine de cette demande, nous vous recommandons de sécuriser votre compte en changeant votre mot de passe.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                        <p>Cet email a été envoyé automatiquement, merci de ne pas y répondre.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, resetCode);
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendPasswordChangedEmail(String toEmail, String userName) {
        String subject = "Votre mot de passe a été modifié - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .success-box { background-color: #d1fae5; padding: 20px; border-radius: 10px; text-align: center; margin: 25px 0; border: 1px solid #10b981; }
                    .success-box p { color: #059669; margin: 0; font-weight: 600; }
                    .warning { background-color: #fee2e2; border: 1px solid #fecaca; padding: 15px; border-radius: 5px; margin-top: 20px; }
                    .warning p { color: #dc2626; margin: 0; font-size: 14px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Mot de passe modifié</h2>
                        <p>Bonjour %s,</p>
                        <div class="success-box">
                            <p>✅ Votre mot de passe a été modifié avec succès</p>
                        </div>
                        <p>Votre mot de passe UniBank+ a été modifié. Vous pouvez maintenant vous connecter avec votre nouveau mot de passe.</p>
                        <div class="warning">
                            <p>⚠️ Si vous n'êtes pas à l'origine de ce changement, contactez immédiatement notre service client au <strong>+216 XX XXX XXX</strong> ou via support@unibank.tn</p>
                        </div>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName);
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendBanEmail(String toEmail, String userName) {
        String subject = "Votre compte UniBank+ a été suspendu";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #dc2626, #ef4444); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .alert-box { background-color: #fee2e2; padding: 20px; border-radius: 10px; text-align: center; margin: 25px 0; border: 1px solid #fecaca; }
                    .alert-box p { color: #dc2626; margin: 0; font-weight: 600; }
                    .info-box { background-color: #f1f5f9; padding: 15px; border-radius: 5px; margin-top: 20px; }
                    .info-box p { color: #64748b; margin: 0; font-size: 14px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Compte suspendu</h2>
                        <p>Bonjour %s,</p>
                        <div class="alert-box">
                            <p>⛔ Votre compte UniBank+ a été suspendu</p>
                        </div>
                        <p>Nous vous informons que votre compte a été suspendu par notre équipe administrative. Vous ne pouvez plus accéder à votre espace client jusqu'à nouvel ordre.</p>
                        <div class="info-box">
                            <p>📞 Si vous pensez qu'il s'agit d'une erreur ou pour plus d'informations, veuillez contacter notre service client au <strong>+216 XX XXX XXX</strong> ou par email à support@unibank.tn</p>
                        </div>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName);
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendUnbanEmail(String toEmail, String userName) {
        String subject = "Votre compte UniBank+ a été réactivé";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .success-box { background-color: #d1fae5; padding: 20px; border-radius: 10px; text-align: center; margin: 25px 0; border: 1px solid #10b981; }
                    .success-box p { color: #059669; margin: 0; font-weight: 600; }
                    .button { display: inline-block; background: linear-gradient(135deg, #2259d6, #2c83fe); color: #ffffff; padding: 15px 30px; text-decoration: none; border-radius: 5px; font-weight: bold; margin: 20px 0; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🏦 UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Compte réactivé</h2>
                        <p>Bonjour %s,</p>
                        <div class="success-box">
                            <p>✅ Votre compte UniBank+ a été réactivé</p>
                        </div>
                        <p>Bonne nouvelle ! Votre compte a été réactivé par notre équipe. Vous pouvez désormais vous connecter et accéder à tous nos services bancaires.</p>
                        <p style="text-align: center;">
                            <a href="#" class="button">Se connecter</a>
                        </p>
                        <p>Nous vous remercions de votre confiance.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 UniBank+ - Tous droits réservés</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName);
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendCreditApprovedEmail(String toEmail, String userName, double montant, double mensualite, int dureeEnMois) {
        String subject = "Votre demande de credit a ete approuvee - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; font-size: 28px; }
                    .content { padding: 40px; }
                    .content h2 { color: #333333; margin-top: 0; }
                    .content p { color: #666666; line-height: 1.6; }
                    .success-box { background-color: #D4EDDA; border: 1px solid #C3E6CB; padding: 20px; border-radius: 5px; text-align: center; }
                    .details-box { background-color: #f8fafc; padding: 20px; border-radius: 8px; margin: 20px 0; border: 1px solid #e2e8f0; }
                    .detail-row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid #e2e8f0; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bonjour %s,</h2>
                        <div class="success-box">
                            <h3 style="color: #155724; margin: 0;">Votre demande de credit a ete approuvee!</h3>
                        </div>
                        <div class="details-box">
                            <p style="margin-top: 0;"><strong>Details du credit:</strong></p>
                            <p>Montant: <strong>%,.2f DT</strong></p>
                            <p>Mensualite: <strong>%,.2f DT</strong></p>
                            <p>Duree: <strong>%d mois</strong></p>
                        </div>
                        <p>Votre contrat de credit est joint a cet email. Veuillez le consulter attentivement et le conserver.</p>
                        <p>Vous pouvez egalement telecharger votre contrat depuis votre espace client UniBank+.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 UniBank+ - Tous droits reserves</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, montant, mensualite, dureeEnMois);
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendCreditRejectedEmail(String toEmail, String userName, String motifRejet) {
        String subject = "Mise a jour de votre demande de credit - UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; }
                    .content { padding: 40px; }
                    .info-box { background-color: #FFF3CD; border: 1px solid #FFECB5; padding: 20px; border-radius: 5px; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bonjour %s,</h2>
                        <p>Nous sommes au regret de vous informer que votre demande de credit n'a pas pu etre approuvee.</p>
                        <div class="info-box">
                            <p><strong>Motif:</strong> %s</p>
                        </div>
                        <p style="margin-top: 20px;">N'hesitez pas a nous contacter ou a soumettre une nouvelle demande avec des informations mises a jour.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 UniBank+ - Tous droits reserves</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, motifRejet != null ? motifRejet : "Veuillez contacter notre service client pour plus d'informations.");
        return sendEmail(toEmail, subject, htmlContent, true);
    }

    public boolean sendContractEmail(String toEmail, String userName, String contractUrl) {
        String subject = "Votre contrat de credit UniBank+";
        String htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; }
                    .header { background: linear-gradient(135deg, #2259d6, #2c83fe); padding: 30px; text-align: center; }
                    .header h1 { color: #ffffff; margin: 0; }
                    .content { padding: 40px; }
                    .content p { color: #666666; line-height: 1.6; }
                    .btn { display: inline-block; padding: 14px 30px; background: linear-gradient(135deg, #2259d6, #2c83fe); color: #ffffff; text-decoration: none; border-radius: 8px; font-weight: bold; font-size: 16px; margin: 20px 0; }
                    .footer { background-color: #f8f8f8; padding: 20px; text-align: center; color: #999999; font-size: 12px; }
                    .provider-badge { background-color: #e8f5e9; padding: 8px 16px; border-radius: 20px; display: inline-block; margin-top: 15px; font-size: 12px; color: #1a7b4b; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>UniBank+</h1>
                    </div>
                    <div class="content">
                        <h2>Bonjour %s,</h2>
                        <p>Votre contrat de credit UniBank+ a ete genere avec succes.</p>
                        <p>Vous pouvez consulter et telecharger votre contrat en cliquant sur le bouton ci-dessous :</p>
                        <p style="text-align: center;">
                            <a href="%s" class="btn">Voir mon contrat</a>
                        </p>
                        <p>Nous vous invitons a le lire attentivement et a le conserver dans vos documents importants.</p>
                        <p>Pour toute question, n'hesitez pas a contacter notre service client.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 UniBank+ - Tous droits reserves</p>
                        <span class="provider-badge">Envoye via Brevo</span>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(userName, contractUrl);
        return sendBrevoEmail(toEmail, subject, htmlContent);
    }

    private boolean sendBrevoEmail(String toEmail, String subject, String htmlContent) {
        if (TEST_MODE) {
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println("[EMAIL LOG - TEST MODE - BREVO API]");
            System.out.println("From: " + BREVO_FROM + " (" + BREVO_FROM_NAME + ")");
            System.out.println("To: " + toEmail);
            System.out.println("Subject: " + subject);
            System.out.println("───────────────────────────────────────────────────────────────");
            String simplified = htmlContent.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
            if (simplified.length() > 500) simplified = simplified.substring(0, 500) + "...";
            System.out.println(simplified);
            System.out.println("═══════════════════════════════════════════════════════════════");
            return true;
        }
        OkHttpClient client = new OkHttpClient();

        JsonObject emailBody = new JsonObject();
        JsonObject sender = new JsonObject();
        sender.addProperty("name", BREVO_FROM_NAME);
        sender.addProperty("email", BREVO_FROM);
        emailBody.add("sender", sender);

        JsonArray toArray = new JsonArray();
        JsonObject recipient = new JsonObject();
        recipient.addProperty("email", toEmail);
        toArray.add(recipient);
        emailBody.add("to", toArray);

        emailBody.addProperty("subject", subject);
        emailBody.addProperty("htmlContent", htmlContent);

        RequestBody requestBody = RequestBody.create(
                emailBody.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );
        Request request = new Request.Builder()
                .url("https://api.brevo.com/v3/smtp/email")
                .addHeader("api-key", BREVO_API_KEY)
                .post(requestBody)
                .build();
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (response.isSuccessful()) {
                System.out.println("[LOG] Contract email sent via Brevo API to: " + toEmail);
                return true;
            } else {
                System.err.println("[ERROR] Brevo API error " + response.code() + ": " + responseBody);
                return false;
            }
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to send contract email via Brevo to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private boolean sendEmailWithAttachment(String toEmail, String subject, String htmlContent, String attachmentPath) {
        if (TEST_MODE) {
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println("[EMAIL LOG - TEST MODE - WITH ATTACHMENT]");
            System.out.println("To: " + toEmail);
            System.out.println("Subject: " + subject);
            System.out.println("Attachment: " + attachmentPath);
            System.out.println("───────────────────────────────────────────────────────────────");
            String simplified = htmlContent.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
            if (simplified.length() > 500) simplified = simplified.substring(0, 500) + "...";
            System.out.println(simplified);
            System.out.println("═══════════════════════════════════════════════════════════════");
            return true;
        }
        try {
            Message message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(FROM_EMAIL, FROM_NAME));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);

            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(htmlContent, "text/html; charset=utf-8");

            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(htmlPart);

            if (attachmentPath != null) {
                File file = new File(attachmentPath);
                if (file.exists()) {
                    MimeBodyPart attachmentPart = new MimeBodyPart();
                    FileDataSource source = new FileDataSource(file);
                    attachmentPart.setDataHandler(new DataHandler(source));
                    attachmentPart.setFileName(file.getName());
                    multipart.addBodyPart(attachmentPart);
                }
            }

            message.setContent(multipart);
            Transport.send(message);
            System.out.println("[LOG] Email with attachment sent to: " + toEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[ERROR] Failed to send email with attachment to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private boolean sendEmail(String toEmail, String subject, String content, boolean isHtml) {
        if (TEST_MODE) {
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println("[EMAIL LOG - TEST MODE]");
            System.out.println("To: " + toEmail);
            System.out.println("Subject: " + subject);
            System.out.println("Content Type: " + (isHtml ? "HTML" : "Plain Text"));
            System.out.println("───────────────────────────────────────────────────────────────");
            if (isHtml) {
                System.out.println("[HTML Content - See browser for formatted version]");
                String simplified = content.replaceAll("<[^>]*>", " ")
                        .replaceAll("\\s+", " ")
                        .trim();
                if (simplified.length() > 500) {
                    simplified = simplified.substring(0, 500) + "...";
                }
                System.out.println(simplified);
            } else {
                System.out.println(content);
            }
            System.out.println("═══════════════════════════════════════════════════════════════");
            return true;
        }
        try {
            Message message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(FROM_EMAIL, FROM_NAME));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            if (isHtml) {
                message.setContent(content, "text/html; charset=utf-8");
            } else {
                message.setText(content);
            }
            Transport.send(message);
            System.out.println("[LOG] Email sent successfully to: " + toEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[ERROR] Failed to send email to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}
