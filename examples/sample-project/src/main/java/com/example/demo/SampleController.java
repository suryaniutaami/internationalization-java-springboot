package com.example.demo;

import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SampleController {

    @NotBlank(message = "username must not be empty")
    private String username;

    @Email(message = "email format is invalid")
    private String email;

    @Size(min = 3, max = 20, message = "name length invalid")
    private String name;

    public ResponseEntity<String> login() {
        return new ResponseEntity<>("Invalid OTP", HttpStatus.NOT_ACCEPTABLE);
    }

    public ResponseEntity<String> logout() {
        HttpHeaders headers = new HttpHeaders();
        return new ResponseEntity<>("Successfully loggedOut", headers, HttpStatus.OK);
    }

    public ResponseEntity<String> create(User user) {
        return new ResponseEntity<>("Successfully created for " + user.getUsername(), HttpStatus.CREATED);
    }

    public void email(User user) {
        MailHelper helper = new MailHelper();
        helper.setSubject("Email verification OTP");
        helper.setSubject("Welcome, " + user.getUsername());
    }

    public String total(int count, double price) {
        return String.format("Total: %d item(s), price %.2f", count, price);
    }

    public String localeTotal(int count) {
        return String.format(Locale.US, "Total: %d item(s)", count);
    }

    public String ignoredEndpoint() {
        return "/login";
    }

    static class User {
        String getUsername() { return "user"; }
    }

    static class MailHelper {
        void setSubject(String subject) { }
    }
}
