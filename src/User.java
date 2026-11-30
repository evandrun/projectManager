
import java.util.ArrayList;
import java.util.List;

public class User {
    protected String username;
    protected String passwordHash; // Store the hashed password instead of plain text
    protected String salt;  // Store the salt for this user
    protected List<Alert> alerts;

    public User(String username, String password) {
        this.username = username;
        this.salt = SecureLogin.generateSalt();
        this.passwordHash = SecureLogin.hashPassword(password, this.salt);
        this.alerts = new ArrayList<>();
    }
    public boolean login(String username, String password) {
        return this.username.equals(username) && SecureLogin.hashPassword(password, this.salt).equals(this.passwordHash);
    }

    public String getUsername() { return username;}

    public String getUserDetails() {
        return "User: " + username;
    }

    public boolean isManager() {
        return false;
    }

    public List<Alert> getAlerts() { return alerts; }

    public void addAlert(String message) {
        alerts.add(new Alert(message));
    }

    public void displayAlerts() {
        System.out.println("Alerts for " + username);
        if(alerts.isEmpty()) {
            System.out.println("No alerts.");
            return;
        }
        for (Alert alert : alerts) {
            System.out.println(alert);
        }
    }
}
