package com.campuscarry.user.mapper;

import com.campuscarry.user.dto.StudentVerificationResponse;
import com.campuscarry.user.entity.StudentVerification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface StudentVerificationMapper {

    StudentVerificationResponse toResponse(StudentVerification entity);
}
