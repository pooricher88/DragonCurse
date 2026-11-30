package com.madiig.dragoncurse.curse;

import com.madiig.dragoncurse.Role;

/** Роль локального гравця на клієнті (заповнює клієнтська частина мода). */
public final class LocalRole {
    public static volatile Role role = Role.NONE;
    public static volatile boolean active = false;
    public static volatile boolean excaliburUnlocked = false;

    private LocalRole() {}

    public static Role effective() {
        return active ? role : Role.NONE;
    }
}
