package com.finance.security;

import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;

/** Единое место, где решается, кто к чьим данным имеет доступ. */
public class AccessPolicy {

    /** Финансовые данные видит и меняет только их владелец, включая администратора. */
    public void requireOwner(UserSession session, long ownerId) {
        if (session.id() != ownerId) {
            throw new AccessDeniedException("Access denied");
        }
    }
}