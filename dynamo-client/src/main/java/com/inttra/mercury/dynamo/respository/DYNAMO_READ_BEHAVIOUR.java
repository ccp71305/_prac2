package com.inttra.mercury.dynamo.respository;

public enum DYNAMO_READ_BEHAVIOUR {
    CONSISTENT(true),
    NOT_CONSISTENT(false);

    private boolean readConsistent;

    DYNAMO_READ_BEHAVIOUR(boolean readConsistent) {
        this.readConsistent = readConsistent;
    }

    public boolean isReadConsistent() {
        return this.readConsistent;
    }
}
