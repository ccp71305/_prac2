package com.inttra.mercury.rps.model;


import lombok.Getter;

public enum ContactType {
    AC("ALERT"),
    IC("Information"),
    CN("General");


    @Getter
    private String contactDescription;
    private ContactType(String description){
        this.contactDescription = description;
    }


}
