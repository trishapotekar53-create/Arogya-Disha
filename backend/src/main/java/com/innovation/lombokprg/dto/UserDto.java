package com.innovation.lombokprg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserDto {

    @NotBlank(message = "Username cannot be blank")
    private String username;

    @NotBlank(message = "Password cannot be blank")
    private String password;

    private String fullName;

    private String email;

    private String phone;

    private String gender;

    private String bloodGroup;

    private Integer age;

    private String address;

    private String village;

    private String taluka;

    private String district;
}
