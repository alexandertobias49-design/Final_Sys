package com.dssc.model;

/**
 * Abstract description of every account in the system.
 *
 * This was an interface; it is now an abstract class so the shared defaults
 * live here instead of being repeated by each subclass. A concrete account
 * only has to name itself and, when it differs, change a capability.
 *
 * Inheritance:
 *   AccountType (this class, abstract)
 *     -> UserBase (abstract)
 *          -> User
 *               -> StudentUser
 *               -> FacultyUser
 *               -> AdminUser
 */
public abstract class AccountType {

    /** Human-readable account type, e.g. "Student", "Faculty", "Admin". */
    public abstract String getUserType();

    /** Only an administrator account overrides this to true. */
    public boolean isAdministrator() {
        return false;
    }

    /**
     * Students and faculty reserve classrooms and equipment; an administrator
     * manages the records instead, so the default is false.
     */
    public boolean canReserveResources() {
        return false;
    }
}
