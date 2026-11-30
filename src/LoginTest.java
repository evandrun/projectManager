public class LoginTest {
    public static void main(String[] args) {
        Login lm = new Login();
        lm.addUser(new Manager("ethan", "manager123"));
        lm.addUser(new TeamMember("diego", "member123"));

        System.out.println(lm.addUser(new TeamMember("diego", "other")));   // false
        System.out.println(lm.login("diego", "wrong"));                     // null
        User u = lm.login("diego", "member123");
        System.out.println(u.getUsername() + " " + u.isManager());          // diego false
        System.out.println(lm.login("ethan", "manager123").isManager());    // true
        lm.logout();
        System.out.println(lm.isLoggedIn());                                 // false

        // NFR-3: password is hashed, different every time because of the salt
        System.out.println(SecureLogin.hashPassword("member123", SecureLogin.generateSalt()));
        System.out.println(SecureLogin.hashPassword("member123", SecureLogin.generateSalt()));
    }
}