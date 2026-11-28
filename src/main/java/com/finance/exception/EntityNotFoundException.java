package com.finance.exception;

public class EntityNotFoundException extends AppException {
    public EntityNotFoundException(String entity, long id) {
        super(entity + " not found, id=" + id);
    }
}