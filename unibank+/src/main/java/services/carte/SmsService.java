package services.carte;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

/**
 * SMS notification service using Twilio.
 * Used to send PIN codes and fraud alerts to card holders.
 */
public class SmsService {

    private static final String ACCOUNT_SID  = "ACb110f37d5b913222fcb522de4439ffdf";
    private static final String AUTH_TOKEN   = "f01cc1f51415c7651bb9f1796a0d251d";
    private static final String FROM_NUMBER  = "+15822286453";

    /**
     * Sends an SMS message to the given phone number.
     *
     * @param to      Recipient phone number in E.164 format (e.g. +21612345678)
     * @param message Message body
     */
    public void sendSms(String to, String message) {
        try {
            Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
            Message.creator(
                    new PhoneNumber(to),
                    new PhoneNumber(FROM_NUMBER),
                    message
            ).create();
            System.out.println("[SMS] Sent to: " + to);
        } catch (Exception e) {
            System.err.println("[SMS] Failed to send SMS: " + e.getMessage());
            // Non-blocking – do not let SMS failure break card workflow
        }
    }

    /** Convenience method for sending a PIN. */
    public void sendPin(String to, String pin) {
        sendSms(to, "UniBank+ : Votre code PIN est : " + pin);
    }
}
