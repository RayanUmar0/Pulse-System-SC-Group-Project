package pulse.common.session;

import pulse.common.model.User;

/**
 * Remembers who is signed in. Every Controller asks this class "is the user allowed?"
 * before doing anything, so hiding a menu item is never the only protection.
 */
public final class SessionContext {
    private static User currentUser;

    private SessionContext() { }

    /** Called by AuthController after a successful sign in. */
    public static void signIn(User user) { currentUser = user; }

    /** Called by the Sign out button. */
    public static void signOut() { currentUser = null; }

    public static User currentUser() { return currentUser; }

    /** The logged-in user's id, or 0 when nobody is signed in. */
    public static long userId() { return currentUser == null ? 0 : currentUser.getId(); }

    /** True when a user is signed in, active, and has one of the given roles. */
    public static boolean hasRole(Role... roles) {
        if (currentUser == null || !currentUser.isActive()) return false;
        for (Role role : roles) {
            if (currentUser.getRole() == role) return true;
        }
        return false;
    }

    /** The message every Controller returns when the role check fails. */
    public static final String NOT_ALLOWED = "Your account is not allowed to do this. Please sign in with the correct role.";
}
