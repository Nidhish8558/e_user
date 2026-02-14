package com.ecommerce.users.Controller;

import com.ecommerce.users.Model.UserModel;
import com.ecommerce.users.Repository.UserRepository;
import com.ecommerce.users.Service.UserService;
import com.ecommerce.users.Utilities.CommonUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserRepository userRepository, UserService userService) {
        this.userService = userService;
    }

    @PostMapping(value = "/register",consumes = "application/json")
    public ResponseEntity<?> userRegistration(@RequestBody UserModel userModel){
        // Basic validation
        if (userModel == null || CommonUtils.isNullOrEmpty(userModel.getEmail()) || CommonUtils.isNullOrEmpty(userModel.getPassword()) || CommonUtils.isNullOrEmpty(userModel.getUserName())) {
            return ResponseEntity.badRequest().body("Invalid user data");
        }
        return userService.userRegistration(userModel);
    }

    @PostMapping(value = "/login",consumes = "application/json")
    public ResponseEntity<?> userLogin(@RequestBody UserModel userModel){
        if (userModel == null || CommonUtils.isNullOrEmpty(userModel.getEmail())) {
            return ResponseEntity.badRequest().body("Invalid login data");
        }
        return userService.userLogin(userModel);
    }

    @GetMapping(value = "/generate-otp")
    public ResponseEntity<?> generateOtpAndSendEmail(@RequestParam String email) {
        if (CommonUtils.isNullOrEmpty(email)) {
            return ResponseEntity.badRequest().body("Email is required");
        }
        return userService.generateOtpAndSendEmail(email);
    }
}
