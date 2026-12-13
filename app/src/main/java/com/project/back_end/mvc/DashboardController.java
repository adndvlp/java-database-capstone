package com.project.back_end.mvc;

import com.project.back_end.services.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@Controller
public class DashboardController {

    @Autowired
    private Service service;

    @GetMapping("/adminDashboard/{token}")
    public String adminDashboard(@PathVariable String token) {
        // validateToken returns an empty body map when the token is valid
        Map<String, String> validationResult = service.validateToken(token, "admin").getBody();
        if (validationResult != null && validationResult.isEmpty()) {
            return "admin/adminDashboard";
        }
        return "redirect:/";
    }

    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        Map<String, String> validationResult = service.validateToken(token, "doctor").getBody();
        if (validationResult != null && validationResult.isEmpty()) {
            return "doctor/doctorDashboard";
        }
        return "redirect:/";
    }
}
