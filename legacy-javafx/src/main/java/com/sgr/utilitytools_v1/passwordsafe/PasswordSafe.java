package com.sgr.utilitytools_v1.passwordsafe;

/** Uma entrada do cofre: nome/descrição e senha. */
public class PasswordSafe {

    private final String name;
    private final String password;

    public PasswordSafe(String name, String password) {
        this.name = name;
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    /** Usado pela ListView: nunca exibe a senha em claro. */
    @Override
    public String toString() {
        return name + " - ********";
    }
}
