package com.ecommerce.users.Service;

import com.ecommerce.users.Model.UserModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;

public interface UserService {

    ResponseEntity<?> userRegistration(UserModel userModel);

    ResponseEntity<?> userLogin(UserModel userModel);

    ResponseEntity<?> generateOtpAndSendEmail(String email);
}
