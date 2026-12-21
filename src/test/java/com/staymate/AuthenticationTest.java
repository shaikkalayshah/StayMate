package com.staymate;

import static org.junit.jupiter.api.Assertions.*;
import com.staymate.service.AuthenticationService;
import com.staymate.util.*;
import org.junit.jupiter.api.Test;

class AuthenticationTest {
    @Test void hashesUseDifferentSalts() {
        String secret=PasswordUtil.randomToken();
        String a=PasswordUtil.hash(secret);
        assertNotEquals(a,PasswordUtil.hash(secret));
        assertTrue(PasswordUtil.matches(secret,a));
        assertFalse(PasswordUtil.matches("incorrect",a));
        assertFalse(PasswordUtil.matches(secret,"!NO_LOGIN!"));
    }

    @Test void publicRolesOnly() {
        for (String role : new String[]{"MANAGER","ADMIN","owner",""}) {
            assertThrows(IllegalArgumentException.class, () ->
                AuthenticationService.validateUser("Test","abc@example.com","9999999999",role,true));
        }
        assertEquals("/owner/dashboard",AuthenticationService.validateUser(
            "Test","abc@example.com","9999999999","OWNER",true).home());
    }

    @Test void checksDetailsAndConsent() {
        assertThrows(IllegalArgumentException.class, () -> AuthenticationService.email("abc@"));
        assertEquals("user@example.org",AuthenticationService.email(" User@Example.org "));
        assertThrows(IllegalArgumentException.class, () ->
            AuthenticationService.validateUser("Test","abc@example.com","123","OWNER",true));
        assertThrows(IllegalArgumentException.class, () ->
            AuthenticationService.validateUser("Test","abc@example.com","9999999999","RESIDENT",false));
    }

    @Test void rejectsMismatchAndLength() {
        assertThrows(IllegalArgumentException.class, () -> AuthenticationService.validatePassword("12345678","x"));
        for (int n : new int[]{7,129}) {
            String password="a".repeat(n);
            assertThrows(IllegalArgumentException.class, () -> AuthenticationService.validatePassword(password,password));
        }
    }

    @Test void attemptWindowExpires() {
        var limiter = new AttemptLimiter();
        assertTrue(limiter.allow("a",1,0));
        assertFalse(limiter.allow("a",1,1));
        assertTrue(limiter.allow("b",1,2));
        assertTrue(limiter.allow("a",1,600000));
    }
}
