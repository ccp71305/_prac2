package com.inttra.mercury.auth;

import com.inttra.mercury.auth.model.Client;
import com.inttra.mercury.auth.model.InttraPrincipal;
import com.inttra.mercury.auth.model.User;
import org.junit.Assert;
import org.junit.Test;
import java.util.Collections;


public class MercuryAuthorizerTest {

    private MercuryAuthorizer mercuryAuthorizer = new MercuryAuthorizer();

    @Test
    public void authorizeUser() {
      InttraPrincipal userPrincipal = User.builder()
              .roles(Collections.singleton("ROLE1"))
              .legacyRoles(Collections.singleton("ROLE2"))
              .build();

      Assert.assertTrue(mercuryAuthorizer.authorize(userPrincipal, "ROLE1"));
      Assert.assertTrue(mercuryAuthorizer.authorize(userPrincipal, "ROLE2"));
      Assert.assertFalse(mercuryAuthorizer.authorize(userPrincipal, "ROLE3"));
    }

  @Test
  public void authorizeClient() {
    InttraPrincipal clientPrincipal = Client.builder()
            .roles(Collections.singleton("ROLE1"))
            .build();

    Assert.assertTrue(mercuryAuthorizer.authorize(clientPrincipal, "ROLE1"));
    Assert.assertFalse(mercuryAuthorizer.authorize(clientPrincipal, "ROLE2"));
  }
}
