package org.hareshkumar.SpringRest.util.constants;

public enum Authority {
    READ,
    WRITE,
    UPDATE,
    USER,   // Can update delete self object , read anything
    ADMIN   // Can update delete any  object

}
