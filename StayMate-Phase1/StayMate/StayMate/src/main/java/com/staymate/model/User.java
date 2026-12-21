package com.staymate.model;

import java.util.Locale;

public record User(long id, String name, String email, String phone, String role) {
    public String home() { return "/" + role.toLowerCase(Locale.ROOT) + "/dashboard"; }
}
