import java.util.ArrayList;
import java.util.HashMap;

public class Login {
    private ArrayList<User> users;
    private User currentUser; // who is logged in rn
    private HashMap<String, Integer> failedAttempts; // track failed login attempts per user
    private static final int MAX_ATTEMPTS = 5;

    public Login()
    {
        users = new ArrayList<>();
        failedAttempts = new HashMap<>();
    }

    public boolean addUser(User user)
    {
        for(User u : users)
        {
            if(u.getUsername().equals(user.getUsername()))
            {
                return false; //found a duplicate and stop
            }
        }
        users.add(user); //reached if nobody has the same user
        return true;
    }

    public User login(String username, String password)
    {
        // locked accounts can't log in, even with the right password
        if(isLocked(username))
        {
            return null;
        }

        // check if the username and password match any user in the list
        for(User user : users)
        {
            if(user.login(username, password))
            {
                failedAttempts.put(username, 0); // correct password resets the count
                currentUser = user;
                return user;
            }
        }

        // wrong password: add 1 to this username's failed count
        failedAttempts.put(username, failedAttempts.getOrDefault(username, 0) + 1);
        return null;
    }

    public void logout()
    {
        currentUser = null;
    }

    public User getCurrentUser()
    {
        return currentUser;
    }

    public boolean isLoggedIn()
    {
        return currentUser != null;
    }

    //true if this account has hit the max number of wrong passwords
    public boolean isLocked(String username)
    {
        return failedAttempts.getOrDefault(username, 0) >= MAX_ATTEMPTS;
    }

    //clears the failed count so the account can log in again
    public void unlock(String username)
    {
        failedAttempts.put(username, 0);
    }
}
