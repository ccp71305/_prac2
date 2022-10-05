package com.inttra.mercury.auth;

import com.google.inject.Singleton;
import com.inttra.mercury.auth.model.InttraPrincipal;

@Singleton
public class MercuryAuthorizer {

    public boolean authorize(InttraPrincipal inttraPrincipal, String role) {
        if (inttraPrincipal.getAllRoles() != null) {
            return inttraPrincipal.getAllRoles().stream().anyMatch(
                    x -> x.equals(role)
            );
        }
        return false;
    }
}
