package com.finance.security;

import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;
import com.finance.model.Role;

/** Единое место, где решается, кто к чьим данным имеет доступ. */
public class AccessPolicy {

    public void requireOwnerOrAdmin(UserSession session, long ownerId) {
        if (session.role() != Role.ADMIN && session.id() != ownerId) {
            throw new AccessDeniedException("Access denied");
        }
    }
}