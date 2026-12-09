
package com.dssc.model;

public class Role {

    private int roleId;
    private String roleName;

    // Constructor
    public Role(int roleId, String roleName) {
        this.roleId = roleId;
        this.roleName = roleName;
    }

    // Getters
    public int getRoleId() {
        return roleId;
    }

    public String getRoleName() {
        return roleName;
    }

    // Setter
    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }
}
