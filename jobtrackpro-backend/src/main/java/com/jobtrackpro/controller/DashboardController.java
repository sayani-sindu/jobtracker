package com.jobtrackpro.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobtrackpro.security.AuthHelper;
import com.jobtrackpro.service.DashboardService;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;

@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://10.0.2.2:5173"
})
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private AuthHelper authHelper;

    @GetMapping("/total")
    public long totalApplications() {
        return dashboardService.getTotalApplications(authHelper.getCurrentUser().getId());
    }

    @GetMapping("/interviews")
    public long totalInterviewCount() {
        return dashboardService.getInterviewCount(authHelper.getCurrentUser().getId());
    }

    @GetMapping("/offers")
    public long totalOfferCount() {
        return dashboardService.getOfferCount(authHelper.getCurrentUser().getId());
    }
    
    @GetMapping("/success-rate")
    public double getSuccessRate() {
        return dashboardService.getSuccessRate(authHelper.getCurrentUser().getId());
    }
    
}
