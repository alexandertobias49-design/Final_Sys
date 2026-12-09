package com.dssc.controller.auth.admin;

/**
 * Abstract parent of the admin content controllers that can reload their
 * database data when the shell navigates back to them.
 *
 * This was an interface; it is now an abstract class, so the admin screens
 * share one parent while each still provides its own reload logic.
 */
public abstract class AdminRefreshable {

    /** Reloads the screen from the database. */
    public abstract void refreshData();
}
