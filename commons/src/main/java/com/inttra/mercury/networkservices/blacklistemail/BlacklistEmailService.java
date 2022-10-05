package com.inttra.mercury.networkservices.blacklistemail;

import com.google.inject.ImplementedBy;

import java.util.Collection;
import java.util.Set;

@ImplementedBy(BlacklistEmailServiceImpl.class)
public interface BlacklistEmailService {
    public Set<String> validate(Collection<String> sourceEmailAddressList);
}
