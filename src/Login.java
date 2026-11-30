import java.util.Scanner;
import java.util.ArrayList;

public class Login {
    private ArrayList<User> users;
    private User currentUser; //who is logged in rn

    public Login()
    {
        users = new ArrayList<>();
    }

    public boolean addUser(User user)
    {
        for(User u : users)
        {
            if(u.getUsername().equals(user.getUsername()))
            {
                return false; // found a duplicate and stop
            }
        }
        users.add(user); // reached if nobody has the same user 
        return true;
    }

    public User login(String username, String password)
    {
        // check if the username and password match any user in the list
        for(User user : users)
        {
            if(user.login(username, password))
            {
                currentUser = user;
                return user;
            }
        }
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
}
