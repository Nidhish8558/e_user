package com.ecommerce.users.Model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserModel {

    @NotNull
    private String firstName;
    @NotNull
    private String lastName;
    @Email
    private String email;
    private String password;
    @NotNull
    private String userName;
    private Boolean isActive = true;
    private String mobileNumber;
    private String otp;
}
