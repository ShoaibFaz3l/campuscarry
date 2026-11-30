package com.campuscarry.rating.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class TaskNotRatableException extends ApiException {
    public TaskNotRatableException() {
        super(HttpStatus.CONFLICT, "TASK_NOT_RATABLE", "Ratings can only be submitted once a task is COMPLETED.");
    }
}
