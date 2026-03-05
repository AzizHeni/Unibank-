package models;

public class CardSecurity {

    private int id;
    private int carteId;
    private String pinCode;
    private String cvv;
    private int failedAttempts;
    private boolean isLocked;

    public CardSecurity() {}

    public CardSecurity(int id, int carteId,
                        String pinCode, String cvv,
                        int failedAttempts, boolean isLocked) {
        this.id = id;
        this.carteId = carteId;
        this.pinCode = pinCode;
        this.cvv = cvv;
        this.failedAttempts = failedAttempts;
        this.isLocked = isLocked;
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public int getId()              { return id; }
    public int getCarteId()         { return carteId; }
    public String getPinCode()      { return pinCode; }
    public String getCvv()          { return cvv; }
    public int getFailedAttempts()  { return failedAttempts; }
    public boolean isLocked()       { return isLocked; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(int id)                      { this.id = id; }
    public void setCarteId(int carteId)            { this.carteId = carteId; }
    public void setPinCode(String pinCode)         { this.pinCode = pinCode; }
    public void setCvv(String cvv)                 { this.cvv = cvv; }
    public void setFailedAttempts(int attempts)    { this.failedAttempts = attempts; }
    public void setLocked(boolean locked)          { this.isLocked = locked; }
}
